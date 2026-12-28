package cm.naxa.naxa360

import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import org.json.JSONObject

internal data class RuleEvent(val number:Int,val stage:PolicyStage,val actor:String,val effective:LocalDate,
    val profile:PolicyProfile,val reason:String,val origin:Int,val recorded:Instant,val limits:RuleLimits?=null)
internal data class RuleHistory(val tenant:String,val actor:String,val right:PolicyRight,val entries:List<RuleEvent>,val catalog:StudioCatalog=StudioCatalog(emptySet(),false)) {
    fun active(day:LocalDate)=entries.lastOrNull { it.stage==PolicyStage.PUBLISHED && it.effective<=day }
    val permitsAction get()=when(right) {
        PolicyRight.EDIT -> entries.isEmpty() || entries.last().stage==PolicyStage.PUBLISHED
        PolicyRight.REVIEW -> entries.lastOrNull()?.stage in listOf(PolicyStage.SIMULATED,PolicyStage.REVIEWED)
            && entries.none { it.number==entries.last().number && it.actor==actor }
        PolicyRight.PUBLISH -> entries.lastOrNull()?.stage==PolicyStage.APPROVED &&
            entries.none { it.number==entries.last().number && it.actor==actor }
        else -> false
    }
}

internal class RuleRequest(val data:JSONObject)
internal class RuleStatus(val code:Int):IllegalStateException("Policy request failed")
internal class RuleLedger(private val tenant:String,private val site:String,private val actor:String,private val right:PolicyRight,
    private val send:(JSONObject)->Pair<Int,JSONObject?>) {
    init { require(policyCode(tenant) && policyCode(actor)) }
    fun matches(m:OrgMandate)=m.scope==OrgScope(tenant,site) && m.actor==actor
    private fun envelope(op:String)=JSONObject().put("tenant",tenant).put("action",op)
    fun read()=execute(RuleRequest(envelope("READ")))
    fun prepare(history:RuleHistory,profile:PolicyProfile?=null,date:LocalDate?=null,
        reason:String="",origin:Int=0,impact:Long?=null,limits:RuleLimits?=null):RuleRequest {
        check(history.tenant==tenant && history.actor==actor && history.right==right && history.permitsAction)
        val body=envelope(right.name).put("expected",history.entries.size).put("operation",UUID.randomUUID().toString())
        if(right==PolicyRight.EDIT) {
            val selected=requireNotNull(profile)
            require(selected.target.amount>0 && reason.isNotBlank() && reason.length<=240 && origin>=0)
            if(origin>0) require(history.entries.any { it.number==origin && it.stage==PolicyStage.PUBLISHED && it.profile==selected })
            val last=history.entries.lastOrNull()
            if(history.catalog.mandatory || last?.limits!=null)require(limits!=null)
            if(!history.catalog.allows(StudioGrant.PROFILE))check(last?.profile==selected && origin==0)
            if(limits!=null) {
                check(history.catalog.allows(StudioGrant.LIMITS))
                require(readLimits(limits.wire(),tenant,(last?.number?:0)+1,selected)==limits)
                body.put("limits",limits.wire())
            }
            body.put("effective",requireNotNull(date).toString()).put("reason",reason.trim()).put("profile",selected.export())
                .put("origin",origin).put("impact",requireNotNull(impact))
        }
        return RuleRequest(body)
    }
    fun execute(request:RuleRequest):RuleHistory {
        val (status,reply)=send(request.data)
        if(status!=200)throw RuleStatus(status)
        val obj=checkNotNull(reply)
        check(obj.getString("tenant")==tenant && obj.getString("site")==site && obj.getString("actor")==actor && obj.getString("role")==right.name)
        val fields=obj.getJSONArray("fields")
        val catalog=StudioCatalog((0 until fields.length()).map { StudioGrant.valueOf(fields.getString(it).uppercase()) }.toSet(),
            obj.getBoolean("strict"))
        check(right==PolicyRight.EDIT || catalog.grants.isEmpty())
        val events=mutableListOf<RuleEvent>()
        val array=obj.getJSONArray("entries")
        val stages=listOf(PolicyStage.SIMULATED,PolicyStage.REVIEWED,PolicyStage.APPROVED,PolicyStage.PUBLISHED)
        require(array.length()<=10000)
        repeat(array.length()) { index ->
            val row=array.getJSONObject(index)
            val bare=RuleEvent(row.getInt("version"),PolicyStage.valueOf(row.getString("stage")),row.getString("actor"),
                LocalDate.parse(row.getString("effective")),PolicyProfile.parse(row.getString("profile")),
                row.getString("reason"),row.getInt("origin"),java.time.OffsetDateTime.parse(row.getString("recorded")).toInstant())
            val event=if(row.isNull("limits"))bare else bare.copy(limits=readLimits(row.getString("limits"),tenant,bare.number,bare.profile))
            check(!catalog.mandatory || event.limits!=null)
            check(row.getInt("seq")==index+1 && event.number==index/4+1 && event.stage==stages[index%4])
            check(policyCode(event.actor) && event.reason.isNotBlank() && event.origin>=0)
            if(index%4==0) {
                if(index>0)check(event.effective>events.last().effective)
                if(event.origin!=0)check(events.any { it.number==event.origin && it.stage==PolicyStage.PUBLISHED && it.profile==event.profile && it.limits?.wire()==event.limits?.wire() })
            } else {
                check(events.none { it.number==event.number && it.actor==event.actor })
                check(events.last().copy(stage=event.stage,actor=event.actor,recorded=event.recorded)==event)
            }
            events+=event
        }
        if(request.data.getString("action")!="READ") {
            val position=request.data.getInt("expected")
            check(events[position].actor==actor)
            if(right==PolicyRight.EDIT)check(events[position].profile.export()==request.data.getString("profile"))
        }
        return RuleHistory(tenant,actor,right,events.toList(),catalog)
    }
}
