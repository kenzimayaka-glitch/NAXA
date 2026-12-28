package cm.naxa.naxa360

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Collections

internal enum class PolicyRight { READ, EDIT, REVIEW, PUBLISH, CLOSE, ADJUST, IMPORT, EXPORT }
internal data class PolicyGrant(val actor:String,val scope:PolicyScope,val rights:Set<PolicyRight>,val until:Instant)
internal enum class PolicyStage { DRAFT, SIMULATED, REVIEWED, APPROVED, PUBLISHED, RETIRED }
internal data class PolicyVersion(val id:String,val version:Int,val author:String,val scope:PolicyScope,
    val priority:Int,val from:LocalDate,val until:LocalDate?,val profile:PolicyProfile,val reason:String,
    val stage:PolicyStage=PolicyStage.DRAFT,val reviewer:String?=null,val controller:String?=null,
    val restoredFrom:Int?=null,val preview:PolicyScore?=null)
internal data class PolicyAudit(val at:Instant,val actor:String,val action:String,val version:PolicyVersion,val detail:String)
internal data class PolicyClose(val period:YearMonth,val scope:PolicyScope,val version:PolicyVersion,
    val events:List<PolicyFact>,val asOf:Instant,val lastActivity:Instant?,val quality:Long?,
    val score:PolicyScore,val adjustmentMinor:Long,val engine:Int=1)
internal data class PolicyAdjustment(val id:String,val closed:YearMonth,val applied:YearMonth,val scope:PolicyScope,
    val eventId:String,val deltaMinor:Long,val reason:String,val actor:String,val at:Instant)

