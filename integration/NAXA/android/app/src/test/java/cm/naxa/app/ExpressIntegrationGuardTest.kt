package cm.naxa.app

import org.junit.Assert.*
import org.junit.Test

class ExpressIntegrationGuardTest {
    @Test fun mutationsAndPaymentPreparationRequireHealthyReconciledJournal() {
        val checkpoint=ExpressOfflineCheckpoint("11111111-1111-4111-8111-111111111111",
            "22222222-2222-4222-8222-222222222222","a".repeat(64),500L)
        val empty=ExpressOfflineJournal(checkpoint)
        val pending=empty.append("1234567890123")
        val attempted=pending.begin()
        assertTrue(expressCounterReady(true,null))
        assertTrue(expressCounterReady(true,empty))
        assertFalse(expressCounterReady(false,null))
        assertFalse(expressCounterReady(false,empty))
        assertFalse(expressCounterReady(true,pending))
        assertFalse(expressCounterReady(true,attempted))
        assertTrue(expressCounterReady(true,attempted.confirmed(checkpoint)))
    }
}
