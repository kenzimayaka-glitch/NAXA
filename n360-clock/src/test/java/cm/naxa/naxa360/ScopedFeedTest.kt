package cm.naxa.naxa360

import java.time.*
import org.junit.Assert.*
import org.junit.Test

class ScopedFeedTest {
    private val p=PerfPartition("A","site","book")
    private val other=p.copy(tenant="B")
    private var now=Instant.parse("2026-03-01T12:00:00Z")
    private val grants=mutableMapOf("one" to FeedGrant(p,"seller","renewals",1,now.plusSeconds(90)),
        "two" to FeedGrant(other,"seller","renewals",2,now.plusSeconds(90)))
    private val feed=ScopedFeed(grants::get,{now})
    private val sale=FeedItem(p,"renewals","contract",now.minusSeconds(120),"XAF",10000)
    private val refund=sale.copy(key="credit",at=now.minusSeconds(60),minor=2500,refundOf=sale.key)
    private val batch=FeedBatch(p,"renewals",now,listOf(refund,sale,refund,sale))
    private fun read(data:FeedBatch=batch)=feed.read("one",p,"renewals","XAF",Duration.ofMinutes(1)){data}
    private fun deny(action:()->Unit) {
        val e=runCatching(action).exceptionOrNull()
        assertTrue(e is IllegalStateException || e is IllegalArgumentException)
    }
    @Test fun arch01LateResponseCannotCrossOrganizationsOrSurviveRegrant() {
        deny { feed.read("one",p,"renewals","XAF",Duration.ZERO) {
            val old=grants.remove("one")!!
            val b=feed.read("two",other,"renewals","XAF",Duration.ZERO) {
                batch.copy(partition=other,items=listOf(sale.copy(partition=other,minor=37)))
            }
            assertEquals(37L,b.net)
            grants["one"]=old.copy(generation=3)
            batch
        } }
        deny { feed.read("one",p,"renewals","XAF",Duration.ZERO) { grants.remove("one");batch } }
    }
    @Test fun arch03OrphanReplayAndCompensationPreserveSourceDates() {
        val pending=read(batch.copy(items=listOf(refund,refund)))
        assertEquals(listOf(refund),pending.pending)
        assertEquals(0L,pending.returned)
        val complete=read()
        assertEquals(7500L,complete.net)
        assertEquals(listOf(sale,refund),complete.timeline)
        assertEquals(complete,read(batch.copy(items=listOf(sale,refund))))
        deny { read(batch.copy(items=batch.items+refund.copy(minor=5))) }
        deny { read(batch.copy(items=batch.items+refund.copy(key="extra",minor=7501))) }
    }
    @Test fun arch04ReadOnlyAndExactExpiry() {
        read()
        deny { feed.requireGrant("one",p,"renewals",true) }
        now=now.plusSeconds(90)
        deny { feed.requireGrant("one",p,"renewals") }
    }
    @Test fun arch05ConnectorSnapshotIsDatedAndBoundToSourceAndTenant() {
        assertEquals(read(),read())
        deny { read(batch.copy(partition=other)) }
        deny { read(batch.copy(items=listOf(sale.copy(partition=other)))) }
        deny { read(batch.copy(source="other")) }
        deny { read(batch.copy(captured=now.plusSeconds(1))) }
        now=now.plusSeconds(61)
        deny { read() }
    }
    @Test fun rev02ReconcileRenewalAndRefundWithoutPayment() {
        val before=RenewalShare(700,300)
        val statement=read().reconcileRenewal(7000,1000,before)
        assertEquals(before,statement.original)
        assertEquals(RenewalShare(525,225),statement.revised)
        assertEquals(RenewalShare(-175,-75),statement.variance)
        assertEquals(750L,statement.revised.total)
        assertEquals(0L,read().reconcileRenewal(7000,1000,statement.revised).variance.total)
        deny { read(batch.copy(items=listOf(refund))).reconcileRenewal(7000,1000,before) }
    }
}
