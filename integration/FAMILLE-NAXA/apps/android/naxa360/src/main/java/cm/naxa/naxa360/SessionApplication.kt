package cm.naxa.naxa360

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

internal class SessionApplication : Application(), CockpitHost {
    private val state = MutableStateFlow<CockpitBinding?>(null)
    override val cockpit = state.asStateFlow()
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

    @Synchronized fun connect(bearer: String, expiresAt: Long, tenant: String, indicators: List<CockpitPreviewRead.Request>,
        origin: String = BuildConfig.API_ORIGIN) {
        disconnect()
        require(origin == BuildConfig.API_ORIGIN || (BuildConfig.DEBUG && origin == "http://127.0.0.1:17863"))
        val session = ReadSession(origin, bearer, expiresAt)
        require(indicators.isNotEmpty() && indicators.size <= 4)
        val first = indicators.first()
        require(indicators.all { it.tenant == tenant && it.type != null &&
            it.subjectId == first.subjectId && it.scope == first.scope && it.asOf == first.asOf })
        val allowed = indicators.toList()
        val port = CockpitPreviewRead.Port { request ->
            if (allowed.none { it === request }) return@Port CockpitPreviewRead.Reply(request,403,null)
            val payload = JSONObject().put("type", request.type.name.lowercase(java.util.Locale.ROOT))
                .put("scope",JSONObject(request.scope)).put("subjectId",request.subjectId).put("asOf",request.asOf)
            val (status, body) = session.post("/v1/tenants/" + tenant + "/calculations/preview",payload)
            if (status == 401 || status == 403) invalidate(session)
            CockpitPreviewRead.Reply(request, status, body?.let { fields(it) })
        }
        val binding = CockpitBinding(tenant,first,port,allowed.drop(1))
        current = session
        state.value = binding
        expiry = runtime.launch {
            delay(session.remaining())
            invalidate(session)
        }
    }
}

private fun fields(json: JSONObject, level: Int = 0): Map<String,Any?> {
    require(level < 2)
    return json.keys().asSequence().associateWith { k ->
        when (val value = json.get(k)) {
            JSONObject.NULL -> null
            is JSONObject -> fields(value,level+1)
            else -> value
        }
    }
}
