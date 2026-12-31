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
            .put("role_code","site_manager").put("business_mode","multi_site_network").put("display_name","Atelier")
            .put("default_locale","fr").put("activity_profile",InstrumentationRegistry.getArguments().getString("trade")?:"pressing")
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
            check(vault.hasOnlineUnlock(vault.binding()!!)==pin)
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

    private fun node(tag:String)=ui.onNodeWithTag(tag,true)
    private fun onPage(list:String,child:String){
        waitFor(list)
        node(list).performScrollToNode(hasTestTag(child))
        waitFor(child)
    }
    private fun open(target:String) {
        click("ns-nav-menu")
        waitFor("ns-route-MENU")
        onPage("ns-module-menu","ns-module-"+target)
        click("ns-module-"+target)
        waitFor("ns-route-"+target)
    }
    private fun edit(tag:String,txt:String){
        node(tag).performSemanticsAction(SemanticsActions.SetText){it(androidx.compose.ui.text.AnnotatedString(txt))}
        node(tag).assertTextContains(txt)
    }
    private fun pulse(cancel:Boolean,preview:String?=null){
        val back=ui.activity.onBackPressedDispatcher
        fun evt(p:Float)=androidx.activity.BackEventCompat(400f*p,480f,p,androidx.activity.BackEventCompat.EDGE_LEFT)
        val inst=InstrumentationRegistry.getInstrumentation()
        inst.runOnMainSync {back.dispatchOnBackStarted(evt(0f))}
        Thread.sleep(200)
        for(i in 1..6){
            inst.runOnMainSync {back.dispatchOnBackProgressed(evt(i/10f))}
            Thread.sleep(65)
        }
        Thread.sleep(350)
        if(preview!=null){
            check(present(preview))
            mark("PASS preview-"+preview+"-during")
        }
        inst.runOnMainSync {if(cancel)back.dispatchOnBackCancelled() else back.onBackPressed()}
        Thread.sleep(650)
        ui.waitForIdle()
    }
    @Test fun quote(){
        login(true,true)
        open("BILLING")
        onPage("bill-list","bill-label")
        edit("bill-label","Atelier A")
        pulse(true,"ns-module-menu")
        waitFor("ns-route-BILLING")
        node("bill-label").assertTextContains("Atelier A")
        mark("PASS cancelled-bill")
        click("ns-nav-DASHBOARD")
        waitFor("ns-route-DASHBOARD")
        click("ns-nav-menu")
        waitFor("ns-route-BILLING")
        onPage("bill-list","bill-label")
        node("bill-label").assertTextContains("Atelier A")
        mark("PASS restored-bill-tab")
        switchTask()
        waitFor("ns-route-BILLING")
        onPage("bill-list","bill-label")
        node("bill-label").assertTextContains("Atelier A")
        check(!present("ns-pin-gate")&&!present("access-root"))
        mark("PASS bill-session")
        pulse(false)
        waitFor("ns-route-MENU")
        node("ns-module-BILLING").assertIsDisplayed()
        mark("PASS pop-to-scroll")
    }
    @Test fun booking(){
        login(true)
        click("ns-nav-AGENDA")
        onPage("ns-agenda","ns-new-booking")
        click("ns-new-booking")
        waitFor("booking-customer")
        edit("booking-customer","A12")
        ui.onNodeWithText("Fermer").performClick()
        waitFor("ns-nav-PRESSING")
        click("ns-nav-PRESSING")
        waitFor("ns-route-PRESSING")
        onPage("ns-ticket-list","ns-new-ticket")
        click("ns-new-ticket")
        waitFor("ticket-customer")
        edit("ticket-customer","B48")
        ui.onNodeWithText("Fermer").performClick()
        switchTask()
        waitFor("ns-route-PRESSING")
        click("ns-new-ticket")
        waitFor("ticket-customer")
        node("ticket-customer").assertTextContains("B48")
        ui.onNodeWithText("Fermer").performClick()
        click("ns-nav-AGENDA")
        onPage("ns-agenda","ns-new-booking")
        click("ns-new-booking")
        waitFor("booking-customer")
        node("booking-customer").assertTextContains("A12")
        mark("PASS distinct-drafts-return")
    }
    @Test fun interrupt(){
        login(false)
        click("ns-nav-menu")
        waitFor("ns-module-menu")
        check(!present("ns-home-content"))
        val list=node("ns-module-menu")
        list.performTouchInput {
            down(androidx.compose.ui.geometry.Offset(width*.5f,height*.84f))
            repeat(7){ moveBy(androidx.compose.ui.geometry.Offset(0f,-height*.08f),48L) }
            cancel()
        }
        ui.waitForIdle()
        waitFor("ns-route-MENU")
        val key=androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange
        val y=list.fetchSemanticsNode().config[key].value()
        check(y>0f)
        pulse(true,"ns-home-content")
        waitFor("ns-route-MENU")
        check(!present("ns-home-content"))
        check(list.fetchSemanticsNode().config[key].value()==y)
        mark("PASS scroll-cancel-tab")
        pulse(false,"ns-home-content")
        dashboard()
        waitFor("ns-home-content")
        click("ns-nav-menu")
        waitFor("ns-module-menu")
        check(list.fetchSemanticsNode().config[key].value()==y)
        mark("PASS scroll-reentry")
    }
    @Test fun withdrawal(){
        login(false)
        open("BILLING")
        onPage("bill-list","bill-person")
        edit("bill-person","A63")
        LocalIdentity.dropSite=true
        switchTask()
        waitFor("ns-route-BILLING")
        ui.onNodeWithText("Aucun site autorisé",substring=true).assertExists()
        check(!present("bill-person")&&!present("bill-save"))
        ui.onNodeWithText("A63").assertDoesNotExist()
        mark("PASS closed-bill-scope")
    }
    @Test fun drawer(){
        login(false)
        click("ns-nav-menu")
        waitFor("ns-module-menu")
        click("ns-header-drawer")
        val sheet=node("ns-drawer-content")
        sheet.assertIsDisplayed()
        val x=sheet.fetchSemanticsNode().positionInRoot.x
        sheet.performTouchInput {
            down(androidx.compose.ui.geometry.Offset(width*.8f,height*.5f))
            repeat(4){moveBy(androidx.compose.ui.geometry.Offset(-width*.045f,0f),85L)}
            advanceEventTime(240)
            cancel()
        }
        ui.waitForIdle()
        sheet.assertIsDisplayed()
        check(kotlin.math.abs(sheet.fetchSemanticsNode().positionInRoot.x-x)<1f)
        mark("PASS drawer-drag-cancel")
        pulse(true)
        sheet.assertIsDisplayed()
        waitFor("ns-route-MENU")
        pulse(false)
        sheet.assertIsNotDisplayed()
        waitFor("ns-route-MENU")
        ui.waitUntil(3000) { ui.onAllNodes(hasTestTag("ns-header-drawer") and isFocused(), true).fetchSemanticsNodes().size==1 }
        node("ns-header-drawer").assertIsFocused()
        mark("PASS drawer-back-focus")
        pulse(false,"ns-home-content")
        waitFor("ns-route-DASHBOARD")
        node("ns-home-content").assertIsDisplayed()
        mark("PASS drawer-then-home")
    }
    @Test fun salon(){
        login(true)
        click("ns-nav-WORK_ORDERS")
        waitFor("ns-records")
        check(!present("ns-nav-PRESSING"))
        open("STOCK")
        waitFor("stock-heading")
        pulse(true,"ns-module-menu")
        waitFor("stock-heading")
        pulse(false)
        waitFor("ns-module-menu")
        click("ns-nav-WORK_ORDERS")
        waitFor("ns-records")
        mark("PASS salon-inventory-cancel")
    }
}
