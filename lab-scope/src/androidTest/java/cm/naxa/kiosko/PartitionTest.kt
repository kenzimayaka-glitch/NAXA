package cm.naxa.kiosko

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

class PartitionTest {
    private data class ContextKey(val app:Int=1,val actor:Int=2,val org:Int=3,val site:Int=4,
        val cashier:Int=5,val session:Int=6,val device:Int=7,val consent:Int=8,val account:Int=9)
    private val a = ContextKey()
    private data class Item(val id:Int,val name:String,val size:Int,val digest:Int,val date:Int)
    private val row = Item(5,"copy",123,7,10)

    @Test fun scopeChangesSpendTheRequest() {
        val w = OneUseContinuation<ContextKey>(60_000)
        for (b in listOf(a.copy(app=0), a.copy(actor=0), a.copy(org=0), a.copy(site=0),
            a.copy(cashier=0), a.copy(session=0), a.copy(device=0), a.copy(consent=0), a.copy(account=0))) {
            val ticket=w.issue(a)
            assertNull(w.claim(ticket,b))
            assertNull(w.claim(ticket,a))
        }
    }
    @Test fun oneClickAfterConcurrentDelivery() {
        val w = OneUseContinuation<ContextKey>(60_000)
        val ticket = w.issue(a)
        val count=AtomicInteger()
        val go=CountDownLatch(1)
        val threads=List(12){thread {go.await();if(w.claim(ticket,a)?.invoke()==true)count.incrementAndGet()}}
        go.countDown()
        threads.forEach { it.join() }
        assertEquals(1,count.get())
    }
    @Test fun lateApprovalAndClockRegression() {
        var time=100L
        val w=OneUseContinuation<ContextKey>(90){time}
        val a1=w.issue(a)
        time=189
        val check=checkNotNull(w.claim(a1,a))
        assertTrue(check())
        time=190
        assertFalse(check())
        val a2=w.issue(a)
        time--
        assertNull(w.claim(a2,a))
    }
    @Test fun withdrawalDuringReadAndProcessLoss() {
        val w=OneUseContinuation<ContextKey>(60_000)
        val check=checkNotNull(w.claim(w.issue(a),a))
        w.invalidate()
        assertFalse(check())
        val before=w.issue(a)
        assertNull(OneUseContinuation<ContextKey>(60_000).claim(before,a))
        val after=w.issue(a)
        assertNull(w.claim(before,a))
        assertTrue(checkNotNull(w.claim(after,a))())
    }
    @Test fun registrationCannotUndoWithdrawal() {
        val f=RequestFence()
        val first=f.begin()
        val second=f.begin()
        assertFalse(f.finish(first))
        assertTrue(f.current(second))
        f.revoke()
        assertFalse(f.finish(second))
        val last=f.begin()
        assertTrue(f.finish(last))
        assertFalse(f.finish(last))
    }
    @Test fun noEvictionReplay() {
        val full=List(4096){it.toString()}
        assertNull(nextDelivery(full,"A"))
        assertNull(nextDelivery(full.take(80),"0"))
        assertEquals(listOf("A","B"),nextDelivery(listOf("A"),"B"))
    }
    @Test fun selectedRevisionMustStillExistExactlyOnce() {
        for (b in listOf(row.copy(id=6),row.copy(name="new"),row.copy(size=200),row.copy(digest=8),row.copy(date=4))) {
            assertTrue(runCatching {selectedCopy(row,listOf(b)){it.id==row.id}}.isFailure)
        }
        assertTrue(runCatching {selectedCopy(row,listOf(row,row)){it.id==row.id}}.isFailure)
        assertTrue(runCatching {selectedCopy(row,emptyList()){it.id==row.id}}.isFailure)
        assertEquals(row,selectedCopy(row,List(50){row.copy(id=it+9)}+row){it.id==5})
    }
    @Test fun confirmationBoundToPreviewOwnerAndBytes() {
        val w=OneUseContinuation<Pair<ContextKey,Item>>(60_000)
        val first=w.issue(a to row)
        assertNull(w.claim(first,a to row.copy(digest=0)))
        val second=w.issue(a to row)
        assertNull(w.claim(second,a.copy(account=0) to row))
        val last=w.issue(a to row)
        val usable=checkNotNull(w.claim(last,a to row))
        assertTrue(usable())
        w.issue(a to row)
        assertFalse(usable())
    }
    @Test fun androidLaunchIsExplicitAndReplaced() {
        val c=InstrumentationRegistry.getInstrumentation().targetContext
        val w=OneUseContinuation<ContextKey>(60_000)
        val old=w.issue(a)
        val first=sealedLaunch(c,android.app.Activity::class.java,2,"inspect",old)
        val latest=w.issue(a)
        val second=sealedLaunch(c,android.app.Activity::class.java,2,"inspect",latest)
        try {
            assertNotEquals(first,second)
            assertEquals(c.packageName,second.creatorPackage)
            if(android.os.Build.VERSION.SDK_INT>=31)assertTrue(second.isImmutable)
            assertNull(w.claim(old,a))
            assertNotNull(w.claim(latest,a))
            assertNull(w.claim(latest,a))
            assertTrue(runCatching{sealedLaunch(c,android.app.Activity::class.java,2,"inspect","bad")}.isFailure)
        } finally { first.cancel();second.cancel() }
    }
}
