package cm.naxa.naxa360

import android.content.Context
import android.content.RestrictionsManager
import android.security.KeyChain
import java.io.ByteArrayOutputStream
import java.net.URI
import java.net.Socket
import java.security.Principal
import java.security.PrivateKey
import java.security.cert.X509Certificate
import javax.net.ssl.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

// The administrator installs the user certificate and grants access using the
// Android device policy controller. The app never reads a key file or a password.
internal class ManagedDeviceIssuer(private val context: Context) : DeviceIssuer {
    override suspend fun issue(origin: String, application: String, nonce: String, edition: String): DeviceProof =
        withContext(Dispatchers.IO) {
            require(origin == BuildConfig.API_ORIGIN && application == BuildConfig.APPLICATION_ID)
            val uri = URI(origin)
            require(uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.rawPath.isNullOrEmpty() &&
                uri.userInfo == null && uri.fragment == null && uri.query == null && uri.port in -1..65535)
            val policy = context.getSystemService(RestrictionsManager::class.java)
            val alias = requireNotNull(policy?.applicationRestrictions?.getString("naxa_client_certificate_alias"))
            require(alias.isNotBlank() && alias.length <= 256)
            val key = requireNotNull(KeyChain.getPrivateKey(context, alias))
            val chain = requireNotNull(KeyChain.getCertificateChain(context, alias))
            require(chain.isNotEmpty())
            chain.forEach { it.checkValidity() }
            val manager = ManagedKey(alias,key,chain)
            val factory = SSLContext.getInstance("TLS").apply {
                init(arrayOf<KeyManager>(manager), null, null)
            }.socketFactory
            val connection = uri.resolve("/v1/activation/device").toURL().openConnection() as HttpsURLConnection
            try {
                connection.sslSocketFactory = factory
                connection.instanceFollowRedirects = false
                connection.useCaches = false
                connection.connectTimeout = 6000
                connection.readTimeout = 8000
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.setRequestProperty("Cache-Control", "no-store")
                val input = JSONObject().put("app",application).put("requestId",nonce).put("edition",edition)
                    .toString().toByteArray(Charsets.UTF_8)
                connection.setFixedLengthStreamingMode(input.size)
                val started=android.os.SystemClock.elapsedRealtime()
                connection.outputStream.use { it.write(input) }
                require(connection.responseCode == 200 &&
                    connection.contentType?.substringBefore(';')?.trim().equals("application/json", true))
                val output=ByteArrayOutputStream()
                connection.inputStream.use { stream ->
                    val buffer=ByteArray(1024)
                    while (true) {
                        val n=stream.read(buffer)
                        if(n<0) break
                        require(n+output.size()<=4096)
                        output.write(buffer,0,n)
                    }
                }
                parseIssuedProof(JSONObject(output.toString("UTF-8")),application,nonce,edition,factory,
                    ServerTime.read(connection,origin+"/v1/activation/device",started))
            } finally { connection.disconnect() }
        }
}

internal fun parseIssuedProof(body:JSONObject, app:String, nonce:String, edition:String, tls:SSLSocketFactory,time:ServerTime?=null):DeviceProof {
    require(body.length()==7 && body.get("app")==app && body.get("requestId")==nonce && body.get("edition")==edition)
    val bearer=body.get("bearer") as String
    require(bearer.matches(Regex("[A-Za-z0-9_-]{43}")))
    val id=Regex("[A-Za-z0-9][A-Za-z0-9_.:-]{0,127}")
    val actor=body.get("actor") as String
    val device=body.get("device") as String
    require(actor.matches(id) && device.matches(id))
    return DeviceProof(bearer,actor,device,body.get("expires") as Long,tls,time)
}

private class ManagedKey(
    private val handle:String, private val key:PrivateKey, private val chain:Array<X509Certificate>
) : X509ExtendedKeyManager() {
    override fun getClientAliases(type:String?, issuers:Array<out Principal>?): Array<String>? =
        if(key.algorithm.equals(type,true)) arrayOf(handle) else null
    override fun chooseClientAlias(types:Array<out String>?, issuers:Array<out Principal>?, socket:Socket?):String? =
        handle.takeIf { types?.any { key.algorithm.equals(it,true) } == true }
    override fun chooseEngineClientAlias(types:Array<out String>?, issuers:Array<out Principal>?, engine:SSLEngine?) =
        chooseClientAlias(types,issuers,null)
    override fun getCertificateChain(alias:String?)=chain.copyOf().takeIf { alias==handle }
    override fun getPrivateKey(alias:String?)=key.takeIf { alias==handle }
    override fun getServerAliases(type:String?, issuers:Array<out Principal>?):Array<String>?=null
    override fun chooseServerAlias(type:String?, issuers:Array<out Principal>?, socket:Socket?):String?=null
}
