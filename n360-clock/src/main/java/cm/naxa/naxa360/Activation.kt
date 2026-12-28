package cm.naxa.naxa360

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.json.JSONObject

// The enrolled device provider obtains a single-use credential from the
// identity service. No intent, user-pasted token, endpoint or role is accepted.
internal class DeviceProof(val bearer:String,val actor:String,val device:String,val expires:Long,val tls:javax.net.ssl.SSLSocketFactory? = null,val time:ServerTime? = null)
internal fun interface DeviceIssuer {
    suspend fun issue(origin:String, application:String, nonce:String, edition:String):DeviceProof
}

internal suspend fun activate(app:SessionApplication, issuer:DeviceIssuer) {
    val nonce = app.beginActivation(issuer)
    val origin = BuildConfig.API_ORIGIN
    val proof = issuer.issue(origin, BuildConfig.APPLICATION_ID, nonce, TERMS_EDITION)
    val issued = requireNotNull(proof.time)
    issued.checkWindow(proof.expires,120000L)
    lateinit var receipt:ServerTime
    val request = JSONObject().put("requestId",nonce).put("app",BuildConfig.APPLICATION_ID)
        .put("edition",TERMS_EDITION).put("deviceId",proof.device)
    val (status, reply) = withContext(Dispatchers.IO) {
        ReadSession(origin, proof.bearer, proof.expires, proof.tls, time=issued).post("/v1/activation/continue",request) { receipt=it }
    }
    require(status == 200)
    val body = requireNotNull(reply)
    fun field(key:String) = (body.get(key) as String).also {
        require(it.matches(Regex("[A-Za-z0-9][A-Za-z0-9_.:-]{0,127}")))
    }
    require(field("requestId")==nonce && field("app")==BuildConfig.APPLICATION_ID &&
        field("edition")==TERMS_EDITION && field("deviceId")==proof.device &&
        field("actor")==proof.actor && field("role")=="indicator-reader")
    val org = field("organization")
    val site = field("site")
    val access = body.get("access") as String
    val expires = body.get("expiresAt") as Long
    receipt.checkWindow(expires,86400000L)
    val accepted = java.time.Instant.parse(body.get("acceptedAt") as String).toEpochMilli()
    receipt.checkIssued(accepted)
    require(access != proof.bearer)
    currentCoroutineContext().ensureActive()
    val subject = field("subject")
    val asOf = body.get("asOf") as String
    receipt.checkIssued(java.time.Instant.parse(asOf).toEpochMilli())
    val list = body.getJSONArray("indicators")
    require(list.length() in 1..4)
    val scope = mapOf("unitId" to site)
    val requests = List(list.length()) {
        CockpitPreviewRead.Request(org,CockpitReadState.Type.valueOf(list.get(it) as String),subject,scope,asOf)
    }
    app.completeActivation(nonce) { app.connect(access, expires, org, requests, tls = proof.tls, time=receipt) }
}

@Composable
internal fun ActivationEntry(app:SessionApplication, issuer:DeviceIssuer) {
    val english = LocalConfiguration.current.locales[0].language == "en"
    val scope = rememberCoroutineScope()
    var pending by remember(issuer) { mutableStateOf(false) }
    var failed by remember(issuer) { mutableStateOf(false) }
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            NaxaWordmark()
            Text(if(english) "Use your organisation’s enrolled device and certificate."
                 else "Utilisez l’appareil et le certificat enregistrés par votre organisation.")
            if (failed) Text(if(english) "Check your connection and device enrolment." else "Vérifiez votre connexion et l’enregistrement de cet appareil.")
            TermsNotice()
            Button(enabled=!pending,modifier=Modifier.fillMaxWidth().testTag("activation-continue"),onClick={
                if (!pending) {
                    pending=true
                    failed=false
                    scope.launch {
                        try { activate(app,issuer) }
                        catch (cancelled:CancellationException) { throw cancelled }
                        catch (_:Exception) { failed=true }
                        finally { pending=false }
                    }
                }
            }) { Text(if(english) "Continue" else "Continuer") }
        }
    }
}
