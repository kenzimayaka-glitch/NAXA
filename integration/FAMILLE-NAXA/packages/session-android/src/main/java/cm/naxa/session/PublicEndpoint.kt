package cm.naxa.session

import java.net.URL
import java.util.Base64
import javax.net.ssl.HttpsURLConnection
import org.json.JSONObject
import org.json.JSONTokener

/** Only a build-time origin and a public key. Never accept a network destination from an Intent. */
class PublicEndpoint(val origin: String, val key: String) {
    init {
        require(origin.matches(Regex("https://[A-Za-z0-9-]+(?:[.][A-Za-z0-9-]+)+")))
        require(key.matches(Regex("sb_publishable_[A-Za-z0-9_-]+")))
    }

    fun request(path: String, payload: JSONObject?, access: String?): Any {
        require(path.startsWith("/auth/v1/") || path.startsWith("/rest/v1/rpc/") ||
            path == "/functions/v1/kiosko-identity-v2")
        val c = URL(origin + path).openConnection() as HttpsURLConnection
        try {
            c.instanceFollowRedirects = false
            c.useCaches = false
            c.connectTimeout = 10000
            c.readTimeout = 12000
            c.setRequestProperty("apikey", key)
            c.setRequestProperty("Content-Type", "application/json")
            c.setRequestProperty("Cache-Control", "no-store")
            if (access != null) {
                require(isToken(access))
                c.setRequestProperty("Authorization", "Bearer $access")
            }
            if (payload != null) {
                c.requestMethod = "POST"
                c.doOutput = true
                c.outputStream.use { it.write(payload.toString().toByteArray()) }
            }
            check(c.responseCode in 200..299)
            if (c.responseCode == 204) return true
            val raw = StringBuilder()
            c.inputStream.bufferedReader(Charsets.UTF_8).use { stream ->
                val chunk = CharArray(4096)
                while (true) {
                    val count = stream.read(chunk)
                    if (count == -1) break
                    check(raw.length + count <= 2_000_000)
                    raw.append(chunk, 0, count)
                }
            }
            return checkNotNull(JSONTokener(raw.toString()).nextValue())
        } finally {
            c.disconnect()
        }
    }
}

typealias Request = (String, JSONObject?, String?) -> Any
fun isToken(s: String) = s.length in 20..8192 &&
    Regex("[A-Za-z0-9_-]+[.][A-Za-z0-9_-]+[.][A-Za-z0-9_-]+").matches(s)
fun uuid(s: String) = Regex("(?i)[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}").matches(s)

/** Called only after Auth and the app RPC have accepted this token. Claims can only shorten access. */
fun expiry(token: String, actor: String, seconds: Int, now: Long): Long {
    require(isToken(token) && uuid(actor))
    val claims = JSONObject(String(Base64.getUrlDecoder().decode(token.split('.')[1]), Charsets.UTF_8))
    check(claims.get("sub") == actor && uuid(claims.getString("session_id")))
    val exp = claims.get("exp")
    require(exp is Long || exp is Int)
    val end = Math.multiplyExact(claims.getLong("exp"), 1000L)
    require(now in 1 until end)
    return minOf(end, now + seconds * 1000L)
}

interface AuthorizedRead {
    val untilMillis: Long
    /** Drop access synchronously. The UI executes the one-time revocation on an I/O thread. */
    fun signOut(): () -> Unit
    fun clear()
    fun revalidate()
}
