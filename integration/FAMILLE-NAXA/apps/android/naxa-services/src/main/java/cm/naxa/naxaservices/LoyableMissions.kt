package cm.naxa.naxaservices
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cm.naxa.naxaservices.auth.AuthApi
import cm.naxa.naxaservices.auth.AuthSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.json.JSONArray
import java.util.UUID
@Composable internal fun LoyableMissions(modifier:Modifier,api:AuthApi,session:AuthSession,onBack:()->Unit){
 key(session.accessToken,session.deviceId){
  MissionWorkspace(modifier,onBack){op,data->api.loyableMaintenance(session,op,data)}
 }
}
@Composable internal fun MissionWorkspace(modifier:Modifier,onBack:()->Unit,invoke:suspend (String,JSONObject)->JSONObject){
 val scope=rememberCoroutineScope();var rows by remember{mutableStateOf(emptyList<JSONObject>())};var selected by remember{mutableStateOf<JSONObject?>(null)};var busy by remember{mutableStateOf(false)};var message by remember{mutableStateOf("")};var reason by remember{mutableStateOf("")};var diagnosis by remember{mutableStateOf("")};var works by remember{mutableStateOf("")};var duration by remember{mutableStateOf("")};var warranty by remember{mutableStateOf("")};var valid by remember{mutableStateOf("")};var label by remember{mutableStateOf("")};var quantity by remember{mutableStateOf("")};var price by remember{mutableStateOf("")};var category by remember{mutableStateOf("labor")};var lines by remember{mutableStateOf(emptyList<JSONObject>())};val attempts=remember{mutableMapOf<String,String>()}
 fun resetDraft(){
  reason="";diagnosis="";works="";duration="";warranty="";valid="";label="";quantity="";price="";category="labor";lines=emptyList()
 }
 fun sameMission(a:JSONObject?,b:JSONObject)=a!=null&&a.getString("id")==b.getString("id")&&a.getString("provider_id")==b.getString("provider_id")
 fun missionTerms(m:JSONObject)=listOf("id","provider_id","state","description","city","category","quotes")
  .map { m.opt(it)?.toString() }
 suspend fun load(){
  val fresh=try{
   val a=invoke("missions",JSONObject()).getJSONArray("rows")
   val list=(0 until a.length()).map{a.getJSONObject(it)}
   val identities=list.map{it.getString("id") to it.getString("provider_id")}
   require(identities.distinct().size==list.size)
   list
  }catch(e:Exception){
   rows=emptyList();selected=null;resetDraft()
   throw e
  }
  val current=selected
  val updated=fresh.singleOrNull{sameMission(current,it)}
  if(current!=null && (updated==null || missionTerms(current)!=missionTerms(updated)))resetDraft()
  rows=fresh;selected=updated
 }
 fun run(f:suspend ()->Unit){if(busy)return;busy=true;message="";scope.launch{try{f()}catch(e:CancellationException){throw e}catch(e:Exception){message="Opération non confirmée. Actualisez les missions."}finally{busy=false}}}
 suspend fun send(op:String,p:JSONObject){
  // Evidence and decisions belong to the version the operator actually saw.
  val original=missionTerms(requireNotNull(selected))
  load()
  val m=selected
  if(m==null || missionTerms(m)!=original){
   message="Mission modifiée ou retirée. Vérifiez les informations avant de poursuivre."
   return
  }
  p.put("mission_id",m.getString("id")).put("provider_id",m.getString("provider_id")).put("confirmed",true);val k=op+p.toString();val event=attempts.getOrPut(k){UUID.randomUUID().toString()};val r=invoke(op,p.put("event_id",event));require(r.opt("id")==event)
  val sent=r.getString("transmission")
  require(sent in setOf("queued","dispatching","acknowledged"))
  load()
  attempts.remove(k)
  message="Enregistré — transmission : "+sent}
 Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
  TextButton(onClick=onBack){Text("Retour")};Text("Missions LOYABLE",style=MaterialTheme.typography.titleLarge);Button(enabled=!busy,onClick={run{load()}}){Text("Actualiser les missions")}
  rows.forEach{m->TextButton(enabled=!busy,onClick={if(!sameMission(selected,m))resetDraft();selected=m}){Text(m.optString("description")+" · "+m.optString("state"))}}
  selected?.let{m->Text(m.optString("category")+" · "+m.optString("city")+" · "+m.optString("state"));OutlinedTextField(enabled=!busy,value=reason,onValueChange={reason=it.take(500)},label={Text("Motif / compte rendu")});val st=m.optString("state")
  (if(st=="offered")listOf("accepted" to "Accepter","refused" to "Refuser")else if(st=="accepted")listOf("completed" to "Terminer")else emptyList()).forEach{(value,title)->Button(enabled=!busy&&reason.trim().length>=3,onClick={run{send("decide",JSONObject().put("state",value).put("reason",reason.trim()))}}){Text(title)}}
  m.optJSONArray("quotes")?.let{qs->for(i in 0 until qs.length()){val q=qs.getJSONObject(i);Text("Devis "+q.optString("version")+" · "+q.optString("amount")+" FCFA · "+q.optString("decision","En attente"))}}
  m.optJSONArray("transmissions")?.let{ts->for(i in 0 until ts.length()){val t=ts.getJSONObject(i);Text(t.optString("kind")+" · "+t.optString("state"))}}
  if(st=="accepted"){Text("Devis détaillé / avenant");OutlinedTextField(enabled=!busy,value=diagnosis,onValueChange={diagnosis=it},label={Text("Diagnostic")});OutlinedTextField(enabled=!busy,value=works,onValueChange={works=it},label={Text("Travaux")});OutlinedTextField(enabled=!busy,value=duration,onValueChange={duration=it},label={Text("Délai")});OutlinedTextField(enabled=!busy,value=warranty,onValueChange={warranty=it},label={Text("Garantie")});OutlinedTextField(enabled=!busy,value=valid,onValueChange={valid=it},label={Text("Validité (ISO avec fuseau horaire)")})
  listOf("labor" to "Main-d’œuvre","parts" to "Pièces","consumables" to "Consommables","travel" to "Déplacement").forEach{(k,t)->TextButton(enabled=!busy,onClick={category=k}){Text(t+(if(category==k)" ✓" else ""))}}
  OutlinedTextField(enabled=!busy,value=label,onValueChange={label=it.take(160)},label={Text("Désignation")});OutlinedTextField(enabled=!busy,value=quantity,onValueChange={quantity=it},label={Text("Quantité")});OutlinedTextField(enabled=!busy,value=price,onValueChange={price=it},label={Text("Prix unitaire (FCFA)")});TextButton(enabled=!busy&&label.isNotBlank()&&(quantity.toLongOrNull()?:0) in 1L..999999L&&(price.toLongOrNull()?:-1) in 0L..1000000000L&&lines.size<100,onClick={lines=lines+JSONObject().put("category",category).put("label",label).put("quantity",quantity.toLong()).put("unit_price",price.toLong());label="";quantity="";price=""}){Text("Ajouter la ligne")}
  lines.forEachIndexed{i,l->Text(l.optString("label")+" · "+l.optString("quantity")+" × "+l.optString("unit_price"));TextButton(enabled=!busy,onClick={lines=lines.filterIndexed{j,_->i!=j}}){Text("Retirer la ligne")}}
  // The server accepts at most 100 entries. Each uses at most 999999 × 10^9.
  val total=lines.sumOf{it.getLong("quantity")*it.getLong("unit_price")}
  Text("Total indicatif : $total FCFA")
  if(total>1_000_000_000L)Text("Le devis dépasse le plafond de 1 000 000 000 FCFA.")
  Button(enabled=!busy&&total in 1L..1_000_000_000L&&diagnosis.trim().length in 3..2000&&works.trim().length in 3..2000&&duration.trim().length in 1..160&&warranty.length<=500&&runCatching{java.time.OffsetDateTime.parse(valid.trim()).toInstant().isAfter(java.time.Instant.now())}.getOrDefault(false),onClick={run{send("quote",JSONObject().put("valid_until",valid.trim()).put("detail",JSONObject().put("diagnosis",diagnosis).put("scope",works).put("duration",duration).put("warranty",warranty).put("lines",JSONArray(lines))));lines=emptyList()}}){Text("Transmettre le devis")}}
  };if(message.isNotBlank())Text(message)
 }
}
