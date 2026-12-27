package cm.naxa.services.beneficiary

import android.content.pm.PackageManager
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test

class SyntheticCreditEventTest {
    private val app = InstrumentationRegistry.getInstrumentation().targetContext
    private val registry = enrollments(app)
    private val orange = UUID.randomUUID().toString()
    private val mtn = UUID.randomUUID().toString()

    private fun isolated(block: () -> Unit) {
        check(app.packageName == "cm.naxa.services.beneficiary.dualtest")
        for (permission in listOf("android.permission.RECEIVE_SMS", "android.permission.INTERNET")) {
            assertEquals(PackageManager.PERMISSION_DENIED, app.checkSelfPermission(permission))
        }
        registry.clear()
        try {
            registry.enroll("orange_money", orange)
            registry.enroll("mtn_momo", mtn)
            block()
        } finally {
            registry.clear()
        }
    }

    @Test fun twoSyntheticEventsOneAccountSeparateReceipts() = isolated {
        val account = UUID.randomUUID().toString()
        SecureVault.put(app, "supabase_user_id", account)
        try {
            val cases = listOf(
                Triple("OrangeMoney", orange, "payment de 237600000001 TEST par 600000002 CLIENT reussi. informations detaillees: ID transaction: TEST1234, montant transaction: 3000 fcfa"),
                Triple("MobileMoney", mtn, "Vous avez reçu 3000 FCFA de TEST (237600000002) sur votre compte Mobile Money à 2026-12-01 10:00:00. Financial transaction id: TEST5678")
            )
            for ((sender, device, sms) in cases) {
                val channel = requireNotNull(CapturePolicy.channel(sender))
                assertNull(registry.route(sender, true))
                registry.consent(channel, device, true)
                val route = requireNotNull(registry.route(sender, true))
                assertEquals(device, route.device)
                val body = requireNotNull(CapturePolicy.multipart(sms.chunked(34)))
                assertTrue(CapturePolicy.creditCandidate(route.channel, body))
                assertFalse(CapturePolicy.creditCandidate(route.channel, body + " PIN 1234"))
                assertFalse(CapturePolicy.creditCandidate(route.channel, cases.first { it.second != device }.third))
                assertTrue(CaptureIncidents.begin(app, device))
                val response = CapturePolicy.guardedExchange({
                    SecureVault.get(app, "supabase_user_id") == account && registry.route(sender, true) == route
                }) { "pending" }
                assertTrue(CapturePolicy.acknowledged(response))
                assertEquals(1, CaptureIncidents.outstanding(app, device))
            }
            assertTrue(CaptureIncidents.confirm(app, mtn))
            assertEquals(1, CaptureIncidents.outstanding(app, orange))
            assertEquals(0, CaptureIncidents.outstanding(app, mtn))
            assertTrue(CaptureIncidents.confirm(app, orange))
        } finally {
            SecureVault.remove(app, "supabase_user_id")
        }
    }

    @Test fun staleAcknowledgementCannotAffectRenewedConsent() = isolated {
        registry.consent("orange_money", orange, true)
        registry.consent("mtn_momo", mtn, true)
        val original = requireNotNull(registry.route("MobileMoney", true))
        val result = runCatching {
            CapturePolicy.guardedExchange({ registry.route("MobileMoney", true) == original }) {
                registry.consent("mtn_momo", mtn, false)
                registry.consent("mtn_momo", mtn, true)
                "matched"
            }
        }
        assertTrue(result.exceptionOrNull() is IllegalStateException)
        registry.report(original, "obsolete")
        assertNull(registry.lastStatus("mtn_momo"))
        assertNotEquals(original, registry.route("MobileMoney", true))
        assertEquals(orange, registry.route("OrangeMoney", true)?.device)
    }
}
