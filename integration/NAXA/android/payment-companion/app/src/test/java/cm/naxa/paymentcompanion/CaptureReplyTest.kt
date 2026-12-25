package cm.naxa.paymentcompanion

import org.junit.Assert.*
import org.junit.Test

class CaptureReplyTest {
    @Test fun emptyOrCrossRouteSuccessDoesNotClosePendingEvidence() {
        for (status in listOf(null,"","paid","waiting_for_pair","auto_confirmed_admin_sms")) {
            assertTrue(runCatching { CaptureReply.status(false,true,status,null,false) }.isFailure)
        }
        assertTrue(runCatching { CaptureReply.status(false,false,"duplicate",null,false) }.isFailure)
        assertEquals("received_for_matching",CaptureReply.status(false,true,"waiting_for_pair","event-1",false))
        assertEquals("received_for_matching",CaptureReply.status(false,true,"duplicate",null,false))
    }
    @Test fun settlementRequiresBothReceiptAndEvent() {
        for(s in listOf("auto_confirmed_admin_sms","auto_confirmed_partner_subscription")) {
            assertTrue(runCatching { CaptureReply.status(true,true,s,"event",false) }.isFailure)
            assertTrue(runCatching { CaptureReply.status(true,true,s,null,true) }.isFailure)
            assertEquals(s,CaptureReply.status(true,true,s,"event",true))
        }
        assertEquals("manual_review",CaptureReply.status(true,true,"manual_review",null,false))
    }
    @Test fun notificationIsEvidenceOnly() {
        assertFalse(CaptureReply.notification(true,"manual_review",null))
        assertFalse(CaptureReply.notification(true,"confirmed","id"))
        assertFalse(CaptureReply.notification(false,"duplicate",null))
        assertTrue(CaptureReply.notification(true,"manual_review","id"))
        assertTrue(CaptureReply.notification(true,"duplicate",null))
    }
}
