package cm.naxa.naxa360

import android.content.Context
import android.util.AtomicFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import java.io.File
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.time.Clock
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.*
import org.json.JSONObject

private fun JSONObject.fields(vararg names:String) {
    require(keys().asSequence().toSet()==names.toSet())
}
private fun JSONObject.uuid(name:String) = (get(name) as String).also { require(validSite(it)) }
private fun JSONObject.positive(name:String):Long {
    val n=get(name)
    require(n is Long || n is Int)
    return (n as Number).toLong().also { require(it>0) }
}
private fun JSONObject.note(name:String)=(get(name) as String).also {
    require(it.length in 1..400 && it.isNotBlank() && it.none { c-> c.isISOControl() })
}
private fun JSONObject.day(name:String)=LocalDate.parse((get(name) as String).also {
    require(it.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")))
})

// The enclosing WorkspaceSource authenticates the directory. No JSON is read from
// intents, form answers or files. A missing assignment never authorizes a reviewer.
internal fun workspaceField(context:Context,mandate:OrgMandate,epoch:Long,mandateId:String,
    live:()->Boolean):List<WorkspaceLink> =
    workspaceField(context,mandate,epoch,mandateId,live,null)

internal fun workspaceField(context:Context,mandate:OrgMandate,epoch:Long,mandateId:String,
    live:()->Boolean,data:JSONObject?):List<WorkspaceLink> = runCatching {
    val scope=mandate.scope
    require(listOf(scope.organization,scope.site,mandate.actor,mandateId).all(::validSite) && epoch>0)
    val clock=Clock.systemUTC()
    fun current()=runCatching { live() && clock.instant()<mandate.until }.getOrDefault(false)
    require(current())
    if(data!=null) {
        require(data.uuid("organization")==scope.organization && data.uuid("site")==scope.site &&
            data.uuid("actor")==mandate.actor && data.uuid("id")==mandateId &&
            data.positive("version")==epoch && data.get("role")==mandate.role.name)
    }
    val extra=if(data!=null && data.has("field") && !data.isNull("field")) data.getJSONObject("field") else null
    require(extra==null || extra.keys().asSequence().all { it=="form" || it=="interview" })
    val form=if(extra?.has("form")==true)extra.getJSONObject("form") else null
    val interview=if(extra?.has("interview")==true)extra.getJSONObject("interview") else null
    val ctx=context.applicationContext
    val seller=mandate.permits(OrgRight.ROUTE)
    val supervisor=mandate.permits(OrgRight.REVIEW)
    val links=mutableListOf<WorkspaceLink>()
    if(seller || form!=null) {
        form?.fields("author","authorMandate","authorEpoch","export")
        val author=form?.uuid("author") ?: mandate.actor
        val owner=form?.uuid("authorMandate") ?: mandateId
        val version=form?.positive("authorEpoch") ?: epoch
        val export=if(form==null)false else form.get("export") as Boolean
        require(if(seller) author==mandate.actor && owner==mandateId && version==epoch && !export
            else supervisor && author!=mandate.actor && owner!=mandateId)
        val domain=scope.organization+"/"+scope.site
        val identity="workspace.form.v1|$domain|$author|$owner|$version"
        val bytes=ByteBuffer.wrap(MessageDigest.getInstance("SHA-256").digest(identity.toByteArray()))
        val record=UUID(bytes.long,bytes.long)
        val store=FieldFormStore(ctx,domain,record,author,1) { who,ref,action ->
            who==mandate.actor && ref.scope==domain && ref.record==record && current() &&
                when(action) {
                    FieldAction.READ -> seller || supervisor
                    FieldAction.EDIT -> seller
                    FieldAction.APPROVE -> supervisor
                    FieldAction.EXPORT -> supervisor && export
                }
        }
        links+=fieldLink(mandate,store,epoch,{ it===mandate && current() }) { ticket ->
            check(current() && supervisor && export && ticket.approved.scope==domain &&
                ticket.approved.record==record)
            val label="workspace.tsv."+bookHash("$identity|$mandateId|$epoch|${mandate.actor}|${ticket.ticket}".toByteArray())
            val encrypted=BookVault.seal(label,ticket.export.toByteArray())
            check(current())
            BookVault.replace(AtomicFile(File(ctx.noBackupFilesDir,"$label.bin")),encrypted)
        }
    }
    if(interview!=null) {
        val p=interview
        p.fields("subject","subjectMandate","subjectEpoch","reviewer","reviewerMandate","reviewerEpoch",
            "author","scoreId","version","reason","submitted","confirmed","explanation","decided","action","due")
        val subject=p.uuid("subject")
        val reviewer=p.uuid("reviewer")
        val sid=p.uuid("subjectMandate")
        val rid=p.uuid("reviewerMandate")
        val sv=p.positive("subjectEpoch")
        val rv=p.positive("reviewerEpoch")
        require(sid!=rid && subject!=reviewer)
        require((mandate.role==OrgRole.SELLER && mandate.permits(OrgRight.SELF) &&
            subject==mandate.actor && sid==mandateId && sv==epoch) ||
            (supervisor && reviewer==mandate.actor && rid==mandateId && rv==epoch))
        val partition=PerfPartition(scope.organization,scope.site,"meeting|$subject|$sid|$sv|$reviewer|$rid|$rv")
        val score=PerfScoreKey(partition,p.uuid("scoreId"),Math.toIntExact(p.positive("version")))
        val review=PerfReview(score,p.uuid("author"),subject) { key,who ->
            key==score && who==reviewer && current()
        }
        review.dispute(subject,PerfAppeal(score,p.note("reason"),p.day("submitted")))
        val decision=PerfDecision(score,reviewer,p.get("confirmed") as Boolean,p.note("explanation"),p.day("decided"))
        require(decision.decided<=LocalDate.now(clock))
        review.decide(decision)
        review.schedule(reviewer,PerfPlan(decision,p.note("action"),p.day("due")))
        fun coaching()=PerfCoaching(score,subject,review,clock) { actor,key,target ->
            actor===mandate && key==score && target==subject && current()
        }
        links+=WorkspaceLink(mandate,WorkspacePage.INTERVIEW,{ it===mandate && current() }) { close ->
            var bound by remember(mandate,review) { mutableStateOf<PerfCoaching?>(null) }
            var failed by remember(mandate,review) { mutableStateOf(false) }
            LaunchedEffect(mandate,review) {
                try {
                    bound=withContext(Dispatchers.IO) { coaching().attach(ctx,mandate) }
                } catch(e:CancellationException) { throw e }
                catch(_:Exception) { failed=true }
            }
            val ready=bound
            when {
                failed || !current() -> JourneyDenied()
                ready==null -> CircularProgressIndicator()
                else -> interviewLink(mandate,ready,epoch).render(close)
            }
        }
    }
    check(current())
    links.toList()
}.getOrElse { emptyList() }
