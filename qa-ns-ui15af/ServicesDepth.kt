@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
package cm.naxa.naxaservices

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.util.Log
import android.util.Base64
import androidx.compose.ui.semantics.*
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import cm.naxa.naxaservices.auth.*
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import java.io.*
import java.net.*
import javax.net.ssl.HttpsURLConnection
import java.security.cert.Certificate
import org.json.*
import org.junit.*
import org.junit.runner.RunWith

private fun fresh() = UUID.randomUUID().toString()
private val ctx get()=InstrumentationRegistry.getInstrumentation().targetContext
private val testArgs get()=InstrumentationRegistry.getArguments()
private val role get()=testArgs.getString("role")!!
private val lang get()=testArgs.getString("lang")!!
private val scenario get()=testArgs.getString("pilot")!!
internal object LocalIdentity {
    val other=fresh()
    val station=fresh()
    val primary get()=prefs.getString("site",null)!!
    @Volatile var lastLocation=0
    @Volatile var writes=0
    val prefs get()=ctx.getSharedPreferences("test-resume",0)
    val who get()=prefs.getString("member",null)!!
    val calls=AtomicInteger()
    val logouts=AtomicInteger()
    val rotated=java.util.concurrent.CountDownLatch(1)
    @Volatile var dropSite=false
    @Volatile var delayRenew=false
    @Volatile var deny=false
    @Volatile var mismatch=false
    @Volatile var ttl=3600
    @Volatile var seenLogin=false
    fun issue(payload:JSONObject):Pair<Int,JSONObject>{
        val action=payload.optString("action")
        if(action=="change_password"){
            check(payload.getString("app_code")=="naxa-services")
            check(payload.getString("new_password")!=payload.getString("current_password"))
            writes++
            if(writes==1 && payload.getString("personal_login").equals("atelier.un",true))
                return 409 to JSONObject().put("error","LAB_REJECT")
            check(writes==2 && payload.getString("personal_login").equals("atelier.deux",true))
            return issue(JSONObject().put("action","login"))
        }
        if(action=="list_workstations"){
            val id=payload.getString("site_id")
            check(id==primary||id==other)
            lastLocation=if(id==primary)1 else 2
            val rows=JSONArray()
            if(id==other)rows.put(JSONObject().put("site_id",id).put("id",station).put("status","active").put("name","Station B"))
            return 200 to JSONObject().put("workstations",rows)
        }
        if(action=="logout"){ logouts.incrementAndGet();return 200 to JSONObject().put("ok",true) }
        if(action=="subscription_access")return 200 to JSONObject().put("subscription_access",JSONObject().put("state","not_started").put("paid_access",false))
        if(action!="login" && action!="refresh")return 200 to JSONObject().put("saved",true)
        Log.i("NsDepth","synthetic-session-request")
        if(action=="login")seenLogin=true else {
            calls.incrementAndGet()
            if(delayRenew)check(rotated.await(18,java.util.concurrent.TimeUnit.SECONDS))
            if(deny)return 401 to JSONObject()
        }
        val a=JSONObject().put("member_id",if(mismatch)fresh() else who).put("organization_id",prefs.getString("org",null))
            .put("role_code",role).put("business_mode","multi_site_network").put("display_name","Atelier")
            .put("default_locale",lang).put("activity_profile",InstrumentationRegistry.getArguments().getString("trade")?:"pressing")
            .put("active_site_ids",when(scenario) {
                "empty","station" -> JSONArray()
                "sites","network" -> JSONArray().put(primary).put(other)
                else -> JSONArray().put(primary)
            })
            .put("active_sites",JSONArray().put(JSONObject().put("id",primary).put("name","Atelier A")).put(JSONObject().put("id",other).put("name","Atelier B")))
            .put("discovery_completed",true).put("tour_completed",true)
            .put("accepted_legal_documents",JSONArray().put("terms:"+TERMS_VERSION).put("privacy:"+PRIVACY_VERSION))
        val claim=JSONObject().put("exp",System.currentTimeMillis()/1000+ttl).toString().toByteArray()
        val token="lab."+Base64.encodeToString(claim,11)+"."+fresh()
        return 200 to JSONObject().put("access_token",token).put("refresh_token",fresh()).put("expires_in",ttl)
            .put("account",a).put("device_id",prefs.getString("device",null))
    }
}
internal class Isolated(url:URL): HttpsURLConnection(url) {
    private val sink=ByteArrayOutputStream()
    private val reply by lazy { check(url.host=="services.invalid"); LocalIdentity.issue(JSONObject(sink.toString("UTF-8"))) }
    override fun getOutputStream():OutputStream=sink
    override fun getResponseCode()=reply.first
    override fun getInputStream():InputStream=reply.second.toString().byteInputStream()
    override fun getErrorStream()=inputStream
    override fun getHeaderFields():Map<String,List<String>> = mapOf("Date" to listOf(
        java.time.ZonedDateTime.now(java.time.ZoneOffset.UTC).format(java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME)))
    override fun getHeaderField(name:String?):String?=null
    override fun connect(){}
    override fun disconnect(){}
    override fun usingProxy()=false
    override fun getCipherSuite()="lab"
    override fun getLocalCertificates():Array<Certificate>?=null
    override fun getServerCertificates():Array<Certificate> = emptyArray()
}

