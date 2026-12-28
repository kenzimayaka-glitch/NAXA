package cm.naxa.naxa360

import org.junit.Assert.*
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

internal class SecClock:Clock() {
    var now=Instant.parse("2026-12-28T10:00:00Z")
    override fun getZone():ZoneId=ZoneOffset.UTC
    override fun instant():Instant=now
    override fun withZone(zone:ZoneId):Clock=Clock.fixed(now,zone)
}

class SessionBoundaryTest {
    private val clock=SecClock()
    private val initial=clock.now
    private val a=AccountSpace("A","north","alice")
    private val b=AccountSpace("B","south","bob")
    private val accepted=mutableSetOf<AccessEvidence>()
    private val service=SessionBoundary(clock,listOf(
        PrivateAttachment(a,"contract",initial.plusSeconds(180)),
        PrivateAttachment(b,"contract",initial.plusSeconds(30))),
        Duration.ofSeconds(90),Duration.ofSeconds(60),accepted::contains)

    private fun proof(owner:AccountSpace=a,version:Long=0,role:SecurityRole=SecurityRole.PERSONAL,
        factor:Instant?=null,risk:Boolean=false,expiry:Instant=initial.plusSeconds(240),family:String="session")=
        AccessEvidence(owner,family,version,role,clock.now,expiry,factor,risk).also { accepted.add(it) }

    private fun denied(action:()->Unit) { assertThrows(BoundaryDenied::class.java) { action() } }

    @Test fun rotationInvalidatesPreviousLeaseAndLinkThenRevocationBlocksReplay() {
        val first=proof()
        val old=service.start(first)
        val ticket=service.issue(old,"contract")
        assertEquals(a,service.resolve(old,ticket).owner)
        val rotated=proof(version=1)
        val fresh=service.rotate(old,rotated)
        denied { service.owner(old) }
        denied { service.resolve(fresh,ticket) }
        denied { service.rotate(old,rotated) }
        val renewed=service.issue(fresh,"contract")
        service.revoke(fresh)
        denied { service.resolve(fresh,renewed) }
        denied { service.start(first) }
        denied { service.start(rotated) }
        denied { service.rotate(fresh,proof(version=2)) }
    }

    @Test fun rotationCannotChangeSubjectScopeRoleSequenceOrExpiry() {
        val lease=service.start(proof())
        for(next in listOf(proof(b,1),proof(a.copy(site="south"),1),proof(a.copy(tenant="B"),1),
            proof(version=1,role=SecurityRole.ADMINISTRATOR,factor=initial),proof(version=2),
            proof(version=1,family="different"),proof(version=1,expiry=initial.plusSeconds(241)))) {
            denied { service.rotate(lease,next) }
        }
        assertEquals(a,service.owner(lease))
        clock.now=initial.plusSeconds(240)
        denied { service.owner(lease) }
    }

    @Test fun attachmentRequiresSameLeaseAndBothDeadlinesAreExclusive() {
        val alice=service.start(proof())
        val bob=service.start(proof(b))
        val aliceTicket=service.issue(alice,"contract")
        val bobTicket=service.issue(bob,"contract")
        denied { service.resolve(bob,aliceTicket) }
        denied { service.issue(alice,"unknown") }
        clock.now=initial.plusSeconds(30)
        denied { service.resolve(bob,bobTicket) }
        denied { service.issue(bob,"contract") }
        assertEquals(a,service.resolve(alice,aliceTicket).owner)
        clock.now=initial.plusSeconds(60)
        denied { service.resolve(alice,aliceTicket) }
        assertEquals(a,service.owner(alice))
        clock.now=initial
        denied { service.owner(alice) }
        clock.now=initial.plusSeconds(61)
        denied { service.resolve(alice,aliceTicket) }
    }

    @Test fun sensitiveRolesAndElevatedRiskRequireFreshIndependentEvidence() {
        for(role in SecurityRole.entries) {
            val service=SessionBoundary(clock,emptyList(),Duration.ofSeconds(90),Duration.ofSeconds(60),accepted::contains)
            val risk=role==SecurityRole.PERSONAL
            val name=role.name
            denied { service.start(proof(role=role,risk=risk,family=name)) }
            denied { service.start(proof(role=role,risk=risk,factor=initial.minusSeconds(90),family=name)) }
            denied { service.start(proof(role=role,risk=risk,factor=initial.plusSeconds(1),family=name)) }
            val sensitive=service.start(proof(role=role,risk=risk,factor=initial,family=name))
            assertEquals(a,service.owner(sensitive))
            clock.now=initial.plusSeconds(90)
            denied { service.owner(sensitive) }
            clock.now=initial
        }
    }

    @Test fun authorityFailureAndDetachedEvidenceFailClosed() {
        val evidence=proof()
        val lease=service.start(evidence)
        val ticket=service.issue(lease,"contract")
        accepted.remove(evidence)
        denied { service.resolve(lease,ticket) }
        accepted.add(evidence)
        denied { service.owner(lease) }
        val offline=SessionBoundary(clock,emptyList(),Duration.ofSeconds(60),Duration.ofSeconds(15))
        denied { offline.start(evidence) }
    }
}
