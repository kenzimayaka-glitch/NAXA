package cm.naxa.naxa360

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant

internal enum class Insight(val metric:String,val recommendation:String) {
    SALES("gap","review_target"), FIELD("missed","review_route"), CUSTOMER("unanswered","review_history"),
    RETENTION("idle","review_consent"), REVENUE("unreconciled","reconcile_statement"),
    COMPLIANCE("exceptions","review_authorization"), SUPPORT("late","review_queue"),
    EXECUTIVE("variance","review_allocation")
}
internal data class InsightGrant(val partition:PerfPartition,val actor:String,val allowed:Set<Insight>,
    val sources:Set<String>,val expires:Instant,val allowance:Int,val maxAge:Duration,val reviewCohorts:Set<String> = emptySet())
internal data class InsightFact(val partition:PerfPartition,val source:String,val at:Instant,
    val features:Map<String,String>,val inspected:Int,val population:Int)
internal data class InsightNote(val id:Long,val kind:Insight,val partition:PerfPartition,val actor:String,
    val source:String,val at:Instant,val observed:Long,val threshold:Long,val coverage:BigDecimal,
    val review:String?,val redacted:Int)
internal data class InsightLog(val actor:String,val partition:PerfPartition,val action:String,val id:Long,val at:Instant)

private fun proportion(a:Int,b:Int)=if(b==0)null else a.toBigDecimal().divide(b.toBigDecimal(),4,RoundingMode.HALF_UP)

// Local triage only. Free text never becomes an instruction, citation or action.
internal class InsightDesk(private val auth:(String)->InsightGrant?,private val now:()->Instant) {
    private val issued=mutableMapOf<Long,InsightNote>()
    private val rejected=mutableSetOf<Long>()
    private val log=mutableListOf<InsightLog>()
    private fun checkAccess(session:String,p:PerfPartition,k:Insight,source:String):InsightGrant {
        val g=checkNotNull(auth(session))
        check(g.partition==p && g.expires>now() && k in g.allowed && source in g.sources && policyCode(source))
        return g
    }
    @Synchronized fun inspect(session:String,kind:Insight,fact:InsightFact,threshold:Long):InsightNote {
        val g=checkAccess(session,fact.partition,kind,fact.source)
        val age=Duration.between(fact.at,now())
        require(!age.isNegative && age<=g.maxAge && fact.inspected in 1..fact.population && threshold>=0)
        val count=issued.values.count { it.partition.tenant==g.partition.tenant && it.actor==g.actor }
        if(count>=g.allowance) {
            log+=InsightLog(g.actor,g.partition,"quota",0,now())
            error("Quota")
        }
        val raw=requireNotNull(fact.features[kind.metric])
        require(raw.matches(Regex("[0-9]{1,15}")))
        val observed=raw.toLong()
        val id=issued.size.toLong()+1
        val note=InsightNote(id,kind,g.partition,g.actor,fact.source,fact.at,observed,threshold,
            proportion(fact.inspected,fact.population)!!,kind.recommendation.takeIf { observed>=threshold },fact.features.size-1)
        check(g==checkAccess(session,fact.partition,kind,fact.source))
        issued[id]=note
        log+=InsightLog(g.actor,g.partition,"review",id,now())
        return note
    }
    @Synchronized fun reject(session:String,id:Long) {
        val n=checkNotNull(issued[id])
        val g=checkAccess(session,n.partition,n.kind,n.source)
        check(n.actor==g.actor && rejected.add(id))
        log+=InsightLog(g.actor,g.partition,"reject",id,now())
    }
    private val pending=mutableMapOf<Pair<PerfPartition,String>,List<ThresholdReview>>()

    @Synchronized fun visible(session:String,id:Long):InsightNote {
        val note=checkNotNull(issued[id])
        val grant=checkAccess(session,note.partition,note.kind,note.source)
        check(note.actor==grant.actor && id !in rejected)
        val age=Duration.between(note.at,now())
        check(!age.isNegative && age<=grant.maxAge)
        return note
    }

    private fun reviewer(session:String):InsightGrant {
        val grant=checkNotNull(auth(session))
        check(Insight.EXECUTIVE in grant.allowed && grant.expires>now() && grant.reviewCohorts.size>=2)
        return grant
    }

    @Synchronized fun propose(session:String,rows:List<InsightSample>,threshold:Long) {
        val grant=reviewer(session)
        val groups=rows.groupBy { it.cohort }
        require(groups.size==2 && groups.keys.all { it in grant.reviewCohorts })
        require(groups.values.first().map { it.key }.toSet().intersect(groups.values.last().map { it.key }.toSet()).isEmpty())
        val comparison=groups.map { (cohort,samples) ->
            submitThreshold(grant.partition,cohort,samples,threshold,grant.actor)
        }
        check(grant==reviewer(session))
        pending[grant.partition to grant.actor]=comparison
        log+=InsightLog(grant.actor,grant.partition,"threshold-pending",0,now())
    }

    @Synchronized fun proposals(session:String):List<ThresholdReview> {
        val grant=reviewer(session)
        val result=pending[grant.partition to grant.actor].orEmpty()
        check(result.all { it.cohort in grant.reviewCohorts })
        return result.toList()
    }

    @Synchronized fun history(session:String):List<InsightLog> {
        val g=checkNotNull(auth(session))
        check(g.expires>now())
        return log.filter { it.partition==g.partition && it.actor==g.actor }
    }
}

internal data class InsightSample(val partition:PerfPartition,val cohort:String,val key:String,
    val actual:Boolean,val alert:Boolean?,val costMicros:Long)
internal data class ThresholdReview(val cohort:String,val precision:BigDecimal?,val falsePositiveRate:BigDecimal?,
    val coverage:BigDecimal,val costMicros:Long,val proposed:Long,val submittedBy:String)
internal fun submitThreshold(p:PerfPartition,cohort:String,samples:List<InsightSample>,proposed:Long,by:String):ThresholdReview {
    require(samples.isNotEmpty() && proposed>=0 && by.isNotBlank() && policyCode(cohort))
    require(samples.all { it.partition==p && it.cohort==cohort && it.costMicros>=0 && policyCode(it.key) })
    val rows=samples.distinct()
    require(rows.distinctBy { it.key }.size==rows.size)
    val covered=rows.filter { it.alert!=null }
    val yes=covered.filter { it.alert==true }
    return ThresholdReview(cohort,proportion(yes.count { it.actual },yes.size),
        proportion(yes.count { !it.actual },covered.count { !it.actual }),
        proportion(covered.size,rows.size)!!,rows.fold(0L){ n,s->Math.addExact(n,s.costMicros) },proposed,by)
}
