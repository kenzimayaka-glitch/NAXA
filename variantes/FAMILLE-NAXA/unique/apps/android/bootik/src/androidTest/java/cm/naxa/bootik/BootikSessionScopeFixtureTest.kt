package cm.naxa.bootik

import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BootikSessionScopeFixtureTest {
    @Test fun refreshedSiteScopeAndProvisionalSessionDoNotCallTheSiteRead() = runBlocking {
        val called = mutableListOf<String>()
        val api = BootikApi("https://fixture.invalid", "synthetic-installation", null, { true }) { endpoint, body, _ ->
            assertEquals("operation", endpoint)
            assertEquals("catalog", body.getString("action"))
            val site = body.getString("site_id")
            called += site
            JSONObject().put("app_id", "BOOTIK").put("organization_id", "fixture-org")
                .put("member_id", "fixture-member").put("site_id", site)
                .put("action", "catalog").put("state", "acknowledged")
                .put("result", JSONObject().put("fixture_site", site))
        }
        val before = BootikSession("fixture-session", "fixture-member", "fixture-org", "manager",
            listOf(BootikSite("site-a", "A"), BootikSite("site-b", "B")), Long.MAX_VALUE)
        val after = before.copy(sites = listOf(BootikSite("site-b", "B")))
        assertEquals("site-a", api.operation(before, "site-a", "catalog", JSONObject()).getString("fixture_site"))
        val revoked = runCatching { api.operation(after, "site-a", "catalog", JSONObject()) }
        assertTrue(revoked.exceptionOrNull() is IllegalArgumentException)
        val provisional = runCatching {
            api.operation(after.copy(requirePasswordChange = true), "site-b", "catalog", JSONObject())
        }
        assertTrue(provisional.exceptionOrNull() is IllegalArgumentException)
        assertEquals("site-b", api.operation(after, "site-b", "catalog", JSONObject()).getString("fixture_site"))
        assertEquals(listOf("site-a", "site-b"), called)
    }

    @Test fun refreshAdoptsOnlyTheSiteListReturnedByTheCurrentContract() = runBlocking {
        val now = System.currentTimeMillis()
        val requests = mutableListOf<String>()
        val api = BootikApi("https://fixture.invalid", "synthetic-installation", null, { true }) { endpoint, body, _ ->
            requests += endpoint
            assertEquals("refresh", endpoint)
            assertEquals("synthetic-installation", body.getString("installation_id"))
            JSONObject()
                .put("sites", org.json.JSONArray().put(JSONObject().put("id", "site-b").put("name", "B")))
                .put("member_id", "fixture-member").put("organization_id", "fixture-org")
                .put("role", "manager").put("expires_at", now + 120_000L)
                .put("access_token", "fixture-only-access-value").put("app_id", "BOOTIK")
                .put("server_now", now).put("offline_until", now + 60_000L)
                .put("scope_stamp", "a".repeat(32)).put("refresh_token", "fixture-only-renewal-value")
        }
        val renewed = api.refresh("fixture-only-prior-value")
        assertEquals(listOf("site-b"), renewed.sites.map { it.id })
        assertEquals("manager", renewed.role)
        assertTrue(renewed.permits("site-b"))
        assertTrue(!renewed.permits("site-a"))
        assertEquals(listOf("refresh"), requests)
    }
}
