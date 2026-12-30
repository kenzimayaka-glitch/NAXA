package cm.naxa.naxaservices

import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityManager
import android.os.SystemClock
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

private fun invoiceNonce() = UUID.randomUUID().toString()
private val billCtx get()=InstrumentationRegistry.getInstrumentation().targetContext
private object InvoiceIdentity {
    val prefs get()=billCtx.getSharedPreferences("test-resume",0)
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
        val a=JSONObject().put("member_id",if(mismatch)invoiceNonce() else who).put("organization_id",prefs.getString("org",null))
            .put("role_code","site_manager").put("business_mode","multi_site_network").put("display_name","Atelier")
            .put("default_locale",InstrumentationRegistry.getArguments().getString("lang")).put("activity_profile",InstrumentationRegistry.getArguments().getString("trade")?:"pressing")
            .put("active_site_ids",if(dropSite)JSONArray() else JSONArray().put(prefs.getString("site",null)))
            .put("discovery_completed",true).put("tour_completed",true)
            .put("accepted_legal_documents",JSONArray().put("terms:"+TERMS_VERSION).put("privacy:"+PRIVACY_VERSION))
        val claim=JSONObject().put("exp",System.currentTimeMillis()/1000+ttl).toString().toByteArray()
        val token="lab."+Base64.encodeToString(claim,11)+"."+invoiceNonce()
        return 200 to JSONObject().put("access_token",token).put("refresh_token",invoiceNonce()).put("expires_in",ttl)
            .put("account",a).put("device_id",prefs.getString("device",null))
    }
}
private class InvoiceLab(url:URL): HttpsURLConnection(url) {
    private val sink=ByteArrayOutputStream()
    private val reply by lazy { check(url.host=="services.invalid"); InvoiceIdentity.issue(JSONObject(sink.toString("UTF-8"))) }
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
class ServicesReaderTest {
    companion object {
        @BeforeClass @JvmStatic fun install() {
            val inst=InstrumentationRegistry.getInstrumentation()
            inst.getUiAutomation(android.app.UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
            val pref=InvoiceIdentity.prefs
            NaxaServicesPreferences(billCtx).saveAccessLanguage(InstrumentationRegistry.getArguments().getString("lang")!!)
            if(!pref.contains("member")){
                val editor=pref.edit()
                listOf("member","org","site","device").forEach { editor.putString(it,invoiceNonce()) }
                check(editor.commit())
            }
            URL.setURLStreamHandlerFactory { scheme ->
                if(scheme!="https") null else object:URLStreamHandler(){
                    override fun openConnection(u:URL):URLConnection=InvoiceLab(u)
                }
            }
        }
    }
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    private val vault get()=SessionVault(billCtx)
    private val account get()=InvoiceIdentity.who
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
                mark("login-requested-"+InvoiceIdentity.seenLogin)
                val result=runCatching { kotlinx.coroutines.runBlocking { AuthApi(billCtx).login("atelier",invoiceNonce(),false) } }
                mark("contract-"+(result.exceptionOrNull()?.javaClass?.simpleName?:"parsed"))
                result.exceptionOrNull()?.stackTrace?.filter{ it.fileName=="AuthApi.kt" }?.take(3)?.forEach { mark("contract-line-"+it.lineNumber) }
            }
            throw t
        }
    }
    private fun click(tag:String){waitFor(tag);ui.onNodeWithTag(tag,true).performSemanticsAction(SemanticsActions.OnClick)}
    private fun dashboard(){
        waitFor("ns-header-actions")
        check(present("ns-route-DASHBOARD")&&!present("access-root"))
        check(!present("ns-pin-gate"))
    }
    private fun login(stay:Boolean,pin:Boolean=false) {
        waitFor("access-stay")
        check(BuildConfig.AUTH_FUNCTION_URL.startsWith("https://services.invalid/"))
        val code=java.security.SecureRandom().nextInt(10000).toString().padStart(4,'0')
        if(pin)check(LocalAccessPinManager(billCtx).enroll(account,code).code==LocalAccessPinCode.SUCCESS)
        if(NaxaServicesPreferences(billCtx).staySignedIn()!=stay)click("access-stay")
        if(stay)ui.onNodeWithTag("access-stay",true).assertIsOn() else ui.onNodeWithTag("access-stay",true).assertIsOff()
        edit("login-identifier","ATELIER")
        node("login-password").performSemanticsAction(SemanticsActions.SetText){ it(androidx.compose.ui.text.AnnotatedString(invoiceNonce())) }
        ui.onNodeWithTag("login-submit",true).assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
        if(pin){
            mark("checking explicit pin")
            waitFor("ns-pin-gate")
            ui.onNode(hasSetTextAction()).performTextInput(code)
            ui.onNodeWithTag("ns-pin-unlock",true).performSemanticsAction(SemanticsActions.OnClick)
        }
        dashboard()
        check(NaxaServicesPreferences(billCtx).staySignedIn()==stay)
        check((vault.binding()!=null)==stay)
        if(stay){
            val encrypted=billCtx.getSharedPreferences("naxa_services_secure_session",0).all.values
            check(vault.hasOnlineUnlock(vault.binding()!!)==pin)
            check(!encrypted.contains(vault.loadRefreshToken())&&!encrypted.contains(vault.loadAccessToken()))
        }
        mark("login-verified")
    }
    private fun switchTask(){
        val inst=InstrumentationRegistry.getInstrumentation()
        val top=ui.activity
        val initial=InvoiceIdentity.calls.get()
        val task=requireNotNull(billCtx.getSystemService(ActivityManager::class.java)).appTasks.first()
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
        ui.waitUntil(30000){InvoiceIdentity.calls.get()>initial}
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
    private val context get()=billCtx
    private val automation get()=InstrumentationRegistry.getInstrumentation().getUiAutomation(android.app.UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
    private fun note(code:String){android.util.Log.i("NsSpeech",code)}
    private fun lookup(node:AccessibilityNodeInfo?,label:String):AccessibilityNodeInfo?{
        if(node==null || node.packageName?.toString()!=context.packageName)return null
        if(node.isVisibleToUser && (node.contentDescription?.toString()?.contains(label)==true || node.text?.toString()?.contains(label)==true))return node
        for(i in 0 until node.childCount) lookup(node.getChild(i),label)?.let{return it}
        return null
    }
    private fun find(label:String,stage:String,focused:Boolean=false):AccessibilityNodeInfo{
        val until=SystemClock.elapsedRealtime()+10000
        while(SystemClock.elapsedRealtime()<until){
            val n=lookup(automation.rootInActiveWindow,label)
            if(n!=null && (!focused||n.isAccessibilityFocused))return n
            SystemClock.sleep(160)
        }
        error("node unavailable "+stage)
    }
    private fun focus(label:String,id:String) {
        val n=find(label,id)
        if(n.isAccessibilityFocused){n.performAction(AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS);SystemClock.sleep(350)}
        note("focus "+id)
        check(find(label,id).performAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS)){"focus refused "+id}
        find(label,id,true)
        SystemClock.sleep(1900)
        note("held "+id)
    }
    private fun click(label:String,id:String) {
        var n=find(label,id)
        while(!n.isClickable || n.actionList.none { it.id==AccessibilityNodeInfo.ACTION_CLICK }){
            n=n.parent?:error("no actionable parent "+id)
            check(n.packageName.toString()==context.packageName)
        }
        check(n.isEnabled && n.performAction(AccessibilityNodeInfo.ACTION_CLICK)){"action refused "+id}
        note("click "+id)
        SystemClock.sleep(950)
    }


    @Test fun invoice(){
        val lang=InstrumentationRegistry.getArguments().getString("lang")!!
        val terms=when(lang){
            "fr" -> listOf("Enregistrer la pièce","Vérifie le client, le libellé et les montants.")
            "en" -> listOf("Save document","Check the customer, description and amounts.")
            "ar" -> listOf("حفظ المستند","تحقّق من العميل والتسمية والمبالغ.")
            "ff" -> listOf("Danndu kayit","Ƴeewto soottotooɗo, innde e ceede.")
            else->error("lang")
        }
        login(false)
        open("BILLING")
        onPage("bill-list","bill-save")
        node("bill-save").performScrollTo()
        check(ui.activity.resources.configuration.fontScale>=1.99f)
        val manager=billCtx.getSystemService(AccessibilityManager::class.java)
        check(automation.rootInActiveWindow!=null)
        SystemClock.sleep(1100)
        check(manager.isEnabled && manager.isTouchExplorationEnabled){"reader not active"}
        check(manager.getEnabledAccessibilityServiceList(android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
             .any{it.resolveInfo.serviceInfo.packageName=="com.android.talkback"})
        SystemClock.sleep(1000)
        focus(terms[0],lang+"_0")
        note("before-refusal "+lang)
        click(terms[0],lang+"_0")
        waitFor("bill-error")
        node("bill-error").performScrollTo()
        node("bill-error").assertTextEquals(terms[1]).assertIsDisplayed()
        check(node("bill-error").fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.LiveRegion]==androidx.compose.ui.semantics.LiveRegionMode.Assertive)
        SystemClock.sleep(2400)
        note("after-refusal "+lang)
        focus(terms[1],lang+"_1")
        node("bill-total").performScrollTo()
        edit("bill-total","12")
        node("bill-error").assertDoesNotExist()
        onPage("bill-list","bill-person")
        node("bill-person").assertIsEnabled()
        note("correction "+lang)
    }
}