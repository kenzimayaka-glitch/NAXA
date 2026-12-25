package cm.naxa.loyable
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
private val qrCopy=mapOf("fr" to listOf("QR de mon écosystème locataire","Générer mon QR bailleur","Partager le lien","Renouveler le QR","Désactiver le QR","Confirmer ? Les anciennes affiches ne fonctionneront plus.","Annuler","QR non généré ou désactivé","Demande non aboutie","Imprimer le QR"),"en" to listOf("My tenant ecosystem QR","Generate my landlord QR","Share link","Replace QR","Deactivate QR","Confirm? Previous posters will no longer work.","Cancel","QR not generated or disabled","Request unsuccessful","Print QR"),"ff-CM" to listOf("QR jooɗiiɓe am","Sos QR am","Lollin jokkol","Waylu QR","Ittu QR","Tabbitin? QR ɓooyɗo huuwataa.","Haaytu","QR sosaa walla ittinaama","Gollal ngal timmaaki","Winndit QR"))
@Composable internal fun LandlordQrPanel(api:LoyableAuth,s:NativeSession,locale:String){
 LandlordQrSession(s,locale){action->api.tenantAction(s,action)}
}

@Composable internal fun LandlordQrSession(s:NativeSession,locale:String,request:(String)->org.json.JSONObject){
 key(s.member,s.org,s.device,s.role,s.expiresAt,s.access,s.legalAccepted,s.mustChange){
  var live by remember { mutableStateOf(landlordSessionAllowed(s,System.currentTimeMillis())) }
  LaunchedEffect(s.expiresAt){
   while(live){
    val remaining=s.expiresAt-System.currentTimeMillis()
    if(remaining<=0){live=false;break}
    delay(remaining.coerceAtMost(15000))
   }
  }
  if(live && landlordSessionAllowed(s,System.currentTimeMillis())) ActiveLandlordQr(request,s,locale)
  else Text(if(locale=="en") "Sign in with an active landlord account." else if(locale=="ff-CM") "Seŋo kadi." else "Reconnectez-vous avec un compte bailleur actif.")
 }
}

internal fun landlordSessionAllowed(s:NativeSession,now:Long):Boolean =
 s.role=="owner" && s.legalAccepted && s.member.isNotBlank() && s.org.isNotBlank() &&
 s.access.isNotBlank() && nativeBusinessSessionValid(s,now)

internal data class LandlordQrStatus(val code:String?,val mode:String,val name:String?) {
 init {
  if(code!=null) require(TenantEntry.landlordCode(TenantEntry.landlordLink(code))==code)
  require(mode in setOf("owner","naxa","unconfirmed"))
  if(mode=="owner" && code!=null) require(!name.isNullOrBlank() && name.length<=160)
  if(mode!="owner") require(name==null)
 }
}

private fun readLandlordQr(r:org.json.JSONObject):LandlordQrStatus = LandlordQrStatus(
 if(r.isNull("code"))null else r.get("code") as String, r.get("funding_mode") as String,
 if(r.isNull("sticker_name"))null else r.get("sticker_name") as String)