internal class PolicyOffice(private val authority:(String)->PolicyGrant?,private val now:()->Instant) {
    private val versions=mutableListOf<PolicyVersion>()
    private val log=mutableListOf<PolicyAudit>()
    private val closes=mutableListOf<PolicyClose>()
    private val changes=mutableListOf<PolicyAdjustment>()
    private val reservations=mutableSetOf<Triple<PolicyScope,String,String>>()
    @Synchronized fun reserveOnce(session:String,scope:PolicyScope,day:LocalDate,occurrence:String,
        channel:String,consented:()->Boolean):Boolean {
        val actor=guard(session,PolicyRight.PUBLISH,scope)
        require(policyCode(occurrence) && policyCode(channel))
        val policy=resolve(session,scope,day) ?: return false
        val key=Triple(scope,occurrence,channel)
        if(key in reservations || !consented())return false
        guard(session,PolicyRight.PUBLISH,scope)
        if(!reservations.add(key))return false
        log+=PolicyAudit(now(),actor,"reserve",policy,"$occurrence/$channel")
        return true
    }
    private fun guard(session:String,right:PolicyRight,scope:PolicyScope):String {
        val g=checkNotNull(authority(session))
        check(g.until>now() && right in g.rights && g.scope.covers(scope) && policyCode(g.actor))
        return g.actor
    }
    @Synchronized fun studio(session:String,scope:PolicyScope):StudioCatalog {
        guard(session,PolicyRight.READ,scope)
        val grant=checkNotNull(authority(session))
        check(grant.scope.covers(scope) && grant.until>now() && PolicyRight.READ in grant.rights)
        val fields=buildSet {
            if(PolicyRight.EDIT in grant.rights) {
                add(StudioGrant.PROFILE)
                if(PolicyRight.IMPORT in grant.rights)add(StudioGrant.IMPORT)
            }
        }
        return StudioCatalog(fields,false)
    }
    private fun today(p:PolicyProfile)=now().atZone(ZoneId.of(p.zone)).toLocalDate()
    private fun active(v:PolicyVersion,date:LocalDate)=
        v.stage in setOf(PolicyStage.PUBLISHED,PolicyStage.RETIRED) && v.from<=date && (v.until==null || date<v.until)
    private fun current(v:PolicyVersion) {
        check(versions.any { it===v })
    }
    private fun change(old:PolicyVersion,next:PolicyVersion,actor:String,action:String):PolicyVersion {
        current(old)
        versions[versions.indexOfFirst { it===old }]=next
        log+=PolicyAudit(now(),actor,action,next,next.reason)
        return next
    }
    @Synchronized fun history(session:String,scope:PolicyScope):List<PolicyAudit> {
        guard(session,PolicyRight.READ,scope)
        return log.filter { scope.covers(it.version.scope) }
    }
    @Synchronized fun draft(session:String,id:String,scope:PolicyScope,priority:Int,from:LocalDate,
        until:LocalDate?,profile:PolicyProfile,reason:String,expected:Int):PolicyVersion {
        val actor=guard(session,PolicyRight.EDIT,scope)
        require(policyCode(id) && reason.isNotBlank() && reason.length<=240 && priority in 0..100000)
        require(from>=today(profile) && (until==null || until>from))
        val chain=versions.filter{ it.id==id && it.scope.tenant==scope.tenant }
        check(chain.size==expected && chain.all { it.scope==scope })
        val v=PolicyVersion(id,expected+1,actor,scope,priority,from,until,profile,reason)
        versions+=v
        log+=PolicyAudit(now(),actor,"draft",v,reason)
        return v
    }
    @Synchronized fun simulate(session:String,v:PolicyVersion,events:List<PolicyFact>,asOf:Instant,
        last:Instant?=null,quality:Long?=null):PolicyVersion {
        val actor=guard(session,PolicyRight.EDIT,v.scope)
        check(actor==v.author && v.stage==PolicyStage.DRAFT)
        val score=v.profile.calculate(v.scope.tenant,events,asOf,last,quality,true)
        return change(v,v.copy(stage=PolicyStage.SIMULATED,preview=score),actor,"simulate")
    }
    @Synchronized fun approve(session:String,v:PolicyVersion):PolicyVersion {
        val actor=guard(session,PolicyRight.REVIEW,v.scope)
        check(actor!=v.author && actor!=v.reviewer && v.preview!=null)
        val next=when(v.stage) {
            PolicyStage.SIMULATED -> v.copy(stage=PolicyStage.REVIEWED,reviewer=actor)
            PolicyStage.REVIEWED -> v.copy(stage=PolicyStage.APPROVED,controller=actor)
            else -> error("phase")
        }
        return change(v,next,actor,"approve")
    }
    @Synchronized fun publish(session:String,v:PolicyVersion):PolicyVersion {
        val actor=guard(session,PolicyRight.PUBLISH,v.scope)
        current(v)
        check(v.stage==PolicyStage.APPROVED && v.from>=today(v.profile))
        val related=versions.filter{ it.scope.tenant==v.scope.tenant && it.id==v.id && it!==v }
        check(related.none { it.version>v.version })
        val prior=related.filter { active(it,v.from) }
        check(prior.size<=1 && prior.all {it.from<v.from})
        for(old in versions) {
            if(old.stage !in setOf(PolicyStage.PUBLISHED,PolicyStage.RETIRED)) continue
            if(old.until!=null && old.until<=v.from || v.until!=null && old.from>=v.until) continue
            if(old in prior)continue
            check(!(old.scope.intersects(v.scope) && old.scope.level==v.scope.level && old.priority==v.priority))
            check(old.scope.tenant!=v.scope.tenant || old.id!=v.id)
        }
        prior.forEach { change(it,it.copy(until=v.from,stage=PolicyStage.RETIRED),actor,"supersede") }
        return change(v,v.copy(stage=PolicyStage.PUBLISHED),actor,"publish")
    }
    @Synchronized fun retire(session:String,v:PolicyVersion,until:LocalDate,reason:String):PolicyVersion {
        val actor=guard(session,PolicyRight.PUBLISH,v.scope)
        check(v.stage==PolicyStage.PUBLISHED && until>today(v.profile) && until>v.from &&
            (v.until==null || until<=v.until) && reason.isNotBlank())
        return change(v,v.copy(stage=PolicyStage.RETIRED,until=until,reason=reason),actor,"retire")
    }
    @Synchronized fun restore(session:String,source:PolicyVersion,from:LocalDate,reason:String,expected:Int):PolicyVersion {
        guard(session,PolicyRight.READ,source.scope)
        val prior=versions.single { it.id==source.id && it.scope==source.scope && it.version==source.version }
        check(prior.stage in setOf(PolicyStage.PUBLISHED,PolicyStage.RETIRED))
        val copy=draft(session,prior.id,prior.scope,prior.priority,from,null,prior.profile,reason,expected)
        return change(copy,copy.copy(restoredFrom=prior.version),copy.author,"restore")
    }
    @Synchronized fun resolve(session:String,scope:PolicyScope,date:LocalDate):PolicyVersion? {
        guard(session,PolicyRight.READ,scope)
        val matches=versions.filter { active(it,date) && it.scope.covers(scope) }
        val best=matches.maxWithOrNull(compareBy<PolicyVersion> { it.scope.level }.thenBy { it.priority }) ?: return null
        check(matches.count { it.priority==best.priority && it.scope.level==best.scope.level }==1)
        return best
    }
    @Synchronized fun export(session:String,v:PolicyVersion):String {
        val actor=guard(session,PolicyRight.EXPORT,v.scope)
        current(v)
        check(v.stage in setOf(PolicyStage.PUBLISHED,PolicyStage.RETIRED))
        log+=PolicyAudit(now(),actor,"export",v,v.profile.sector)
        return "N360/1|"+v.id+"|"+v.version+"|"+v.profile.export()
    }
    @Synchronized fun importDraft(session:String,scope:PolicyScope,text:String,date:LocalDate,priority:Int,
        expected:Int,reason:String):PolicyVersion {
        val actor=guard(session,PolicyRight.IMPORT,scope)
        require(text.length<=1200)
        val parts=text.split('|',limit=4)
        require(parts.size==4 && parts[0]=="N360/1" && parts[2].toInt()>0)
        val v=draft(session,parts[1],scope,priority,date,null,PolicyProfile.parse(parts[3]),reason,expected)
        log+=PolicyAudit(now(),actor,"import",v,parts[1]+"/"+parts[2])
        return v
    }
    @Synchronized fun close(session:String,scope:PolicyScope,period:YearMonth,events:List<PolicyFact>,
        asOf:Instant,last:Instant?=null,quality:Long?=null):PolicyClose {
        val actor=guard(session,PolicyRight.CLOSE,scope)
        val prior=closes.singleOrNull { it.scope==scope && it.period==period }
        val unique=events.distinct().sortedBy { it.id }
        if(prior!=null) {
            check(prior.events==unique && prior.asOf==asOf && prior.lastActivity==last && prior.quality==quality)
            return prior
        }
        val v=checkNotNull(resolve(session,scope,period.atEndOfMonth()))
        val zone=ZoneId.of(v.profile.zone)
        val end=period.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant()
        require(asOf>=end && asOf<=now() && unique.all { YearMonth.from(it.at.atZone(zone))==period })
        require(unique.all { it.currency==v.profile.currency })
        val score=v.profile.calculate(scope.tenant,unique,asOf,last,quality,true)
        return PolicyClose(period,scope,v,Collections.unmodifiableList(unique),asOf,last,quality,score,adjustmentTotal(session,scope,period)).also {
            closes+=it
            log+=PolicyAudit(now(),actor,"close",v,period.toString())
        }
    }
    @Synchronized fun adjust(session:String,closed:PolicyClose,id:String,event:String,delta:Long,
        reason:String):PolicyAdjustment {
        val actor=guard(session,PolicyRight.ADJUST,closed.scope)
        check(closes.any { it===closed } && closed.events.any { it.id==event })
        require(policyCode(id) && reason.isNotBlank() && delta!=0L && delta in -1000000000000L..1000000000000L)
        val next=closed.period.plusMonths(1)
        changes.singleOrNull { it.scope.tenant==closed.scope.tenant && it.id==id }?.let {
            check(it.actor==actor && it.scope==closed.scope && it.eventId==event && it.deltaMinor==delta &&
                it.reason==reason && it.closed==closed.period)
            return it
        }
        check(closes.none { it.scope==closed.scope && it.period==next })
        val result=PolicyAdjustment(id,closed.period,next,closed.scope,event,delta,reason,actor,now())
        changes+=result
        log+=PolicyAudit(now(),actor,"adjust",closed.version,"$id/$event/$next/$delta/$reason")
        return result
    }
    @Synchronized fun adjustmentTotal(session:String,scope:PolicyScope,period:YearMonth):Long {
        guard(session,PolicyRight.READ,scope)
        return changes.filter{it.scope==scope && it.applied==period}.fold(0L){acc,c->Math.addExact(acc,c.deltaMinor)}
    }
}
