package cm.naxa.cotiz
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import android.graphics.Bitmap
import java.security.SecureRandom
import java.time.Instant
import org.json.JSONObject
import org.json.JSONArray
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.BarcodeFormat
@Composable internal fun InvitationLinks(profile:JSONObject?,groups:JSONArray?,en:Boolean,call:(String,JSONObject,(Any)->Unit)->Unit,refresh:()->Unit){
 fun t(fr:String,eng:String)=if(en)eng else fr
 fun token(s:String) = CotizInvite.token(s, BuildConfig.COTIZ_INVITE_URL)
 var generation by remember { mutableStateOf(0L) }
 var selection by remember { mutableStateOf(0L) }
 var pendingToken by remember { mutableStateOf("") }
 val unavailable = t("Invitation indisponible. Consultez-la à nouveau.", "Invitation unavailable. Please review it again.")
 var group by remember{mutableStateOf("")};var rows by remember{mutableStateOf(JSONArray())};var code by remember{mutableStateOf("")};var preview by remember{mutableStateOf<JSONObject?>(null)};var consent by remember{mutableStateOf(false)};var link by remember{mutableStateOf("")};var qr by remember{mutableStateOf<Bitmap?>(null)};var feedback by remember{mutableStateOf("")}
 fun reload(g:String){
  val at = selection
  if(g.isNotBlank()) call("invite_link_list", JSONObject().put("group_id",g)) {
   if(at == selection && group == g) rows = it as? JSONArray ?: JSONArray()
  }
 }
 Text(t("Liens et QR d’invitation","Invitation links and QR"),style=MaterialTheme.typography.titleLarge)
 if(profile?.optBoolean("verified")==true&&profile.optBoolean("organizer")){
  (0 until (groups?.length()?:0)).mapNotNull{groups?.optJSONObject(it)}.filter{it.optString("creator")==profile.optString("id")&&it.optString("state")=="active"}.forEach{g->Row{RadioButton(group==g.optString("id"),{selection++;group=g.optString("id");link="";qr=null;rows=JSONArray();reload(group)});Text(g.optJSONObject("dossier")?.optString("name")?:"")}}
  Button(enabled=group.isNotBlank(),onClick={val at=selection;val selected=group;val raw=ByteArray(32).also{SecureRandom().nextBytes(it)}.joinToString(""){"%02x".format(it.toInt() and 255)};call("invite_link_create",JSONObject().put("group_id",group).put("token",raw).put("expires_at",Instant.now().plusSeconds(3600).toString())){ response ->
   if(at != selection || selected != group) return@call
   if(!CotizInvite.receipt(response)){ feedback=unavailable;return@call }
   val origin=BuildConfig.COTIZ_INVITE_URL;link=if(origin.isBlank())raw else origin+"#invite="+raw;val matrix=QRCodeWriter().encode(link,BarcodeFormat.QR_CODE,256,256);qr=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888).apply{for(y in 0..255)for(x in 0..255)setPixel(x,y,if(matrix[x,y])android.graphics.Color.BLACK else android.graphics.Color.WHITE)};reload(group)}}){Text(t("Créer un QR d’invitation","Create invitation QR"))}
  qr?.let{Image(it.asImageBitmap(),contentDescription="QR invitation COTIZ",modifier=Modifier.size(240.dp))};if(link.isNotBlank())OutlinedTextField(link,{},readOnly=true,label={Text(t("Lien ou code à transmettre","Link or code to share"))})
  (0 until rows.length()).mapNotNull{rows.optJSONObject(it)}.forEach{r->Text(r.optString("expires_at"));if(r.isNull("accepted_at")&&r.isNull("revoked_at"))Button(onClick={val at=selection;call("invite_link_revoke",JSONObject().put("id",r.optString("id"))){response->if(at==selection){if(CotizInvite.receipt(response)){link="";qr=null;reload(group)}else feedback=unavailable}}}){Text(t("Révoquer le lien","Revoke link"))}}
 }
 OutlinedTextField(code, {
  generation++
  code=it
  preview=null
  pendingToken=""
  consent=false
  feedback=""
 },label={Text(t("Lien ou code reçu","Received link or code"))})
 Button(enabled=token(code).isNotBlank(),onClick={
  val requested=token(code)
  val at=++generation
  feedback="";preview=null;consent=false;pendingToken=""
  call("invite_link_resolve",JSONObject().put("token",requested)){ response ->
   if(at != generation || token(code) != requested) return@call
   val data = response as? JSONObject
   if(data?.optString("state")=="verification_required") preview=data
   else if(CotizInvite.available(data)) { preview=data;pendingToken=requested }
   else feedback=unavailable
  }
 }){Text(t("Consulter l’invitation","View invitation"))}
 if(preview?.optString("state")=="verification_required")Text(t("Vérification COTIZ requise avant adhésion.","COTIZ verification required before joining."))
 val shown=preview
 if(shown!=null && shown.optString("state")=="available" && pendingToken.isNotBlank() && pendingToken==token(code)){
  Text(shown.getString("group_name"))
  Text(shown.getString("rules"))
  Row{Checkbox(consent,{consent=it});Text(t("J’accepte le règlement et mon adhésion","I accept the rules and membership"))}
  Button(enabled=consent,onClick={
   if(!consent || !CotizInvite.available(shown) || pendingToken!=token(code)){
    feedback=unavailable;consent=false;preview=null
   } else {
    val at = ++generation
    val requested=pendingToken
    consent=false;preview=null;pendingToken=""
    call("invite_link_accept",JSONObject().put("token",requested).put("version",shown.getInt("version")).put("accept_rules",true)){ response ->
     val confirmed=CotizInvite.receipt(response)
     if(at==generation && token(code)==requested){
      if(confirmed)code=""
      feedback=if(confirmed)t("Adhésion enregistrée","Membership recorded") else unavailable
     }
     if(confirmed)refresh()
    }
   }
  }){Text(t("Accepter cette invitation","Accept this invitation"))}
 }
 if(feedback.isNotBlank())Text(feedback)
}
