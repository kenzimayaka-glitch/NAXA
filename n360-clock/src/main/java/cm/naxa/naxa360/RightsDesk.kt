package cm.naxa.naxa360

import java.time.Instant
import java.util.UUID

internal data class RetentionException(val basis:String,val until:Instant) {
    init { require(basis.isNotBlank()) }
}

// Only customer-visible fields can enter this projection. References and values
// are not put in events or receipts. The host owns the applicable retention rules.
internal class AccountField(val owner:AccountSpace,val reference:String,val value:String,
    val hold:RetentionException?=null)
internal enum class RightsKind { ACCESS, ERASE }
internal enum class RightsState { SUBMITTED, WAITING_SOURCE, ACKNOWLEDGED, ACKNOWLEDGED_WITH_RETENTION }
internal data class RightsEvent(val state:RightsState,val at:Instant)
internal data class RightsRecord(
    val request:String,val kind:RightsKind,val state:RightsState,val affected:Int,
    val retained:Map<String,RetentionException>,val sourceReceipt:String?,val history:List<RightsEvent>
)

// Receipt verification and any remote processing happen outside this service.
// A receipt for a different account, operation, scope or exception cannot be reused.
internal class SourceConfirmation(
    val owner:AccountSpace,val request:String,val kind:RightsKind,val receipt:String,
    val completed:Instant,covered:Set<String>,retained:Map<String,RetentionException>
) {
    val covered: Set<String> = java.util.Collections.unmodifiableSet(covered.toSet())
    val retained: Map<String,RetentionException> = java.util.Collections.unmodifiableMap(retained.toMap())
}

internal class RightsDesk(
    private val boundary:SessionBoundary,
    input:List<AccountField>,
    private val verified:(SourceConfirmation)->Boolean = { false }
) {
    private class Request(val owner:AccountSpace,val id:String,val kind:RightsKind,submitted:Instant) {
        val events=mutableListOf(RightsEvent(RightsState.SUBMITTED,submitted))
        var affected=emptySet<String>()
        var kept=emptyMap<String,RetentionException>()
        var receipt:String?=null
        val state get()=events.last().state
        fun view()=RightsRecord(id,kind,state,affected.size,kept.toMap(),receipt,events.toList())
    }

    private val fields=input.associateBy { it.owner to it.reference }.toMutableMap()
    private val requests=mutableMapOf<String,Request>()
    private val receipts=mutableSetOf<String>()

    init { require(fields.size==input.size && input.all { it.reference.isNotBlank() }) }

    private fun find(lease:AccessLease,id:String):Request {
        val owner=boundary.owner(lease)
        return requests[id]?.takeIf { it.owner==owner } ?: throw BoundaryDenied()
    }

    @Synchronized fun records(lease:AccessLease):List<RightsRecord> {
        val owner=boundary.owner(lease)
        val result=requests.values.filter { it.owner==owner }.map { it.view() }.asReversed()
        check(boundary.owner(lease)==owner)
        return result
    }

    @Synchronized fun submit(lease:AccessLease,kind:RightsKind):RightsRecord {
        val owner=boundary.owner(lease)
        val pending=requests.values.firstOrNull { it.owner==owner && it.kind==kind && it.receipt==null }
        if(pending!=null) return pending.view()
        val request=Request(owner,UUID.randomUUID().toString(),kind,boundary.instant())
        requests[request.id]=request
        return request.view()
    }

    @Synchronized fun processLocal(lease:AccessLease,id:String):RightsRecord {
        val request=find(lease,id)
        val now=boundary.instant()
        if(request.state==RightsState.WAITING_SOURCE && request.kept.values.any { now>=it.until }) {
            val released=request.kept.filterValues { now>=it.until }.keys
            find(lease,id)
            released.forEach { fields.remove(request.owner to it) }
            request.affected=request.affected+released
            request.kept=request.kept-released
            request.events.add(RightsEvent(RightsState.WAITING_SOURCE,now))
        }
        if(request.state!=RightsState.SUBMITTED) return request.view()
        val owned=fields.values.filter { it.owner==request.owner }
        val exceptions=if(request.kind==RightsKind.ERASE) owned.mapNotNull { field ->
            field.hold?.takeIf { now<it.until }?.let { field.reference to it }
        }.toMap() else emptyMap()
        val affected=owned.map { it.reference }.toSet()-exceptions.keys
        find(lease,id)
        if(request.kind==RightsKind.ERASE) {
            for(reference in affected) fields.remove(request.owner to reference)
        }
        request.affected=affected
        request.kept=exceptions
        request.events.add(RightsEvent(RightsState.WAITING_SOURCE,now))
        return request.view()
    }

    // Never cache an exported copy. A previous access request cannot resurrect
    // locally erased fields or expose any other account after a user switch.
    @Synchronized fun access(lease:AccessLease,id:String):Map<String,String> {
        val request=find(lease,id)
        if(request.kind!=RightsKind.ACCESS || request.state==RightsState.SUBMITTED) throw BoundaryDenied()
        val data=request.affected.mapNotNull { ref ->
            fields[request.owner to ref]?.let { ref to it.value }
        }.toMap()
        find(lease,id)
        return data
    }

    @Synchronized fun status(lease:AccessLease,id:String):RightsRecord=find(lease,id).view()

    @Synchronized fun confirm(lease:AccessLease,proof:SourceConfirmation):RightsRecord {
        val request=find(lease,proof.request)
        if(request.state!=RightsState.WAITING_SOURCE || proof.owner!=request.owner ||
            proof.kind!=request.kind || proof.receipt.isBlank() || proof.receipt in receipts ||
            proof.covered!=request.affected || proof.retained!=request.kept ||
            proof.completed<request.events.last().at || proof.completed>boundary.instant() ||
            proof.retained.values.any { proof.completed>=it.until } ||
            !runCatching { verified(proof) }.getOrDefault(false)) throw BoundaryDenied()
        find(lease,request.id)
        if(request.state!=RightsState.WAITING_SOURCE || !receipts.add(proof.receipt)) throw BoundaryDenied()
        request.receipt=proof.receipt
        val state=if(request.kept.isEmpty()) RightsState.ACKNOWLEDGED else RightsState.ACKNOWLEDGED_WITH_RETENTION
        request.events.add(RightsEvent(state,proof.completed))
        return request.view()
    }
}
