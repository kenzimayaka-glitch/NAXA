package cm.naxa.kiosko

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.UUID

// Host must supply scope from verified workspace context. No automatic demo fallback.
@Composable fun ConnectedTreasuryScreen(scope:TreasuryScope,gateway:NativeTreasuryGateway,canWrite:Boolean,onBusiness:()->Unit={},onBilling:()->Unit={}){
 key(scope,gateway){
  val context=LocalContext.current
  val port=remember(scope,gateway){
   val recovery=NativeDurableTreasury(scope,gateway,NativeRecoveryDatabase.get(context))
   object: TreasuryScreenPort {
    override suspend fun read()=gateway.read(scope)
    override suspend fun restore()=recovery.restore()
    override suspend fun stage(command:TreasuryCommand)=recovery.stage(command)
    override suspend fun send(event:String)=recovery.send(event)
   }
  }
  val exportScope=rememberCoroutineScope()
  var selectedReceipt by remember{mutableStateOf<TreasuryReceipt?>(null)}
  var exporting by remember{mutableStateOf(false)}
  var exportStatus by remember{mutableStateOf("")}
  val saveReceipt=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")){uri->
   val receipt=selectedReceipt
   selectedReceipt=null
   if(uri!=null&&receipt!=null){
    exportScope.launch{
     try {
      withContext(Dispatchers.IO){
       val stream=checkNotNull(context.contentResolver.openOutputStream(uri))
       stream.use{writeTreasuryReceiptPdf(receipt,it)}
      }
      exportStatus="PDF du reçu enregistré."
     }catch(e:CancellationException){throw e}
     catch(e:Exception){exportStatus="Le PDF n’a pas pu être enregistré."}
     finally{exporting=false}
    }
   }else exporting=false
  }
  TreasuryContent(scope,port,canWrite,onBusiness,onBilling,exporting,exportStatus){receipt->
   if(!exporting){
    selectedReceipt=receipt
    exporting=true
    exportStatus=""
    try{saveReceipt.launch("kiosko-recu-${receipt.eventId}.pdf")}
    catch(e:Exception){selectedReceipt=null;exporting=false;exportStatus="Le sélecteur de document est indisponible."}
   }
  }
 }
}

internal interface TreasuryScreenPort {
 suspend fun read():NativeTreasurySnapshot
 suspend fun restore():TreasuryCommand?
 suspend fun stage(command:TreasuryCommand)
 suspend fun send(event:String):TreasuryReceipt
}

@Composable internal fun TreasuryContent(scope:TreasuryScope,port:TreasuryScreenPort,canWrite:Boolean,onBusiness:()->Unit={},onBilling:()->Unit={},exporting:Boolean=false,exportStatus:String="",onExport:((TreasuryReceipt)->Unit)?=null){
 key(scope,port){
  ScopedTreasuryContent(scope,port,canWrite,onBusiness,onBilling,exporting,exportStatus,onExport)
 }
}

