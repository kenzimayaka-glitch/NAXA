package cm.naxa.naxa360

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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
internal fun validBearer(value: String) =
    value.length in 1..8192 && value.all { it.code in 33..126 && it != ',' }

internal class ReadSession(val endpoint: String, private val bearer: String, private val expiresAt: Long,
    private val tls: javax.net.ssl.SSLSocketFactory? = null,
    private val hosted: Boolean = false,
    private val receipt: OrganizationAccess? = null,
    private val time: ServerTime? = null,
    private val transportOnly: Boolean = false,
    private val elapsed: () -> Long = { android.os.SystemClock.elapsedRealtime() }) {
    val clock: java.time.Clock = time ?: java.time.Clock.systemUTC()
    private val opened = elapsed()
    private val budget = if (transportOnly) expiresAt else (expiresAt - clock.millis()).coerceIn(0L,86_400_000L)
    init {
        val uri = URI(endpoint)
        require((uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.rawUserInfo == null &&
            uri.rawPath.isNullOrEmpty() && uri.rawQuery == null && uri.rawFragment == null) ||
            (isInstrumentedEndpoint(endpoint)))
        if(hosted) require((isInstrumentedEndpoint(endpoint) || (orgConfigured() && endpoint==orgOrigin())) && tls==null)
        if (transportOnly) require(hosted && time==null && expiresAt in 1L..20000L && receipt==null)
        else require(time!=null || isInstrumentedEndpoint(endpoint) || BuildConfig.DEBUG)
        require(validBearer(bearer))
        require(remaining() > 0)
    }
    @Volatile private var revoked = false
    fun revoke() { revoked = true }
    internal fun authorizedFor(access: OrganizationAccess) =
        hosted && receipt === access && remaining() > 0L && expiresAt == access.expires && bearer == access.token
    fun remaining(): Long {
        if (revoked) return 0L
        val age = elapsed() - opened
        val left = if (age !in 0L until budget) 0L else if (transportOnly) budget-age else
            runCatching { minOf(budget-age, expiresAt-clock.millis()) }.getOrDefault(0L)
        if (left<=0) revoke()
        return if (revoked) 0L else left
    }

    fun post(path: String, payload: JSONObject, sampled: ((ServerTime)->Unit)? = null): Pair<Int, JSONObject?> {
        if (transportOnly) require((path==PASSWORD_PATH && sampled!=null && bearer==BuildConfig.ORG_PUBLIC) ||
            path=="/auth/v1/logout?scope=local")
        if (remaining() == 0L) return 401 to null
        val connection = URI(endpoint + path).toURL().openConnection() as HttpURLConnection
        try {
            if(tls!=null)(connection as javax.net.ssl.HttpsURLConnection).sslSocketFactory=tls
            connection.instanceFollowRedirects = false
            connection.useCaches = false
            connection.connectTimeout = 6000
            connection.readTimeout = 8000
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("X-Naxa-Preview-Context", "1")
            connection.setRequestProperty("Cache-Control", "no-store")
            if(hosted && !isInstrumentedEndpoint(endpoint))connection.setRequestProperty("apikey",BuildConfig.ORG_PUBLIC)
            if(!hosted || path!=PASSWORD_PATH)connection.setRequestProperty("Authorization", "Bearer " + bearer)
            val bytes = payload.toString().toByteArray(Charsets.UTF_8)
            connection.setFixedLengthStreamingMode(bytes.size)
            val started = elapsed()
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
                    if (count + body.size() > (when(path){ BOOK_PATH->5700000; RULES_PATH->1100000; else->262144 })) throw IOException("Response too large")
                    body.write(buffer, 0, count)
                }
            }
            if (remaining() == 0L) return 401 to null
            val json = JSONObject(body.toString("UTF-8"))
            if (sampled != null) sampled(ServerTime.read(connection, endpoint+path, started, time, elapsed))
            if (remaining()==0L) return 401 to null
            return status to json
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

    // Installed only by the trusted, in-process identity host.
    var issuer by androidx.compose.runtime.mutableStateOf<DeviceIssuer?>(null)
        private set
    override fun onCreate() {
        super.onCreate()
        if (!BuildConfig.DEBUG && BuildConfig.API_ORIGIN.startsWith("https://")) {
            installIssuer(ManagedDeviceIssuer(this))
        }
    }
    private var pending: String? = null
    private var activating = false
    @Synchronized fun installIssuer(provider: DeviceIssuer?) {
        disconnect()
        issuer = provider
    }
    @Synchronized fun beginActivation(provider: DeviceIssuer): String {
        check(issuer === provider && current == null && BuildConfig.API_ORIGIN.startsWith("https://"))
        return java.util.UUID.randomUUID().toString().also { pending = it }
    }
    @Synchronized fun completeActivation(nonce: String, install: () -> Unit) {
        check(pending == nonce && current == null)
        pending = null
        activating = true
        try { install() } finally { activating = false }
    }
    private var orgAccess:OrganizationAccess? = null
    @Synchronized internal fun startOrganizationLogin(origin:String=orgOrigin()): String {
        check((isInstrumentedEndpoint(origin) || (orgConfigured() && origin==orgOrigin())) && current==null && issuer==null)
        return java.util.UUID.randomUUID().toString().also { pending=it }
    }
    @Synchronized internal fun completeOrganizationLogin(id:String, access:OrganizationAccess,origin:String=orgOrigin()) {
        check((isInstrumentedEndpoint(origin) || (orgConfigured() && origin==orgOrigin())) && current==null && issuer==null && pending==id)
        pending=null
        OfflineResume.clear(this)
        val session=ReadSession(origin,access.token,access.expires,hosted=true,receipt=access,time=access.time)
        bind(session,access.organization,access.requests(),access)
        orgAccess=if(isInstrumentedEndpoint(origin))null else access
    }
    var personal by androidx.compose.runtime.mutableStateOf<PersonalConnection?>(null)
        private set
    @Synchronized internal fun completePersonalLogin(id:String,access:PersonalAccess){
        check(orgConfigured() && current==null && issuer==null && pending==id)
        OfflineResume.clear(this)
        val session=ReadSession(orgOrigin(),access.token,access.expiry,hosted=true,time=access.time)
        pending=null
        current=session
        personal=PersonalConnection(access,session)
        expiry=runtime.launch{
            delay(session.remaining())
            invalidate(session)
        }
    }
    @Synchronized internal fun closePersonal(request:PersonalConnection){
        if(personal===request)disconnect()
    }
    @Synchronized fun expireOnResume() {
        if (current?.remaining()==0L) disconnect()
    }
    @Synchronized fun disconnect() {
        if(personal!=null) OfflineResume.clear(this)
        val personalToken=personal?.access?.token
        personal=null
        if(personalToken!=null)runtime.launch(Dispatchers.IO){endOrganizationSession(personalToken)}
        val old=orgAccess
        orgAccess=null
        if(old!=null)runtime.launch(Dispatchers.IO){ endOrganizationSession(old.token) }
        pending = null
        current?.revoke()
        current = null
        expiry?.cancel()
        expiry = null
        state.value = null
    }
    @Synchronized private fun active(session: ReadSession): Boolean =
        current === session && session.remaining() > 0L

    @Synchronized private fun invalidate(session: ReadSession) {
        if (current === session) disconnect()
    }

    @Synchronized fun connect(bearer: String, expiresAt: Long, tenant: String, indicators: List<CockpitPreviewRead.Request>,
        origin: String = BuildConfig.API_ORIGIN, tls: javax.net.ssl.SSLSocketFactory? = null, time: ServerTime? = null) {
        disconnect()
        check(activating || (isInstrumentedEndpoint(origin)))
        require(origin == BuildConfig.API_ORIGIN || (isInstrumentedEndpoint(origin)))
        if (!BuildConfig.DEBUG) require(tls != null)
        bind(ReadSession(origin, bearer, expiresAt, tls, time=time),tenant,indicators,null)
    }

    private fun bind(session:ReadSession,tenant:String,indicators:List<CockpitPreviewRead.Request>,access:OrganizationAccess?) {
        require(indicators.isNotEmpty() && indicators.size <= 4)
        val first = indicators.first()
        require(indicators.all { it.tenant == tenant && it.type != null &&
            it.subjectId == first.subjectId && it.scope == first.scope && it.asOf == first.asOf })
        val allowed = indicators.toList()
        val port = CockpitPreviewRead.Port { request ->
            if (allowed.none { it === request }) return@Port CockpitPreviewRead.Reply(request,403,null)
            if (!active(session)) return@Port CockpitPreviewRead.Reply(request,401,null)
            val (status, body) = if (access == null) {
                val payload = JSONObject().put("type", request.type.name.lowercase(java.util.Locale.ROOT))
                    .put("scope",JSONObject(request.scope)).put("subjectId",request.subjectId).put("asOf",request.asOf)
                session.post("/v1/tenants/" + tenant + "/calculations/preview",payload)
            } else access.call(session,request)
            if (status == 401 || status == 403) {
                invalidate(session)
                return@Port CockpitPreviewRead.Reply(request,status,null)
            }
            val result = try { body?.let { fields(it) } } catch (e: IllegalArgumentException) {
                if (access == null) throw e
                invalidate(session)
                return@Port CockpitPreviewRead.Reply(request,403,null)
            }
            if (access != null && status == 200 && (result == null || !access.accepts(request,result))) {
                invalidate(session)
                return@Port CockpitPreviewRead.Reply(request,403,null)
            }
            // A transport reply must itself attest the context. Reusing the
            // outgoing request as proof would accept a stale or misrouted KPI.
            if (access == null && result?.get("status") == "PREVIEW" && !request.matchesPreview(result)) {
                invalidate(session)
                return@Port CockpitPreviewRead.Reply(request, 403, null)
            }
            if (!active(session)) return@Port CockpitPreviewRead.Reply(request,401,null)
            CockpitPreviewRead.Reply(request, status, result)
        }
        val binding = CockpitBinding(tenant,first,port,allowed.drop(1),access?.let { WorkspaceSource(it,session) })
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
