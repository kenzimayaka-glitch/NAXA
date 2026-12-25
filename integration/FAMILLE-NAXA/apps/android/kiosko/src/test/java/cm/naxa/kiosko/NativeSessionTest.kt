package cm.naxa.kiosko

import cm.naxa.session.*
import org.json.JSONObject
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test
import java.util.Base64

class NativeSessionTest {
    private val id = "10000000-0000-4000-8000-000000000011"
    private val other = "20000000-0000-4000-8000-000000000022"
    private val e = PublicEndpoint("https://local.invalid", "sb_publishable_fixture")
    private val now = System.currentTimeMillis()
    private fun token(actor: String = id, seconds: Int = 3600): String {
        val claims = JSONObject().put("sub", actor).put("session_id", other).put("exp", now / 1000 + seconds)
        return "header." + Base64.getUrlEncoder().withoutPadding().encodeToString(claims.toString().toByteArray()) + ".fixture"
    }
    @Test fun expiryCannotExtendOrSwapIdentity() {
        assertEquals(now + 300000, expiry(token(), id, 300, now))
        assertTrue(runCatching { expiry(token(other), id, 300, now) }.isFailure)
        assertTrue(runCatching { expiry(token(seconds = -1), id, 300, now) }.isFailure)
    }
    @Test fun rejectMisconfiguration() {
        for (url in listOf("http://local.invalid", "https://user@local.invalid", "https://local.invalid/?x"))
            assertTrue(runCatching { PublicEndpoint(url, e.key) }.isFailure)
        assertTrue(runCatching { PublicEndpoint(e.origin, "non-public") }.isFailure)
    }
    private var actor = id
    private val request: Request = { path, data, access ->
        when (path) {
            "/functions/v1/kiosko-identity-v2" -> {
                assertEquals("KS-TEST", data!!.getString("identifier"))
                assertNull(access)
                JSONObject().put("access_token", token()).put("actor", id).put("ok", true)
            }
            "/auth/v1/user" -> JSONObject().put("id", id)
            "/rest/v1/rpc/kiosko_gateway" -> {
                assertEquals("workspace_context", data!!.getString("p_operation"))
                assertNotNull(access)
                JSONObject().put("app_code", "kiosko").put("app_id", other).put("actor", actor)
                    .put("sites", JSONArray()).put("billing_orgs", JSONArray())
            }
            else -> error("Unexpected operation")
        }
    }
    @Test fun reconnectScope() {
        val session = KioskoAccess.signIn(e, " ks-test ", "fixture1", request)
        session.revalidate()
        actor = other
        assertTrue(runCatching { session.revalidate() }.isFailure)
        actor = id
        assertTrue(runCatching { session.revalidate() }.isFailure)
    }
    @Test fun refuseLegacyOrInvalidInputBeforeSending() {
        listOf("KS-" + "0".repeat(20), "KS-1", "KS-OK--X").forEach {
            var sent = false
            assertTrue(runCatching { KioskoAccess.signIn(e, it, "fixture1") { _, _, _ -> sent = true; error("unexpected") } }.isFailure)
            assertFalse(sent)
        }
    }
}
