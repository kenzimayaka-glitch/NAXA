package cm.naxa.widemeet
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.semantics.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import cm.naxa.widemeet.auth.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.launch
import org.json.JSONObject
@Composable fun NoticeInbox(english:Boolean,gateway:RoomGateway,session:Session,onMeeting:((String)->Unit)?=null,onOpen:(String)->Unit){
 ScopedNoticeInbox(english,session,gateway::request,onMeeting,onOpen)
}

@Composable internal fun ScopedNoticeInbox(english:Boolean,session:Session,request:suspend (String,JSONObject,Session)->Any,onMeeting:((String)->Unit)?=null,onOpen:(String)->Unit) {
 val activeGrant=session.workspaces.firstOrNull { it.id==session.activeWorkspaceId }
 key(session.memberId,session.activeWorkspaceId,session.deviceId,session.accessToken,
     activeGrant?.kind,activeGrant?.role,activeGrant?.enabled,session.requirePasswordChange) {
  NoticeInboxContent(english,session,request,onMeeting,onOpen)
 }
}

@Composable private fun NoticeInboxContent(english:Boolean,session:Session,request:suspend (String,JSONObject,Session)->Any,onMeeting:((String)->Unit)?=null,onOpen:(String)->Unit){
 fun tr(fr:String,en:String)=if(english)en else fr
 val scope=rememberCoroutineScope();var items by remember{mutableStateOf<List<JSONObject>>(emptyList())};var busy by remember{mutableStateOf(false)};var error by remember{mutableStateOf(false)};var filter by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf("all")}
 fun requireSession(){
   check(activeWorkspace(session,System.currentTimeMillis(),android.os.SystemClock.elapsedRealtime())!=null)
 }
 suspend fun refresh(){
  requireSession()
  val a=(request("notices",JSONObject(),session) as JSONObject).getJSONArray("items")
  coroutineContext.ensureActive()
  requireSession()
  val next=(0 until a.length()).map{a.getJSONObject(it)}
  val ids=mutableSetOf<String>()
  check(next.all { it.optString("k").isNotBlank() && ids.add(it.getString("k")) && it.optString("kind").isNotBlank() })
  items=next
 }
 suspend fun confirmReadNotice(id:String,needsWrite:Boolean):JSONObject{
  requireSession()
  if(needsWrite){
   val ack=request("notices",JSONObject().put("read",id),session) as JSONObject
   check(ack.optBoolean("read"))
  }
  refresh()
  return items.firstOrNull{it.optString("k")==id&&!it.isNull("read_at")}
   ?:throw IllegalStateException("unconfirmed notice")
 }
 fun work(block:suspend ()->Unit){if(busy)return;busy=true;error=false;scope.launch{try{block()}catch(e:CancellationException){throw e}catch(e:Exception){items=emptyList();error=true}finally{busy=false}}}
 LaunchedEffect(session.deviceId,session.accessToken){busy=true;items=emptyList();try{refresh()}catch(e:CancellationException){throw e}catch(e:Exception){error=true}finally{busy=false}}
 Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
 Text(tr("Notifications","Notifications"),style=MaterialTheme.typography.titleMedium);TextButton(enabled=!busy,onClick={work{refresh()}}){Text(tr("Actualiser","Refresh"))}
 var query by remember { mutableStateOf("") }
 val normalized=java.text.Normalizer.normalize(query.trim(),java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}+"),"").lowercase()
 val visible=items.filter{notice->
    val matchesRead=filter=="all" || (if(filter=="unread") notice.isNull("read_at") else !notice.isNull("read_at"))
    matchesRead && (normalized.isEmpty() || java.text.Normalizer.normalize(notice.optString("title",""),java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"),"").lowercase().contains(normalized))
 }
 if(!error && items.isNotEmpty()){
  OutlinedTextField(query,{query=it},singleLine=true,modifier=Modifier.fillMaxWidth().testTag("notice-search"),
    label={Text(tr("Titre de la notification","Notification title"))},
    trailingIcon={if(query.isNotEmpty())TextButton(onClick={query=""},modifier=Modifier.testTag("notice-clear")){Text(tr("Effacer","Clear"))}})
 }
 if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
 if(error)Text(tr("Notifications indisponibles.","Notifications unavailable."),Modifier.semantics { liveRegion=LiveRegionMode.Polite })else{Text(tr("Non lues : ","Unread: ")+items.count{it.isNull("read_at")}+" / "+items.size);Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)){for((k,label) in listOf("all" to tr("Toutes","All"),"unread" to tr("Non lues","Unread"),"read" to tr("Lues","Read"))){FilterChip(selected=filter==k,onClick={filter=k},label={Text(label)})}};if(!busy && visible.isEmpty()) {
   Text(tr("Aucune notification dans cette vue.","No notifications in this view."),Modifier.semantics { liveRegion=LiveRegionMode.Polite })
   if((filter!="all" || query.isNotEmpty()) && items.isNotEmpty()) TextButton(onClick={filter="all";query=""},modifier=Modifier.testTag("notice-reset")) {
    Text(tr("Afficher toutes les notifications","Show all notifications"))
   }
  }}
 for(x in visible){val kind=x.getString("kind");val label=when(kind){"company_news"->tr("Nouvelle actualité","New post");"company_announcement"->tr("Nouvelle annonce","New announcement");"invitation"->tr("Invitation","Invitation");"meeting_reminder"->tr("Rappel de réunion","Meeting reminder");"minutes_published"->tr("Compte rendu publié","Minutes published");"task_assigned"->tr("Tâche attribuée","Task assigned");"task_overdue"->tr("Tâche en retard","Overdue task");"task_review"->tr("Tâche à valider","Task to review");"task_done"->tr("Tâche validée","Task approved");"periodic_report"->tr("Nouveau bilan périodique","New periodic summary");"subscription_expiring"->tr("Abonnement bientôt expiré","Subscription expiring");else->tr("Notification","Notification")}
 Text(label+(if(x.isNull("read_at"))" · "+tr("Nouveau","New")else ""));Text((if(x.isNull("title"))""else x.getString("title"))+" · "+x.optString("due").take(16))
 TextButton(enabled=!busy,onClick={work{
  val id=x.getString("k")
  val confirmed=confirmReadNotice(id,needsWrite=x.isNull("read_at"))
  coroutineContext.ensureActive()
  requireSession()
  check(confirmed.getString("kind")==kind && confirmed.optString("ref")==x.optString("ref"))
  val ref=confirmed.optString("ref")
  if(kind in setOf("invitation","meeting_reminder") && onMeeting!=null && ref.isNotBlank()){
   check(java.util.UUID.fromString(ref).toString()==ref)
   onMeeting(ref)
  }else onOpen(kind)
 }}){Text(tr("Ouvrir","Open"),Modifier.semantics { contentDescription=tr("Ouvrir","Open")+" · "+label+" · "+x.optString("title","") })}
 if(x.isNull("read_at"))TextButton(enabled=!busy,onClick={work{
  confirmReadNotice(x.getString("k"),needsWrite=true)
 }}){Text(tr("Marquer comme lu","Mark as read"),Modifier.semantics { contentDescription=tr("Marquer comme lu","Mark as read")+" · "+label+" · "+x.optString("title","") })}
 }
 }}
}