@Composable private fun ScopedTreasuryContent(scope:TreasuryScope,port:TreasuryScreenPort,canWrite:Boolean,onBusiness:()->Unit={},onBilling:()->Unit={},exporting:Boolean=false,exportStatus:String="",onExport:((TreasuryReceipt)->Unit)?=null){
 var snapshot by remember{mutableStateOf<NativeTreasurySnapshot?>(null)}
 var pending by remember{mutableStateOf<TreasuryCommand?>(null)}
 var network by remember{mutableStateOf("OM")}
 var amount by remember{mutableStateOf("")}
 var varianceReason by remember{mutableStateOf("")}
 var busy by remember{mutableStateOf(false)}
 var status by remember{mutableStateOf("")}
 var lastReceipt by remember{mutableStateOf<TreasuryReceipt?>(null)}
 var ready by remember{mutableStateOf(false)}
 val coroutine=rememberCoroutineScope()
 suspend fun load(){
  val fresh=port.read()
  lastReceipt?.let { r ->
   check(fresh.version >= r.resultVersion)
   if(fresh.version == r.resultVersion) check(
    fresh.cash==r.cash && fresh.om==r.om && fresh.mtn==r.mtn && fresh.open==r.open
   )
  }
  snapshot=fresh
 }
 suspend fun refresh(){
  busy=true
  try{
   load()
   if(!ready){
    val restored=port.restore()
    check(restored==null || TreasuryContract.valid(scope,restored))
    pending=restored
    ready=true
   }
   status=if(pending!=null)"Demande précédente à confirmer" else ""
  }catch(e:CancellationException){throw e}
  catch(e:Exception){
   ready=false
   snapshot=null
   status="Accès ou récupération indisponible"
  }finally{busy=false}
 }
 LaunchedEffect(Unit){refresh()}
 fun submit(kind:String?){
  if(busy||!canWrite||!ready)return
  val c=pending?:run{
   val s=snapshot?:return
   val k=kind?:return;val n=if(k=="open")0L else amount.toLongOrNull()?:return
   if(k=="close"&&n!=s.cash&&varianceReason.isEmpty()){status="Sélectionnez le motif de l’écart.";return}
   TreasuryCommand(UUID.randomUUID().toString(),k,if(k=="open"||k=="close")null else network,n,s.version,if(k=="close"&&n!=s.cash)varianceReason else null).also{if(!TreasuryContract.valid(scope,it))return}
  }
  val newRequest=pending==null;busy=true
  coroutine.launch{
   try {
    if(newRequest){port.stage(c);pending=c}
    val receipt=port.send(c.eventId)
    check(TreasuryContract.accepts(scope,c,receipt))
    lastReceipt=receipt
    pending=null;snapshot=null;amount="";varianceReason=""
    status="Opération déclarative enregistrée"
    if(!refreshVerifiedTreasurySnapshot { load() }) {
     status="Opération déclarative enregistrée. Soldes indisponibles : actualisez."
    }
   }catch(e:CancellationException){throw e}
   catch(e:Exception){
    if(pending!=null){snapshot=null;status="Réponse non confirmée : reprendre la même demande"}
    else {ready=false;snapshot=null;status="Demande non envoyée. Vérifiez la récupération sécurisée."}
   }
   finally{busy=false}
  }
 }
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  Text("KIOSKO — Trésorerie",style=MaterialTheme.typography.headlineSmall)
  Button(enabled=ready&&!busy&&pending==null,onClick=onBusiness){Text("Gestion métier")}
  Button(enabled=ready&&!busy&&pending==null,onClick=onBilling){Text("Abonnement My NAXA")}
  snapshot?.let{s->Text("Espèces : ${s.cash} FCFA");Text("Orange Money : ${s.om} FCFA");Text("MTN MoMo : ${s.mtn} FCFA");Text(if(s.open)"Caisse ouverte" else "Caisse fermée")}
  Button(enabled=!busy&&pending==null,onClick={busy=true;coroutine.launch{refresh()}}){Text("Actualiser")}
  if(canWrite&&ready&&snapshot!=null&&pending==null){
   Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("OM","MTN").forEach{n->FilterChip(selected=network==n,enabled=!busy&&pending==null,onClick={network=n},label={Text(n)})}}
   OutlinedTextField(value=amount,onValueChange={amount=it},enabled=!busy&&pending==null,label={Text("Montant FCFA")},modifier=Modifier.fillMaxWidth())
   val counted=amount.toLongOrNull();val theoretical=snapshot?.cash
   if(snapshot?.open==true&&counted!=null&&theoretical!=null&&counted in 0L..9007199254740991L&&counted!=theoretical){Text("Écart de clôture : ${counted-theoretical} FCFA. Le solde théorique reste inchangé.");listOf("count_error" to "Erreur de comptage","cash_missing" to "Espèces manquantes","cash_surplus" to "Excédent d’espèces","unrecorded_operation" to "Opération non enregistrée","investigation_pending" to "Écart à investiguer").forEach{(id,label)->FilterChip(selected=varianceReason==id,enabled=!busy&&pending==null,onClick={varianceReason=id},label={Text(label)})}}
   if(snapshot?.declarativeEnabled==true)Text("Utilisez les déclarations opérateurs dans Gestion métier.")
   val ops=if(snapshot?.open==true)listOf("deposit" to "Dépôt","withdrawal" to "Retrait","supply" to "Approvisionnement","close" to "Clôturer (montant compté)")else listOf("open" to "Ouvrir")
   ops.filter{snapshot?.declarativeEnabled!=true||it.first in listOf("open","close")}.forEach{(k,l)->Button(enabled=!busy&&pending==null,onClick={submit(k)},modifier=Modifier.fillMaxWidth()){Text(l)}}
  }
  if(canWrite&&ready&&pending!=null)Button(enabled=!busy,onClick={submit(null)}){Text("Reprendre la même demande")}
  if(!ready&&!busy)Button(onClick={busy=true;coroutine.launch{refresh()}}){Text("Réessayer la récupération sécurisée")}
  Text(status)
  lastReceipt?.let{receipt->
   OutlinedCard(Modifier.fillMaxWidth()){
    Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
     Text("Dernier reçu déclaratif",style=MaterialTheme.typography.titleMedium)
     Text("Référence : ${receipt.eventId}")
     if(receipt.kind=="close"){
      Text("Espèces comptées : ${receipt.counted} FCFA")
      Text("Écart déclaré : ${receipt.variance} FCFA")
     }else Text("Montant déclaré : ${receipt.amount} FCFA")
     if(onExport!=null)OutlinedButton(enabled=!exporting&&!busy&&pending==null&&ready,onClick={onExport(receipt)}){Text("Enregistrer le reçu en PDF")}
     if(exportStatus.isNotEmpty())Text(exportStatus)
    }
   }
  }
  Text("Aucun paiement opérateur confirmé.")
 }
}

// This read happens only after the write receipt has been verified and consumed.
internal suspend fun refreshVerifiedTreasurySnapshot(read: suspend () -> Unit): Boolean =
 try { read(); true }
 catch(e:CancellationException){throw e}
 catch(e:Exception){false}