@Composable private fun ActiveLandlordQr(request:(String)->org.json.JSONObject,s:NativeSession,locale:String){
 val t=qrCopy.getValue(locale);val context=LocalContext.current;val scope=rememberCoroutineScope()
 var code by remember{mutableStateOf<String?>(null)};var mode by remember{mutableStateOf("unconfirmed")};var stickerName by remember{mutableStateOf<String?>(null)};var busy by remember{mutableStateOf(false)};var error by remember{mutableStateOf(false)};var confirm by remember{mutableStateOf("")};var exportMessage by remember{mutableStateOf("")}
 fun act(action:String){
  if(busy)return
  busy=true
  error=false
  scope.launch(Dispatchers.Main.immediate){
   try{
    check(landlordSessionAllowed(s,System.currentTimeMillis()))
    val fresh=withContext(Dispatchers.IO){readLandlordQr(request(action))}
    check(landlordSessionAllowed(s,System.currentTimeMillis()))
    if(code!=fresh.code || mode!=fresh.mode || stickerName!=fresh.name || action!="landlord_qr_status"){
     confirm="";exportMessage=""
    }
    code=fresh.code;mode=fresh.mode;stickerName=fresh.name
   }catch(e:CancellationException){throw e}
   catch(e:Exception){error=true;code=null;mode="unconfirmed";stickerName=null;confirm="";exportMessage=""}
   finally{busy=false}
  }
 }
 LaunchedEffect(Unit){
  act("landlord_qr_status")
  while(isActive){
   delay(60000)
   // A second device can renew the subscription and issue a new code
   // while this screen is open. Status reads never regenerate a revoked QR.
   if(!busy && !error) act("landlord_qr_status")
  }
 }
 Text(t[0],style=MaterialTheme.typography.titleMedium)
 val c=code
 var poster by remember(c,mode,stickerName){mutableStateOf<Bitmap?>(null)};var posterFailed by remember(c,mode,stickerName){mutableStateOf(false)}
 LaunchedEffect(c,mode,stickerName){withContext(Dispatchers.Main.immediate){if(c!=null)try{poster=withContext(Dispatchers.IO){LandlordSticker.compose(context,TenantEntry.landlordLink(c),mode,stickerName)}}catch(e:CancellationException){throw e}catch(e:Exception){posterFailed=true}}}
 suspend fun verifyCurrent(expectedCode:String,expectedMode:String,expectedName:String?):Boolean{
  check(landlordSessionAllowed(s,System.currentTimeMillis()))
  val (latestCode,latestMode,latestName)=withContext(Dispatchers.IO){readLandlordQr(request("landlord_qr_status"))}
  check(landlordSessionAllowed(s,System.currentTimeMillis()))
  val same=latestCode==expectedCode&&latestMode==expectedMode&&latestName==expectedName
  if(!same){code=latestCode;mode=latestMode;stickerName=latestName;confirm="";exportMessage="";error=true}
  return same
 }
 data class ExportSnapshot(val code:String,val mode:String,val name:String?,val bitmap:Bitmap)
 var export by remember{mutableStateOf<ExportSnapshot?>(null)}
 fun save(uri:android.net.Uri?,pdf:Boolean){
  val snapshot=export;export=null
  if(uri==null||snapshot==null){busy=false;return}
  scope.launch(Dispatchers.Main.immediate){
   try{
    if(verifyCurrent(snapshot.code,snapshot.mode,snapshot.name)){
     withContext(Dispatchers.IO){requireNotNull(context.contentResolver.openOutputStream(uri,"wt")).use{if(pdf)LandlordSticker.pdf(snapshot.bitmap,it)else LandlordSticker.png(snapshot.bitmap,it)}}
     exportMessage=if(locale=="en")"Sticker saved" else if(locale=="ff-CM")"Ɗerewol danndaama" else "Sticker enregistré"
    }
   }catch(e:CancellationException){throw e}catch(e:Exception){error=true;code=null}finally{busy=false}
  }
 }
 val pngPicker=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")){save(it,false)}
 val pdfPicker=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")){save(it,true)}
 fun startExport(pdf:Boolean){
  val current=code;val img=poster
  if(busy||current==null||img==null)return
  busy=true;error=false;exportMessage="";export=ExportSnapshot(current,mode,stickerName,img)
  try{if(pdf)pdfPicker.launch("LOYABLE-sticker-bailleur.pdf")else pngPicker.launch("LOYABLE-sticker-bailleur.png")}catch(e:Exception){export=null;busy=false;error=true}
 }
 if(c!=null){val link=TenantEntry.landlordLink(c);val bitmap=remember(c){val m=TenantEntry.matrix(link);Bitmap.createBitmap(IntArray(m.width*m.height){i->if(m[i%m.width,i/m.width])android.graphics.Color.BLACK else android.graphics.Color.WHITE},m.width,m.height,Bitmap.Config.ARGB_8888)}
  val approved=poster
  if(approved!=null){Image(approved.asImageBitmap(),t[0],Modifier.fillMaxWidth().aspectRatio(1055f/1491f));Button(enabled=!busy,modifier=Modifier.testTag("landlord-qr-png"),onClick={startExport(false)}){Text(if(locale=="en")"Download sticker (PNG)" else if(locale=="ff-CM")"Aawto ɗerewol (PNG)" else "Télécharger le sticker (PNG)")};Button(enabled=!busy,modifier=Modifier.testTag("landlord-qr-pdf"),onClick={startExport(true)}){Text(if(locale=="en")"Download sticker (PDF)" else if(locale=="ff-CM")"Aawto ɗerewol (PDF)" else "Télécharger le sticker (PDF)")}}else{Image(bitmap.asImageBitmap(),t[0],Modifier.size(240.dp));if(posterFailed)Text(if(locale=="en")"Sticker unavailable" else if(locale=="ff-CM")"Ɗerewol heɓotaako" else "Sticker indisponible pour le moment.")};Text(link);Text((if(locale=="en")"Sticker name: " else if(locale=="ff-CM")"Innde: " else "Nom sur le sticker : ")+(stickerName?:"—"));Button(enabled=!busy,onClick={act("landlord_qr_status")}){Text(if(locale=="en")"Refresh" else if(locale=="ff-CM")"Hesɗitin" else "Actualiser")}
  Button(enabled=!busy,onClick={busy=true;error=false;scope.launch(Dispatchers.Main.immediate){try{if(verifyCurrent(c,mode,stickerName))context.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT,link),t[2]))}catch(e:CancellationException){throw e}catch(e:Exception){error=true;code=null}finally{busy=false}}}){Text(t[2])}
  if(approved!=null)Button(enabled=!busy,onClick={busy=true;error=false;scope.launch(Dispatchers.Main.immediate){try{if(verifyCurrent(c,mode,stickerName))printQr(context,approved)}catch(e:CancellationException){throw e}catch(e:Exception){error=true;code=null}finally{busy=false}}}){Text(t[9])}
  Button(enabled=!busy,onClick={confirm="landlord_qr_rotate"}){Text(t[3])};Button(enabled=!busy,onClick={confirm="landlord_qr_revoke"}){Text(t[4])}
 }else if(error){
  Button(enabled=!busy,onClick={act("landlord_qr_status")}){Text(if(locale=="en")"Retry" else if(locale=="ff-CM")"Hesɗitin" else "Réessayer")}
 }else{
  Text(t[7])
  Button(enabled=!busy,onClick={act("landlord_qr_generate")}){Text(t[1])}
  TextButton(enabled=!busy,onClick={act("landlord_qr_status")}){Text(if(locale=="en")"Refresh" else if(locale=="ff-CM")"Hesɗitin" else "Actualiser")}
 }
 if(confirm.isNotEmpty()){Text(t[5]);Button(enabled=!busy,onClick={act(confirm)}){Text(if(confirm.endsWith("rotate"))t[3] else t[4])};TextButton(onClick={confirm=""}){Text(t[6])}}
 if(exportMessage.isNotBlank()&&!error)Text(exportMessage)
 if(error)Text(t[8],color=MaterialTheme.colorScheme.error)
}
private fun printQr(context:android.content.Context,bitmap:Bitmap){
 val manager=context.getSystemService(android.content.Context.PRINT_SERVICE) as android.print.PrintManager
 manager.print("LOYABLE — QR",object:android.print.PrintDocumentAdapter(){
  override fun onLayout(old:android.print.PrintAttributes?,new:android.print.PrintAttributes?,signal:android.os.CancellationSignal,callback:LayoutResultCallback,extras:android.os.Bundle?){if(signal.isCanceled){callback.onLayoutCancelled();return};callback.onLayoutFinished(android.print.PrintDocumentInfo.Builder("LOYABLE-QR.pdf").setContentType(android.print.PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(1).build(),true)}
  override fun onWrite(pages:Array<out android.print.PageRange>,destination:android.os.ParcelFileDescriptor,signal:android.os.CancellationSignal,callback:WriteResultCallback){
   if(signal.isCanceled){callback.onWriteCancelled();return}
   try{java.io.FileOutputStream(destination.fileDescriptor).use{LandlordSticker.pdf(bitmap,it)};callback.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))}catch(e:Exception){callback.onWriteFailed("LOYABLE")}
  }
 },android.print.PrintAttributes.Builder().setMediaSize(android.print.PrintAttributes.MediaSize.ISO_A4).build())
}
