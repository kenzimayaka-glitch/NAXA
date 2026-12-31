package cm.naxa.naxaservices

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.util.Log
import android.util.Base64
import androidx.compose.ui.test.*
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
class ServicesDepth {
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
        if(pin)check(LocalAccessPinManager(ctx).enroll(account,code).code==LocalAccessPinCode.SUCCESS)
        if(NaxaServicesPreferences(ctx).staySignedIn()!=stay)click("access-stay")
        if(stay)ui.onNodeWithTag("access-stay",true).assertIsOn() else ui.onNodeWithTag("access-stay",true).assertIsOff()
        edit("login-identifier","ATELIER")
        node("login-password").performSemanticsAction(SemanticsActions.SetText){ it(androidx.compose.ui.text.AnnotatedString(fresh())) }
        ui.onNodeWithTag("login-submit",true).assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
        if(pin){
            mark("checking explicit pin")
            waitFor("ns-pin-gate")
            ui.onNode(hasSetTextAction()).performTextInput(code)
            ui.onNodeWithTag("ns-pin-unlock",true).performSemanticsAction(SemanticsActions.OnClick)
        }
        if(scenario=="station"){ waitFor("station-error"); return }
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
    private fun checkBar() {
        val expected=testArgs.getString("tabs")!!.split(",").map { if(it=="MENU")"ns-nav-menu" else "ns-nav-"+it }
        val tags=ui.onAllNodes(SemanticsMatcher("tab"){ it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.TestTag)?.startsWith("ns-nav-")==true },true).fetchSemanticsNodes()
        val actual=tags.map { it.config[androidx.compose.ui.semantics.SemanticsProperties.TestTag] }
        check(actual.size==5 && actual.toSet()==expected.toSet())
        val xs=expected.map { node(it).assertIsDisplayed().fetchSemanticsNode().positionInRoot.x }
        check(xs.zipWithNext().all { (a,b)->if(lang=="ar")a>b else a<b })
        if(lang=="ff-CM")ui.onAllNodesWithText("Jaɓɓorgo",true,true,true).onFirst().assertExists()
        mark("PASS bar-"+scenario)
    }
    private fun site(second:Boolean,button:String){
        ui.onNodeWithText(button).performScrollTo().performClick()
        val choice=if(second)"Atelier B" else "Atelier A"
        ui.onNodeWithText(choice).performClick()
        ui.waitForIdle()
    }
    private fun catalogue(){
        if(role=="hair_stylist") click("ns-nav-SERVICES") else open("SERVICES")
        if(scenario=="empty"){
            waitFor("catalogue-no-site")
            check(!present("catalogue-name")&&!present("catalogue-submit"))
            mark("PASS blocked-form")
            return
        }
        onPage("catalogue-list","catalogue-name")
        val label=when(lang){"ar"->"تصفيف الشعر";"ff-CM"->"Lootugol";else->"Laundry"}
        ui.onAllNodesWithText(label,true,false,true).onFirst().assertExists()
        ui.onAllNodesWithText(if(lang=="ar")"Coiffure" else "Pressing",false,false,true).assertCountEquals(0)
        edit("catalogue-name","A17")
        edit("catalogue-price","500")
        edit("catalogue-duration","1441")
        node("catalogue-submit").performScrollTo()
        click("catalogue-submit")
        waitFor("catalogue-error")
        node("catalogue-error").performScrollTo().assertIsDisplayed()
        val number=when(lang){"ar"->"١٤٤٠";"en"->"1,440";else->"1 440"}
        node("catalogue-error").assertTextContains(number,substring=true)
        check(node("catalogue-error").fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.LiveRegion]==androidx.compose.ui.semantics.LiveRegionMode.Assertive)
        node("catalogue-duration").assertTextContains("1441")
        edit("catalogue-duration","45")
        node("catalogue-error").assertDoesNotExist()
        node("catalogue-submit").assertIsEnabled()
        if(scenario=="network"){
            onPage("catalogue-list","catalogue-name")
            node("catalogue-list").performScrollToIndex(0)
            site(true,"Change location")
            onPage("catalogue-list","catalogue-name")
            check(node("catalogue-name").fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.EditableText].text.isEmpty())
            node("catalogue-duration").assertTextContains("30")
            edit("catalogue-name","B28")
            node("catalogue-list").performScrollToIndex(0)
            site(false,"Change location")
            onPage("catalogue-list","catalogue-name")
            node("catalogue-name").assertTextContains("A17")
            node("catalogue-duration").assertTextContains("45")
            mark("PASS drafts-by-site")
        }
        click("ns-nav-DASHBOARD")
        waitFor("ns-home-content")
        click(if(role=="hair_stylist")"ns-nav-SERVICES" else "ns-nav-menu")
        waitFor("catalogue-name")
        node("catalogue-name").assertTextContains("A17")
        node("catalogue-duration").assertTextContains("45")
        node("catalogue-drop").performScrollTo()
        click("catalogue-drop")
        node("catalogue-submit").assertIsNotEnabled()
        node("catalogue-duration").assertTextContains("30")
        ui.onNodeWithText("A17").assertDoesNotExist()
        mark("PASS draft-reject-correct-discard")
    }
    private fun motion(){
        val list=node("home-flow")
        list.performScrollToIndex(1)
        waitFor("home-task")
        val hero=node("home-task")
        val photo=node("business-photo-backdrop")
        fun top()=photo.fetchSemanticsNode().positionInRoot.y-hero.fetchSemanticsNode().positionInRoot.y
        val before=top()
        val y=hero.fetchSemanticsNode().positionInRoot.y
        list.performSemanticsAction(SemanticsActions.ScrollBy){it(0f,65f)}
        ui.waitForIdle()
        val dy=y-hero.fetchSemanticsNode().positionInRoot.y
        val diff=top()-before
        mark("MEASURE "+scenario+" dy="+dy+" delta="+diff)
        check(dy>8f)
        if(scenario=="motion"||scenario=="laundry")check(diff>0.5f && diff<=hero.fetchSemanticsNode().size.height*.036f+1f)
        else check(kotlin.math.abs(diff)<.5f)
        click("home-task")
        val expected=testArgs.getString("tabs")!!.split(",")[1]
        waitFor("ns-route-"+expected)
        click("ns-nav-DASHBOARD")
        waitFor("home-task")
        ui.waitForIdle()
        mark("MEASURE return "+scenario+" offset="+(y-hero.fetchSemanticsNode().positionInRoot.y-dy))
        check(kotlin.math.abs(y-hero.fetchSemanticsNode().positionInRoot.y-dy)<2f)
        check(kotlin.math.abs(top()-before-diff)<1f)
        list.performSemanticsAction(SemanticsActions.ScrollBy){it(0f,-65f)}
        ui.waitForIdle()
        val reverse=hero.fetchSemanticsNode().positionInRoot.y-(y-dy)
        mark("MEASURE reverse "+scenario+" dy="+reverse+" delta="+(top()-before))
        check(reverse>8f)
        if(scenario=="zoom"||scenario=="reduced") check(kotlin.math.abs(top()-before)<.5f)
        mark("PASS photo-navigation")
    }
    @Test fun journey(){
        login(false)
        if(scenario=="station"){
            check(!present("ns-nav-menu")&&!present("ns-home-content"))
            node("station-refresh").assertIsEnabled()
            mark("PASS station-only")
            return
        }
        checkBar()
        when(scenario){
            "sites" -> {
                waitFor("home-site-notice")
                check(LocalIdentity.lastLocation==1)
                site(true,"Changer de site")
                ui.waitUntil(9000) { LocalIdentity.lastLocation==2&&!present("home-site-notice") }
                site(false,"Changer de site")
                waitFor("home-site-notice")
                check(LocalIdentity.lastLocation==1)
                mark("PASS notice-follows-site")
            }
            "ar","ff","network","empty" -> catalogue()
            "motion","reduced","zoom","laundry" -> motion()
            "tax" -> {
                open("TAXES")
                onPage("tax-list","tax-base")
                edit("tax-base","200")
                edit("tax-rate","-1")
                click("tax-save")
                waitFor("tax-status")
                edit("tax-rate","5")
                node("tax-status").assertDoesNotExist()
                node("tax-estimate").assertTextContains("10",substring=true)
                click("ns-nav-REPORTS")
                waitFor("report-list")
                click("ns-nav-menu")
                onPage("tax-list","tax-base")
                node("tax-base").assertTextContains("200")
                mark("PASS tax-refusal-resume")
            }
        }
    }
}