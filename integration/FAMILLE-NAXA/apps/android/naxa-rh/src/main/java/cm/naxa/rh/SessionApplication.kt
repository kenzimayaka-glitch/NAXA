package cm.naxa.rh

import android.app.Application
import java.net.HttpURLConnection
import java.net.URI
import java.io.ByteArrayOutputStream
import java.io.IOException
import org.json.JSONObject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

// Only an in-process identity provider may install a session. Nothing comes from
// an exported activity, a deep link or persistent storage. All access decisions
// remain with the API. A cancelled or expired session cannot publish a late read.
internal class ReadSession(val endpoint: String, private val bearer: String, private val expiresAt: Long) {
    private val deadline = android.os.SystemClock.elapsedRealtime() +
        (expiresAt - System.currentTimeMillis()).coerceIn(0L, 86_400_000L)
    init {
        val uri = URI(endpoint)
        require((uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.rawUserInfo == null &&
            uri.rawPath.isNullOrEmpty() && uri.rawQuery == null && uri.rawFragment == null) ||
            (BuildConfig.DEBUG && endpoint == "http://127.0.0.1:17863"))
        require(bearer.length in 1..8192 && bearer.all { it.code in 33..126 && it != ',' })
        require(remaining() > 0)
    }
    @Volatile private var revoked = false
    fun revoke() { revoked = true }
    fun remaining(): Long = if (revoked) 0L else minOf(
        deadline - android.os.SystemClock.elapsedRealtime(), expiresAt - System.currentTimeMillis()
    ).coerceAtLeast(0L)

    fun post(path: String, payload: JSONObject): Pair<Int, JSONObject?> {
        if (remaining() == 0L) return 401 to null
        val connection = URI(endpoint + path).toURL().openConnection() as HttpURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.useCaches = false
            connection.connectTimeout = 6000
            connection.readTimeout = 8000
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Cache-Control", "no-store")
            connection.setRequestProperty("Authorization", "Bearer " + bearer)
            val bytes = payload.toString().toByteArray(Charsets.UTF_8)
            connection.setFixedLengthStreamingMode(bytes.size)
            connection.outputStream.use { it.write(bytes) }
            val status = connection.responseCode
            if (status != 200) return status to null
            if (!connection.contentType?.substringBefore(';')?.trim().equals("application/json", true))
                throw IOException("Invalid response type")
            val body = ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(4096)
                while (true) {
                    val count = input.read(buffer)
                    if (count == -1) break
                    if (count + body.size() > 262144) throw IOException("Response too large")
                    body.write(buffer, 0, count)
                }
            }
            if (remaining() == 0L) return 401 to null
            return status to JSONObject(body.toString("UTF-8"))
        } finally {
            connection.disconnect()
        }
    }
}

internal class SessionApplication : Application(), DirectoryHost {
    private val state = MutableStateFlow<DirectoryBinding?>(null)
    override val directorySession = state.asStateFlow()
    private val runtime = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var expiry: Job? = null
    private var current: ReadSession? = null

    @Synchronized fun disconnect() {
        current?.revoke()
        current = null
        expiry?.cancel()
        expiry = null
        state.value = null
    }
    @Synchronized private fun invalidate(session: ReadSession) {
        if (current === session) disconnect()
    }

    @Synchronized fun connect(bearer: String, expiresAt: Long, scope: DirectoryScope, granted: Boolean,
        origin: String = BuildConfig.API_ORIGIN) {
        disconnect()
        require(origin == BuildConfig.API_ORIGIN || (BuildConfig.DEBUG && origin == "http://127.0.0.1:17863"))
        val session = ReadSession(origin, bearer, expiresAt)
        require(listOf(scope.organization,scope.site,scope.member).all {
            it.matches(Regex("[A-Za-z0-9][A-Za-z0-9_.:-]{0,127}"))
        })
        val binding = DirectoryBinding(scope, granted) { request ->
            if (request.scope != scope || !granted) return@DirectoryBinding DirectoryResponse.Denied
            val payload = JSONObject().put("site",scope.site)
            val (status, body) = session.post("/v1/organizations/" + scope.organization + "/directory", payload)
            when {
                status == 401 || status == 403 -> {
                    invalidate(session)
                    DirectoryResponse.Denied
                }
                body == null -> DirectoryResponse.Unavailable
                body.get("organization") != scope.organization || body.get("member") != scope.member ||
                    body.get("site") != scope.site -> {
                    invalidate(session)
                    DirectoryResponse.Denied
                }
                else -> {
                    val array = body.getJSONArray("entries")
                    require(array.length() <= 1000)
                    val rows = List(array.length()) { index ->
                        val entry = array.getJSONObject(index)
                        val id = entry.get("id") as String
                        val name = entry.get("displayName") as String
                        require(id.length <= 128 && name.length <= 180)
                        DirectoryEntry(id, name)
                    }
                    DirectoryResponse.Page(DirectoryPage(scope, rows))
                }
            }
        }
        current = session
        state.value = binding
        expiry = runtime.launch {
            delay(session.remaining())
            invalidate(session)
        }
    }
}
