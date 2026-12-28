package cm.naxa.naxa360

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.json.JSONObject
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

internal const val SUPPORT_PATH="/rest/v1/rpc/naxa360_support"

internal fun workspaceSupport(m:OrgMandate,data:JSONObject,live:()->Boolean,
    exchange:(JSONObject)->JSONObject):List<WorkspaceLink> {
    val rights=data.optJSONObject("modules")?.optJSONObject("support")?:return emptyList()
    require(validSite(rights.getString("team")) && rights.getInt("hours") in 1..8760)
    return listOf(WorkspaceLink(m,WorkspacePage.SUPPORT,{it===m && live()}) {
        SupportQueue(m.role==OrgRole.SUPPORT,live,exchange)
    })
}

private data class CaseRow(val ticket:String,val revision:Int,val mine:Boolean,val title:String,
    val stage:HelpStage,val due:OffsetDateTime,val answer:String?,val rated:Boolean) {
    fun action(value:String)=JSONObject().put("action",value).put("ticket",ticket).put("revision",revision)
}
private class CaseList(payload:JSONObject) {
    val surveys=payload.get("surveys") as Boolean
    private val list=payload.getJSONArray("tickets")
    val rows=List(list.length().also { require(it<=50) }) { index->
        val r=list.getJSONObject(index)
        CaseRow(r.getString("ticket").also {require(validSite(it))},r.getInt("revision").also {require(it>0)},
            r.get("mine") as Boolean,r.getString("title").also {require(it.length in 1..160)},
            HelpStage.valueOf(r.getString("stage")),OffsetDateTime.parse(r.getString("due")),
            if(r.isNull("answer"))null else r.getString("answer").also {require(it.length<=500)},r.get("rated") as Boolean)
    }
    init { require(rows.distinctBy { it.ticket }.size==rows.size) }
}

@Composable private fun SupportQueue(agent:Boolean,live:()->Boolean,exchange:(JSONObject)->JSONObject) {
    val scope=rememberCoroutineScope()
    var list by remember { mutableStateOf<CaseList?>(null) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var draftId by remember { mutableStateOf(UUID.randomUUID().toString()) }
    fun load(request:JSONObject=JSONObject().put("action","LIST")){
        if(busy || !live())return
        busy=true
        failed=false
        scope.launch {
            try {
                val result=withContext(Dispatchers.IO) {
                    check(live())
                    CaseList(exchange(request)).also { require(agent || it.rows.all { row->row.mine }) }
                }
                ensureActive()
                check(live())
                list=result
                if(request.getString("action")=="OPEN"){
                    draft=""
                    draftId=UUID.randomUUID().toString()
                }
            } catch(cancelled:CancellationException){throw cancelled}
            catch(_:Exception){list=null;failed=true}
            finally {busy=false}
        }
    }
    LaunchedEffect(Unit){load()}
    SupportColumn {
        JourneyHeading(journeyText("Assistance","Support","الدعم"))
        Text(journeyText("50 demandes les plus récentes","50 most recent requests","أحدث 50 طلبًا"))
        JourneyAction("inbox-refresh",journeyText("Actualiser","Refresh","تحديث"),!busy){load()}
        if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if(failed) SupportNotice("inbox-failed",journeyText("Actualisez pour vérifier la dernière opération.",
            "Refresh to verify the last operation.","حدّث للتحقق من العملية الأخيرة."))
        val current=list ?:return@SupportColumn
        if(!agent){
            OutlinedTextField(draft,{draft=it.take(160);draftId=UUID.randomUUID().toString()},singleLine=true,
                enabled=!busy,modifier=Modifier.fillMaxWidth().testTag("inbox-title"),
                label={Text(journeyText("Objet sans données sensibles","Subject without sensitive details","الموضوع دون بيانات حساسة"))})
            JourneyAction("inbox-open",journeyText("Envoyer la demande","Submit request","إرسال الطلب"),!busy && draft.isNotBlank()) {
                load(JSONObject().put("action","OPEN").put("ticket",draftId).put("title",draft.trim()))
            }
        }
        if(current.rows.isEmpty())Text(journeyText("Aucune demande.","No requests.","لا توجد طلبات."),Modifier.testTag("inbox-empty"))
        current.rows.forEach { item->key(item.ticket,item.revision){
            OutlinedCard(Modifier.fillMaxWidth()){
                Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    JourneyHeading(item.title)
                    SupportNotice("inbox-"+item.stage.name,when(item.stage){
                        HelpStage.OPEN->journeyText("Ouvert","Open","مفتوح")
                        HelpStage.ESCALATED->journeyText("Transmis","Escalated","تم التصعيد")
                        HelpStage.RESOLVED->journeyText("Résolu","Resolved","تم الحل")
                        HelpStage.REOPENED->journeyText("Rouvert","Reopened","أعيد فتحه")
                    })
                    Text(journeyText("Échéance","Due","الموعد النهائي")+" · "+
                        item.due.atZoneSameInstant(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                    item.answer?.let {Text(it)}
                    if(item.stage==HelpStage.OPEN || item.stage==HelpStage.REOPENED)
                        JourneyAction("inbox-escalate",journeyText("Escalader","Escalate","تصعيد"),!busy){load(item.action("ESCALATED"))}
                    if(agent && !item.mine && item.stage!=HelpStage.RESOLVED){
                        var reply by remember { mutableStateOf("") }
                        OutlinedTextField(reply,{reply=it.take(500)},enabled=!busy,
                            label={Text(journeyText("Réponse","Answer","الرد"))})
                        JourneyAction("inbox-resolve",journeyText("Résoudre","Resolve","حل"),!busy && reply.isNotBlank()){
                            load(item.action("RESOLVED").put("answer",reply.trim()))
                        }
                    }
                    if(item.mine && item.stage==HelpStage.RESOLVED){
                        JourneyAction("inbox-reopen",journeyText("Rouvrir","Reopen","إعادة فتح"),!busy){load(item.action("REOPENED"))}
                        if(current.surveys && !item.rated) {
                            Text(journeyText("Satisfaction sur 5","Satisfaction out of 5","الرضا من 5"))
                            Row(Modifier.fillMaxWidth()){
                                for(score in 1..5)TextButton({load(item.action("RATE").put("score",score))},
                                    Modifier.weight(1f),enabled=!busy,contentPadding=PaddingValues(2.dp)){Text(score.toString())}
                            }
                        }
                    }
                }
            }
        }}
    }
}
