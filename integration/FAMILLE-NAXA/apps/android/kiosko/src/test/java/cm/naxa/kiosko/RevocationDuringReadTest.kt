package cm.naxa.kiosko

import cm.naxa.session.*
import org.json.JSONObject
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test
import java.util.Base64

class RevocationDuringReadTest {
    private val id = "10000000-0000-4000-8000-000000000011"
    private val other = "20000000-0000-4000-8000-000000000022"
    private val e = PublicEndpoint("https://local.invalid", "sb_publishable_fixture")
    private val now = System.currentTimeMillis()
    private fun token(actor: String = id, seconds: Int = 3600): String {
        val claims = JSONObject().put("sub", actor).put("session_id", other).put("exp", now / 1000 + seconds)
        return "header." + Base64.getUrlEncoder().withoutPadding().encodeToString(claims.toString().toByteArray()) + ".fixture"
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
    @Test fun logoutDuringGatewayCannotReopenSite() {
        var between: () -> Unit = {}
        val grant = KioskoAccess.signIn(e, "KS-TEST","fixture1") { p,b,t ->
            request(p,b,t).also { if (p.endsWith("kiosko_gateway")) between() }
        }
        grant.revalidate()
        between = { grant.clear() }
        assertTrue(runCatching { grant.revalidate() }.isFailure)
        between = {}
        assertTrue(runCatching { grant.revalidate() }.isFailure)
    }
    @Test fun changeOfSiteOrPasswordResetInFlightDisablesSession() {
        for (reset in listOf(false,true)) {
            var revoke = false
            var userCalls = 0
            val grant = KioskoAccess.signIn(e,"KS-TEST","fixture1") { p,b,t ->
                val j = request(p,b,t) as JSONObject
                if (revoke && p.endsWith("user") && reset && ++userCalls > 1)
                    j.put("app_metadata", JSONObject().put("must_change_password",true))
                if (revoke && p.endsWith("gateway") && !reset) j.put("sites",JSONArray().put(other))
                j
            }
            revoke=true
            assertTrue(runCatching { grant.revalidate() }.isFailure)
            revoke=false
            assertTrue(runCatching { grant.revalidate() }.isFailure)
        }
    }
}
