package cm.naxa.app

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

class NativeFavoritesSharedBoundaryTest {
    @Test fun sharedBrowserFavoritesPersistAndStayPrivate() = runBlocking {
        val url = System.getenv("NAXA_FAVORITES_PARITY_ORIGIN")
        assumeTrue("Requires the isolated QA loopback fixture", url == "http://127.0.0.1:34579")
        val owner = "5ff70dfa-fd9b-40a7-996c-2000dffcc8aa"
        val other = "a2c56a07-a736-4eed-a72c-d840307b1311"
        val web = "cef866a6-18b5-410e-b2de-fa2909a72b10"
        val native = "b1a9a071-b7c9-403a-bf0a-960cc7e0f393"
        val http = OkHttpClient()
        fun transport(user: String, token: String = user) = NativeFavoritesTransport(url!!, user) { request: Request.Builder ->
            http.newCall(request.header("Authorization", "Bearer $token").build()).execute().use { response ->
                check(response.isSuccessful) { "HTTP ${response.code}" }
                response.body!!.string()
            }
        }
        val browserFavorite = transport(owner).read().single()
        assertEquals(web, browserFavorite.getString("produit_ref"))
        assertEquals("Produit Web QA", browserFavorite.getString("nom"))
        assertEquals(175, browserFavorite.getInt("prix"))
        transport(owner).remove(web)
        assertTrue(transport(owner).read(web).isEmpty())
        transport(owner).add(JSONObject().put("id", native).put("nom", "Produit Android QA").put("dosage", "10 mg"))
        assertEquals(native, transport(owner).read().single().getString("produit_ref"))
        assertTrue(transport(other).read().isEmpty())
        assertEquals("HTTP 403", runCatching { transport(owner, other).read() }.exceptionOrNull()?.message)
    }
}
