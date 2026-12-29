package cm.naxa.naxaservices

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.util.Log
import android.util.Base64
import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.SemanticsActions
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
private object LocalIdentity {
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
            .put("role_code","cashier").put("business_mode","multi_site_network").put("display_name","Atelier")
            .put("default_locale","fr").put("activity_profile","pressing")
            .put("active_site_ids",if(dropSite)JSONArray() else JSONArray().put(prefs.getString("site",null)))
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
class ServicesDepth {
    companion object {
        @BeforeClass @JvmStatic fun install() {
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
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    private val vault get()=SessionVault(ctx)
    private val account get()=LocalIdentity.who
    private fun mark(s:String){Log.i("NsDepth",s)}
    private fun present(tag:String)=ui.onAllNodesWithTag(tag,true).fetchSemanticsNodes(atLeastOneRootRequired=false).isNotEmpty()
    private fun waitFor(tag:String) {
        mark("waiting "+tag)
        try { ui.waitUntil(28000){
            try {
                ui.activityRule.scenario.state==androidx.lifecycle.Lifecycle.State.RESUMED &&
                    present(tag) && !present("ns-checking-session")
            } catch (e: IllegalStateException) {
                if (e.message?.contains("hierarch",ignoreCase=true)!=true && e.message?.contains("root",ignoreCase=true)!=true) throw e
                false
            }
        } }
        catch(t:Throwable){
            listOf("access-root","ns-checking-session","ns-route-DASHBOARD","ns-pin-gate","ns-route-ACTIVITY_SETUP","ns-route-LEGAL_ACCEPTANCE","ns-route-SETTINGS","ns-route-LOGIN","ns-header-actions").forEach{ if(present(it))mark("visible "+it) }
            if(present("access-root")) {
                mark("login-requested-"+LocalIdentity.seenLogin)
                val result=runCatching { kotlinx.coroutines.runBlocking { AuthApi(ctx).login("atelier",fresh(),false) } }
                mark("contract-"+(result.exceptionOrNull()?.javaClass?.simpleName?:"parsed"))
                result.exceptionOrNull()?.stackTrace?.filter{ it.fileName=="AuthApi.kt" }?.take(3)?.forEach { mark("contract-line-"+it.lineNumber) }
            }
            throw t
        }
    }
    private fun click(tag:String){waitFor(tag);ui.onNodeWithTag(tag,true).performClick()}
    private fun dashboard(){
        waitFor("ns-header-actions")
        check(present("ns-route-DASHBOARD")&&!present("access-root"))
        check(!present("ns-pin-gate"))
    }
    private fun login(stay:Boolean,pin:Boolean=false) {
        waitFor("access-stay")
        check(BuildConfig.AUTH_FUNCTION_URL.startsWith("https://services.invalid/"))
        val code=java.security.SecureRandom().nextInt(10000).toString().padStart(4,'0')
        if(pin)check(LocalAccessPinManager(ctx).enroll(account,code).code==LocalAccessPinCode.SUCCESS)
        if(NaxaServicesPreferences(ctx).staySignedIn()!=stay)click("access-stay")
        if(stay)ui.onNodeWithTag("access-stay",true).assertIsOn() else ui.onNodeWithTag("access-stay",true).assertIsOff()
        ui.onNodeWithTag("login-identifier",true).performTextInput("atelier")
        ui.onNodeWithTag("login-password",true).performTextInput(fresh())
        ui.onNodeWithTag("login-submit",true).assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
        if(pin){
            mark("checking explicit pin")
            waitFor("ns-pin-gate")
            ui.onNode(hasSetTextAction()).performTextInput(code)
            ui.onNodeWithTag("ns-pin-unlock",true).performSemanticsAction(SemanticsActions.OnClick)
        }
        dashboard()
        check(NaxaServicesPreferences(ctx).staySignedIn()==stay)
        check((vault.binding()!=null)==stay)
        if(stay){
            val encrypted=ctx.getSharedPreferences("naxa_services_secure_session",0).all.values
            check(vault.hasOnlineUnlock(vault.binding()!!))
            check(!encrypted.contains(vault.loadRefreshToken())&&!encrypted.contains(vault.loadAccessToken()))
        }
        mark("login-verified")
    }
    private fun switchTask(){
        val inst=InstrumentationRegistry.getInstrumentation()
        val top=ui.activity
        val initial=LocalIdentity.calls.get()
        val task=requireNotNull(ctx.getSystemService(ActivityManager::class.java)).appTasks.first()
        val proc=inst.uiAutomation.executeShellCommand("input keyevent 3")
        android.os.ParcelFileDescriptor.AutoCloseInputStream(proc).use { it.readBytes() }
        Thread.sleep(1600)
        inst.runOnMainSync {
            check(top.lifecycle.currentState==androidx.lifecycle.Lifecycle.State.CREATED)
            check(requireNotNull(top.findViewById<android.view.View>(android.R.id.content)).alpha==0f)
            check(top.window.attributes.flags and android.view.WindowManager.LayoutParams.FLAG_SECURE != 0)
        }
        mark("home-masked")
        val opened=inst.uiAutomation.executeShellCommand("am start -W -a android.settings.SETTINGS")
        val result=android.os.ParcelFileDescriptor.AutoCloseInputStream(opened).bufferedReader().use {it.readText()}
        check("Status: ok" in result && "settings" in result.lowercase())
        mark("other-app")
        task.moveToFront()
        ui.waitUntil(30000){LocalIdentity.calls.get()>initial}
        mark("return-refresh")
    }
    @Test fun remembered() {
        login(true,true)
        LocalIdentity.delayRenew=true
        switchTask()
        val old=LocalIdentity.calls.get()
        ui.activityRule.scenario.onActivity { it.requestedOrientation=android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
        ui.waitUntil(30000){ctx.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE}
        LocalIdentity.rotated.countDown()
        dashboard()
        check(LocalIdentity.calls.get()==old)
        mark("PASS rotation-during-renewal")
        check(vault.binding()?.memberId==account)
        mark("PASS retained-with-pin-home-other-return-recreate")
    }
    @Test fun restored() {
        dashboard()
        check(!LocalIdentity.seenLogin && LocalIdentity.calls.get()>0 && vault.binding()?.memberId==account)
        check(NaxaServicesPreferences(ctx).staySignedIn())
        click("ns-header-actions")
        click("ns-settings")
        waitFor("settings-appearance")
        click("settings-appearance")
        waitFor("ns-route-APPEARANCE")
        click("ns-header-actions")
        click("ns-sign-out")
        waitFor("access-stay")
        ui.onNodeWithTag("access-stay",true).assertIsOn()
        ui.waitUntil(8000){ LocalIdentity.logouts.get()==1 }
        check(vault.binding()==null && vault.loadAccessToken()==null && vault.loadRefreshToken()==null)
        check(LocalAccessPinManager(ctx).isConfigured(account))
        mark("PASS restored-preferences-appearance-server-logout")
    }
    @Test fun transientSession() {
        LocalIdentity.prefs.edit().putString("member",fresh()).commit()
        login(false)
        switchTask()
        dashboard()
        val count=LocalIdentity.calls.get()
        LocalIdentity.dropSite=true
        ui.activityRule.scenario.recreate()
        ui.waitUntil(30000){ LocalIdentity.calls.get()>count }
        ui.waitUntil(15000){ui.activityRule.scenario.state==androidx.lifecycle.Lifecycle.State.RESUMED}
        ui.activityRule.scenario.onActivity { activity ->
            check(activity.lifecycle.currentState==androidx.lifecycle.Lifecycle.State.RESUMED)
        }
        dashboard()
        ui.activityRule.scenario.onActivity { activity ->
            val memory=androidx.lifecycle.ViewModelProvider(activity)[SessionMemory::class.java]
            check(memory.current.value?.account?.memberId==account)
            check(requireNotNull(memory.current.value).account.activeSiteIds.isEmpty())
            check(memory.foreground.intValue==memory.verified.intValue)
        }
        mark("PASS scope-withdrawn-on-recreate")
        check(vault.loadRefreshToken()==null && vault.loadAccessToken()==null)
        mark("PASS transient-rotation-return")
    }
    @Test fun transientRestart(){
        waitFor("access-stay")
        ui.onNodeWithTag("access-stay",true).assertIsOff()
        check(LocalIdentity.calls.get()==0 && vault.binding()==null)
        login(false)
        LocalIdentity.deny=true
        switchTask()
        ui.waitUntil(15000){ui.activityRule.scenario.state==androidx.lifecycle.Lifecycle.State.RESUMED}
        ui.activityRule.scenario.onActivity { activity ->
            check(activity.lifecycle.currentState==androidx.lifecycle.Lifecycle.State.RESUMED)
        }
        waitFor("access-root")
        ui.activityRule.scenario.onActivity { activity ->
            check(androidx.lifecycle.ViewModelProvider(activity)[SessionMemory::class.java].current.value==null)
        }
        check(!present("ns-header-actions"))
        mark("PASS transient-restart-revoked")
    }
    @Test fun expired(){
        LocalIdentity.ttl=12
        login(true,true)
        LocalIdentity.deny=true
        waitFor("access-root")
        check(LocalIdentity.calls.get()>0 && vault.binding()==null)
        mark("PASS expired-renewal-denied")
    }
    @Test fun switched(){
        LocalIdentity.prefs.edit().putString("member",fresh()).commit()
        login(false)
        LocalIdentity.mismatch=true
        switchTask()
        waitFor("access-root")
        check(!present("ns-header-actions"))
        mark("PASS switched-member-denied")
    }
}
