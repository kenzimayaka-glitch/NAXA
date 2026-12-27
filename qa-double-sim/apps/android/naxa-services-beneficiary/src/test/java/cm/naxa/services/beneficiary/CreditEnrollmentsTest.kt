package cm.naxa.services.beneficiary

import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class CreditEnrollmentsTest {
    private val storage = mutableMapOf<String, String>()
    private fun open() = CreditEnrollments({ storage[it] }, { k, v -> storage[k] = v }, { storage.remove(it) })
    private val accounts = open()
    private val orange = "orange_money"
    private val mtn = "mtn_momo"
    private val first = UUID.randomUUID().toString()
    private val second = UUID.randomUUID().toString()

    private fun both() {
        accounts.enroll(orange, first)
        accounts.consent(orange, first, true)
        accounts.enroll(mtn, second)
        accounts.consent(mtn, second, true)
    }

    @Test fun routesEachSenderIndependentlyAfterRestart() {
        both()
        val next = open()
        assertEquals(first, next.route("OrangeMoney", true)?.device)
        assertEquals(second, next.route("MobileMoney", true)?.device)
        assertNull(next.route("Unknown", true))
        assertNull(next.route(null, true))
        assertNull(next.route("MobileMoney", false))
        assertNull(next.route("OrangeMoney", false))
    }

    @Test fun grantingOneChannelDoesNotEnableTheOther() {
        accounts.enroll(mtn, second)
        accounts.enroll(orange, first)
        accounts.consent(orange, first, true)
        assertNull(accounts.route("MobileMoney", true))
        assertEquals(first, accounts.route("OrangeMoney", true)?.device)
    }

    @Test fun revocationInvalidatesQueuedCaptureEvenAfterReactivation() {
        both()
        val queued = requireNotNull(accounts.route("OrangeMoney", true))
        accounts.consent(orange, first, false)
        assertNull(accounts.route("OrangeMoney", true))
        assertEquals(second, accounts.route("MobileMoney", true)?.device)
        accounts.consent(orange, first, true)
        assertNotEquals(queued, accounts.route("OrangeMoney", true))
        accounts.report(queued, "obsolete")
        assertNull(accounts.lastStatus(orange))
    }

    @Test fun reEnrollmentResetsOnlySelectedOperator() {
        both()
        accounts.enroll(mtn, UUID.randomUUID().toString())
        assertNull(accounts.route("MobileMoney", true))
        assertEquals(first, accounts.route("OrangeMoney", true)?.device)
        assertTrue(runCatching { accounts.consent(mtn, second, true) }.isFailure)
    }

    @Test fun refusesDuplicateIdentifierAndUnknownChannel() {
        both()
        assertTrue(runCatching { accounts.enroll(mtn, first) }.isFailure)
        assertTrue(runCatching { accounts.enroll("unknown", first) }.isFailure)
        assertEquals(second, accounts.route("MobileMoney", true)?.device)
    }

    @Test fun preservesLegacyOperatorWithoutExtendingConsent() {
        storage.putAll(mapOf("channel" to orange, "device" to first, "consent" to "true"))
        accounts.enroll(mtn, second)
        assertEquals(first, accounts.route("OrangeMoney", true)?.device)
        assertNull(accounts.route("MobileMoney", true))
        accounts.consent(orange, first, false)
        assertNull(open().route("OrangeMoney", true))
        assertFalse(storage.containsKey("consent"))
    }

    @Test fun restoringAndroidPermissionDoesNotAutomaticallyEnableBoth() {
        both()
        accounts.disableAll()
        accounts.consent(mtn, second, true)
        assertNull(accounts.route("OrangeMoney", true))
        assertEquals(second, accounts.route("MobileMoney", true)?.device)
    }

    @Test fun independentStatusesAndLogout() {
        both()
        accounts.report(requireNotNull(accounts.route("OrangeMoney", true)), "orange")
        accounts.report(requireNotNull(accounts.route("MobileMoney", true)), "mtn")
        assertEquals("orange", accounts.lastStatus(orange))
        assertEquals("mtn", accounts.lastStatus(mtn))
        accounts.clear()
        assertTrue(storage.isEmpty())
        assertNull(open().route("OrangeMoney", true))
        assertNull(open().route("MobileMoney", true))
    }

    @Test fun withdrawalDuringTransmissionDoesNotAcknowledgeAStaleCapture() {
        both()
        val queued = accounts.route("OrangeMoney", true)
        val attempt = runCatching {
            CapturePolicy.guardedExchange({ accounts.route("OrangeMoney", true) == queued }) {
                accounts.consent(orange, first, false)
                "received"
            }
        }
        assertTrue(attempt.isFailure)
        assertEquals(second, accounts.route("MobileMoney", true)?.device)
    }

    @Test fun incompleteOrMixedCreditTextsAreRejected() {
        assertNull(CapturePolicy.multipart(listOf("Payment de", null)))
        assertNull(CapturePolicy.multipart(listOf("x".repeat(8000), "x")))
        val text = requireNotNull(CapturePolicy.multipart(listOf(
            "Vous avez reçu 3 000 FCFA de TEST. ", "Financial Transaction ID: TEST1234"
        )))
        assertTrue(CapturePolicy.creditCandidate(mtn, text))
        assertFalse(CapturePolicy.creditCandidate(orange, text))
        assertFalse(CapturePolicy.creditCandidate(mtn, "$text Votre code P.I.N. est confidentiel"))
    }
}
