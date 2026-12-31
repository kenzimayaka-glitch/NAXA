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
private object LocalIdentity {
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
private class Isolated(url:URL): HttpsURLConnection(url) {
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

@RunWith(AndroidJUnit4::class)
class NativeDepth {
    companion object {
        @BeforeClass @JvmStatic fun install() {
            NaxaServicesPreferences(ctx).apply {
                saveAccessLanguage(lang)
                saveTheme(testArgs.getString("theme")!!,1200,420,false)
            }
            val pref=LocalIdentity.prefs
            if(!pref.contains("member")){
                val editor=pref.edit()
                listOf("member","org","site","device").forEach { editor.putString(it,fresh()) }
                check(editor.commit())
            }
            URL.setURLStreamHandlerFactory { scheme ->
                if(scheme!="https") null else object:URLStreamHandler(){
                    override fun openConnection(u:URL):URLConnection=Isolated(u)
                }
            }
        }
    }
    @Test fun nativePeriod(){
        val inst=InstrumentationRegistry.getInstrumentation()
        check(BuildConfig.AUTH_FUNCTION_URL.startsWith("https://services.invalid/"))
        val session=kotlinx.coroutines.runBlocking { AuthApi(ctx).login("atelier",fresh(),true) }
        NaxaServicesPreferences(ctx).saveStaySignedIn(true)
        SessionVault(ctx).save(session)
        check(SessionVault(ctx).binding()!=null)
        val unprepared=java.util.concurrent.atomic.AtomicBoolean()
        Thread{
            check(android.os.Looper.myLooper()==null)
            unprepared.set(runCatching{android.view.Choreographer.getInstance()}.exceptionOrNull() is IllegalStateException)
        }.apply{start();join(3000)}
        check(unprepared.get())
        Log.i("NsDepth","PROOF off-main negative control missing looper")
        val activity=androidx.test.core.app.ActivityScenario.launch(MainActivity::class.java)
        fun root(v:android.view.View):SemanticsNode? {
            if(v is androidx.compose.ui.node.RootForTest)return v.semanticsOwner.unmergedRootSemanticsNode
            if(v is android.view.ViewGroup) for(i in 0 until v.childCount)root(v.getChildAt(i))?.let{return it}
            return null
        }
        fun find(n:SemanticsNode,k:String):SemanticsNode?{
            if(n.config.getOrNull(SemanticsProperties.TestTag)==k)return n
            for(c in n.children)find(c,k)?.let{return it}
            return null
        }
        fun observe(k:String,act:Boolean=false,selected:Boolean=false){
            val stop=android.os.SystemClock.elapsedRealtime()+24000L
            while(android.os.SystemClock.elapsedRealtime()<stop){
                var found=false
                activity.onActivity { host->
                    check(android.os.Looper.myLooper()===android.os.Looper.getMainLooper())
                    android.view.Choreographer.getInstance()
                    val r=root(host.window.decorView) ?: return@onActivity
                    if(find(r,"ns-checking-session")!=null)return@onActivity
                    val n=find(r,k) ?: return@onActivity
                    if(selected && n.config.getOrNull(SemanticsProperties.Selected)!=true)return@onActivity
                    if(act) {
                        val fn=n.config.getOrNull(SemanticsActions.OnClick)?.action ?: return@onActivity
                        check(fn())
                    }
                    found=true
                }
                if(found)return
                android.os.SystemClock.sleep(48)
            }
            Log.i("NsDepth","PROOF timeout "+k)
            error("expired")
        }
        try {
            observe("ns-nav-REPORTS",act=true)
            observe("report-month",act=true)
            observe("report-month",selected=true)
            observe("report-year",act=true)
            observe("report-year",selected=true)
            observe("ns-nav-DASHBOARD",act=true)
            observe("ns-home-content")
            observe("ns-nav-REPORTS",act=true)
            observe("report-year",selected=true)
            repeat(4) { i->
                if(i==1)inst.waitForIdleSync()
                if(i==2){
                    activity.moveToState(androidx.lifecycle.Lifecycle.State.CREATED)
                    activity.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
                    observe("report-year",selected=true)
                }
                if(i==3) {
                    observe("report-month",act=true)
                    observe("report-month",selected=true)
                    observe("report-year",act=true)
                    observe("report-year",selected=true)
                }
                val old=java.util.concurrent.atomic.AtomicReference<MainActivity>()
                activity.onActivity {old.set(it)}
                val calls=LocalIdentity.calls.get()
                activity.recreate()
                activity.onActivity {check(it!==old.get())}
                val deadline=android.os.SystemClock.elapsedRealtime()+10000L
                while(LocalIdentity.calls.get()==calls && android.os.SystemClock.elapsedRealtime()<deadline)android.os.SystemClock.sleep(30)
                check(LocalIdentity.calls.get()>calls)
                observe("report-year",selected=true)
                Log.i("NsDepth","PROOF index="+i+" new-activity main-looper verified-year refreshed")
            }
            observe("report-day",act=true)
            observe("report-day",selected=true)
            Log.i("NsDepth","PROOF native-year-day")
        }finally{activity.close()}
    }
}