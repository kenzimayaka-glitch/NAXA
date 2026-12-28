package cm.naxa.naxa360

import java.time.Clock
import java.time.Duration
import java.time.Instant

internal data class AccountSpace(val tenant:String, val site:String, val account:String) {
    init { require(listOf(tenant,site,account).all { it.isNotBlank() }) }
}

internal enum class SecurityRole { PERSONAL, FINANCE, ADMINISTRATOR, COMPLIANCE }

// Immutable claims supplied by the host after authentication. No passwords, bearer
// strings or second-factor secrets are handled by this local decision layer.
internal class AccessEvidence(
    val owner:AccountSpace, val family:String, val version:Long, val role:SecurityRole,
    val issued:Instant, val expires:Instant, val secondFactorAt:Instant?=null,
    val elevatedRisk:Boolean=false
)

internal class AccessLease
internal class AttachmentTicket
internal data class PrivateAttachment(val owner:AccountSpace, val reference:String, val expires:Instant)
internal class BoundaryDenied : IllegalStateException("Access denied")

internal class SessionBoundary(
    private val clock:Clock,
    attachments:List<PrivateAttachment>,
    private val factorLifetime:Duration,
    private val ticketLifetime:Duration,
    private val trusted:(AccessEvidence)->Boolean = { false }
) {
    private data class Chain(val owner:AccountSpace,val family:String)
    private data class Link(val lease:AccessLease,val item:PrivateAttachment,val until:Instant)
    private val files=attachments.associateBy { it.owner to it.reference }.toMutableMap()
    private val sessions=mutableMapOf<AccessLease,AccessEvidence>()
    private val families=mutableSetOf<Chain>()
    private val links=mutableMapOf<AttachmentTicket,Link>()
    private var last=Instant.MIN

    init {
        require(files.size==attachments.size && attachments.all { it.reference.isNotBlank() })
        require(!factorLifetime.isNegative && !factorLifetime.isZero)
        require(!ticketLifetime.isNegative && !ticketLifetime.isZero)
    }

    private fun deny():Nothing=throw BoundaryDenied()

    // A backward clock jump must not restore a session or an expired attachment.
    @Synchronized internal fun instant():Instant {
        val now=clock.instant()
        if(now<last) {
            sessions.clear()
            links.clear()
            deny()
        }
        last=now
        return now
    }

    private fun valid(e:AccessEvidence) {
        if(!runCatching { trusted(e) }.getOrDefault(false)) deny()
        val now=instant()
        if(e.family.isBlank() || e.version<0 || e.issued>now || e.expires<=now) deny()
        if(e.role!=SecurityRole.PERSONAL || e.elevatedRisk) {
            val factor=e.secondFactorAt ?: deny()
            if(factor>e.issued || Duration.between(factor,now)>=factorLifetime) deny()
        }
    }

    @Synchronized fun start(e:AccessEvidence):AccessLease {
        valid(e)
        if(e.version!=0L || !families.add(Chain(e.owner,e.family))) deny()
        return AccessLease().also { sessions[it]=e }
    }

    @Synchronized fun revoke(lease:AccessLease) {
        sessions.remove(lease)
        links.entries.removeAll { it.value.lease===lease }
    }

    private fun current(lease:AccessLease):AccessEvidence {
        val evidence=sessions[lease] ?: deny()
        try {
            valid(evidence)
            if(sessions[lease]!==evidence) deny()
            return evidence
        } catch(failure:BoundaryDenied) {
            revoke(lease)
            throw failure
        }
    }

    @Synchronized fun owner(lease:AccessLease):AccountSpace=current(lease).owner

    @Synchronized fun rotate(lease:AccessLease,next:AccessEvidence):AccessLease {
        val old=current(lease)
        valid(next)
        if(next.owner!=old.owner || next.family!=old.family || next.role!=old.role ||
            next.version!=Math.addExact(old.version,1L) || next.issued<old.issued ||
            next.expires>old.expires || (old.elevatedRisk && !next.elevatedRisk)) deny()
        current(lease)
        revoke(lease)
        return AccessLease().also { sessions[it]=next }
    }

    @Synchronized fun forget(owner:AccountSpace,reference:String) {
        val item=files.remove(owner to reference) ?: return
        links.entries.removeAll { it.value.item==item }
    }

    @Synchronized fun issue(lease:AccessLease,reference:String):AttachmentTicket {
        val e=current(lease)
        val item=files[e.owner to reference] ?: deny()
        val now=instant()
        val end=minOf(item.expires,e.expires,now.plus(ticketLifetime))
        if(now>=end) deny()
        return AttachmentTicket().also { links[it]=Link(lease,item,end) }
    }

    // The handle is neither a URL nor a download. Recheck it after host-side I/O
    // before disclosing anything to the caller.
    @Synchronized fun resolve(lease:AccessLease,ticket:AttachmentTicket):PrivateAttachment {
        val e=current(lease)
        val link=links[ticket] ?: deny()
        if(link.lease!==lease || link.item.owner!=e.owner) deny()
        if(instant()>=link.until) {
            links.remove(ticket)
            deny()
        }
        return link.item
    }
}
