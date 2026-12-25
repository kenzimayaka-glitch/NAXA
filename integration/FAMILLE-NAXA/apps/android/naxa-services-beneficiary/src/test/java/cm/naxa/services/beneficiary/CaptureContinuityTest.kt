package cm.naxa.services.beneficiary

import org.junit.Assert.*
import org.junit.Test

class CaptureContinuityTest {
    @Test fun switchedUserOrDeviceKeepsUnresolvedCounter() {
        val initial=ReviewScope("user","device","mtn_momo")
        for(next in listOf(null,initial.copy(account="other"),initial.copy(device="second"),initial.copy(channel="orange_money"))) {
            var scope:ReviewScope?=initial
            var pending=CapturePolicy.nextOutstanding(0,false)!!
            val reply=runCatching {
                CapturePolicy.guardedExchange({initial.valid(scope)}) { scope=next; "pending" }
            }
            if(reply.isSuccess) pending=CapturePolicy.nextOutstanding(pending,true)!!
            assertTrue(reply.isFailure)
            assertEquals(1,pending)
        }
    }
    @Test fun revokedOrFailedCaptureNeverConfirms() {
        var sent=0
        assertTrue(runCatching { CapturePolicy.guardedExchange({false}) { sent++; "ok" } }.isFailure)
        assertEquals(0,sent)
        assertTrue(runCatching { CapturePolicy.guardedExchange<Unit>({true}) { throw java.io.IOException() } }.isFailure)
        assertEquals("review",CapturePolicy.guardedExchange({true}) { "review" })
    }
    @Test fun missingSegmentCannotProduceDifferentReference() {
        assertNull(CapturePolicy.multipart(listOf("ID: 123",null,"456")))
        assertNull(CapturePolicy.multipart(listOf("ID: 123","","456")))
        assertNull(CapturePolicy.multipart(listOf("X".repeat(8000),"1")))
        assertEquals("ID: 123456",CapturePolicy.multipart(listOf("ID: 123","456")))
    }
}
