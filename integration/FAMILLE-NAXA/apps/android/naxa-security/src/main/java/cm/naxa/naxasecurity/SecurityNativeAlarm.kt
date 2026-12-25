package cm.naxa.naxasecurity
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID
internal fun validateSecurityReport(v:JSONObject,s:SecurityNativeSession,site:SecurityNativeSite,multi:Boolean){
 require(site in s.sites && v.optString("organization_id")==site.organization && !v.isNull("generated_at") && v.getString("generated_at").isNotBlank())
 if (!multi) {
  require(v.optString("site_id")==site.id && !v.has("sites"))
  return
 }
 val allowed=s.sites.filter{it.organization==site.organization}.map{it.id}.toSet()
 val seen=mutableSetOf<String>()
 val items=v.getJSONArray("sites")
 for(i in 0 until items.length()){
  val row=items.getJSONObject(i);val key=row.getString("site_id")
  require(row.optString("organization_id")==site.organization && key in allowed && seen.add(key))
 }
}
private fun nextState(op:String)=when(op){"ack"->"acknowledged";"escalate"->"escalated";"review"->"reviewed";else->error("triage")}
@Composable internal fun SecurityNativeAlarm(screen:String,
 read:suspend(SecurityNativeSession,SecurityNativeSite,String?)->List<JSONObject> = {s,site,id->SecurityNativeApi.records(s,site,"sec_alarm_events",id)},
 write:suspend(SecurityNativeSession,SecurityNativeSite,String,String,String,String)->JSONObject=SecurityNativeApi::alarmAction
){
 if(screen !in setOf("B3.03","B3.04","B3.05","B3.06","B3.07","B3.08","B3.09"))return
 val n=LocalSecurityNative.current;val s=n.session?:return;val site=n.site?:return;val g=n.generation;val scope=rememberCoroutineScope()
 var rows by remember(screen,g){mutableStateOf<List<JSONObject>>(emptyList())};var selected by remember(screen,g){mutableStateOf("")};var reason by remember(screen,g){mutableStateOf("")};var status by remember(screen,g){mutableStateOf("")};var busy by remember(screen,g){mutableStateOf(false)};var pending by remember(screen,g){mutableStateOf<Pair<String,String>?>(null)}
 val row=rows.firstOrNull{it.optString("id")==selected}
 fun stillAuthorized()=n.generation==g && n.session===s && n.site==site && SecurityNativeContract.usable(s.expiresAt,System.currentTimeMillis())
 fun authorized(v:JSONObject)=v.optString("site_id")==site.id && v.optString("organization_id")==site.organization
 fun act(op:String){
  if(busy||row==null||reason.isBlank()||!stillAuthorized())return
  val id=selected;val why=reason.trim();val sig=op+id+why
  val event=pending?.takeIf{it.first==sig}?.second?:UUID.randomUUID().toString()
  pending=sig to event;busy=true
  scope.launch{
   try{
    val receipt=write(s,site,event,id,op,why)
    val expected=nextState(op)
    check(stillAuthorized() && authorized(receipt) && receipt.optString("actor_id")==s.user &&
      receipt.optString("event_id")==event && receipt.optString("alarm_id")==id &&
      receipt.optString("operation")==op && receipt.opt("physical_action")==false &&
      receipt.optString("triage_state")==expected && receipt.optString("source_state")==row.optString("source_state"))
    val fresh=read(s,site,id).single()
    check(stillAuthorized() && authorized(fresh) && fresh.optString("id")==id &&
       fresh.optString("source_state")==row.optString("source_state") && fresh.optString("triage_state")==expected)
    rows=rows.map{if(it.optString("id")==id)fresh else it}
    pending=null;reason="";status=when(op){"ack"->"Réception enregistrée";"escalate"->"Escalade interne vérifiée";else->"Revue interne vérifiée"}
   }catch(e:CancellationException){throw e}
   catch(_:Exception){if(n.generation==g){rows=emptyList();selected="";status="Suivi non confirmé. Actualisez les alarmes avant de poursuivre."}}
   finally{if(n.generation==g)busy=false}
  }
 }
 Text("Alarmes — intrusion et sabotage");Text("Revue interne uniquement : aucune désactivation physique, aucune confirmation de sécurité.")
 Button(enabled=!busy,onClick={busy=true;scope.launch{try{val v=read(s,site,null);if(stillAuthorized()){rows=v.filter{authorized(it)&&(screen!="B3.07"||it.optString("source_state")=="intrusion")&&(screen!="B3.08"||it.optString("source_state")=="sabotage")};selected="";status="Événements source chargés."}}catch(e:CancellationException){throw e}catch(_:Exception){if(n.generation==g){rows=emptyList();status="Lecture indisponible."}}finally{if(n.generation==g)busy=false}}}){Text("Actualiser les alarmes")}
 rows.forEach{r->Text(r.optString("source_state")+" · "+r.optString("triage_state")+" · "+r.optString("observed_at"));TextButton(enabled=!busy,onClick={selected=r.optString("id");reason=""}){Text("Sélectionner "+r.optString("id").take(8))}}
 if(row!=null&&row.optString("triage_state")!="reviewed"){OutlinedTextField(reason,{reason=it},enabled=!busy,label={Text("Motif de traitement")});val actions=when(row.optString("triage_state")){"new"->listOf("ack" to "Accuser réception","escalate" to "Escalader en interne");"acknowledged"->listOf("escalate" to "Escalader en interne","review" to "Terminer la revue interne");"escalated"->listOf("review" to "Terminer la revue interne");else->emptyList()};actions.forEach{(op,label)->Button(enabled=!busy&&reason.isNotBlank(),onClick={act(op)}){Text(label)}}}
 Text(status)
}
