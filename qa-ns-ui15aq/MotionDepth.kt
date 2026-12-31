package cm.naxa.naxaservices

import org.json.JSONObject
import org.json.JSONArray
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.AnnotatedString
import com.google.firebase.messaging.RemoteMessage
import cm.naxa.core.notifications.NotificationChannels
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.asAndroidBitmap
import kotlinx.coroutines.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.platform.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import cm.naxa.naxaservices.auth.*
import cm.naxa.naxaservices.data.*
import java.util.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.runner.RunWith

import java.net.*
import java.io.*
import javax.net.ssl.HttpsURLConnection
import java.security.cert.Certificate

@RunWith(AndroidJUnit4::class)
class MotionDepth {
    @get:Rule val ui=createAndroidComposeRule<ComponentActivity>()
    private val args get()=androidx.test.platform.app.InstrumentationRegistry.getArguments()
    private val lang get()=args.getString("lang")!!
    private val site=UUID.randomUUID().toString()
    private val who=UUID.randomUUID().toString()
    private val org=UUID.randomUUID().toString()
    private val dev=UUID.randomUUID().toString()
    private var db:NsServicesDatabase?=null
    @After fun clean(){db?.close()}
    private val night get()=args.getString("theme")=="dark"
    private val large get()=args.getString("scale")=="2"
    private fun node(k:String)=ui.onNodeWithTag(k,true)
    private fun show(body:@Composable ()->Unit){
        val config=android.content.res.Configuration(ui.activity.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(lang))
            screenWidthDp=320
            fontScale=if(large)2f else 1f
        }
        val local=workspaceContext(ui.activity,config)
        ui.setContent {
            CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides local,
                LocalDensity provides androidx.compose.ui.unit.Density(LocalDensity.current.density,config.fontScale),
                LocalLayoutDirection provides if(lang=="ar")LayoutDirection.Rtl else LayoutDirection.Ltr){
                input=LocalInputModeManager.current
                NaxaServicesTheme(light=!night){Surface(Modifier.fillMaxSize()){body()}}
            }
        }
    }
    private fun snap(stage:String,bar:Boolean=false):android.graphics.Bitmap {
        val image=(if(bar)node("pilot-bar") else ui.onRoot()).captureToImage().asAndroidBitmap()
        File(ui.activity.filesDir,stage+".png").outputStream().use { check(image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)) }
        return image
    }
    private val bSite=UUID.randomUUID().toString()
    private fun actor(role:String,sites:List<String> = listOf(site))=AuthSession("","",3600,false,
        AuthAccount(who,"Atelier",role,org,"Salon","multi_site_network",lang,sites,
        sites.map{AuthSite(it,"A",if(it==site)"Salon A" else "Salon B","","")},"coiffure"),dev)
    private fun lab():NaxaServicesLocalRepository {
        val d=Room.inMemoryDatabaseBuilder(ui.activity,NsServicesDatabase::class.java).build()
        db=d
        return NaxaServicesLocalRepository(d,LocalQueueOwner(org,who,dev))
    }
    private fun note(s:String){android.util.Log.i("NsDepth","PROOF "+s)}
    private fun waitTag(k:String){ui.waitUntil(14000){ui.onAllNodesWithTag(k,true).fetchSemanticsNodes().isNotEmpty()}}
    private fun firstNode(k:String)=ui.onAllNodesWithTag(k,true)[0]
    private fun edit(k:String,s:String){
        firstNode(k).performSemanticsAction(SemanticsActions.SetText){check(it(AnnotatedString(s)))}
    }
    private fun tap(k:String){
        firstNode(k).performScrollTo().assertIsDisplayed().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
    }
    private fun field(k:String)=firstNode(k).fetchSemanticsNode().config[SemanticsProperties.EditableText].text
    private fun at(list:String,k:String){
        node(list).performScrollToNode(hasTestTag(k))
        firstNode(k).performScrollTo().assertIsDisplayed()
    }
    private fun translated(fr:String,en:String,ar:String)=when(lang){"ar"->ar;"en"->en;else->fr}
    private fun seek(list:String,matcher:SemanticsMatcher){
        ui.waitUntil(16000){runCatching{node(list).performScrollToNode(matcher)}.isSuccess}
    }
    private val inset:Modifier @Composable get()=Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
    private lateinit var input:androidx.compose.ui.input.InputModeManager
    private var open by mutableStateOf(true)
    @Composable private fun Window(name:String, body:@Composable ()->Unit){
        val state=androidx.compose.runtime.saveable.rememberSaveableStateHolder()
        if(open) state.SaveableStateProvider(name){body()} else Text("Salon A")
    }
    private fun interrupt(){
        ui.runOnIdle{open=false}
        ui.onNodeWithText("Salon A",useUnmergedTree=true).assertIsDisplayed()
        ui.runOnIdle{open=true}
    }
    private fun seen(label:String)=ui.onNodeWithText(label,useUnmergedTree=true)
    private fun expectText(list:String,label:String){
        seek(list,hasText(label))
        seen(label).performScrollTo().assertIsDisplayed()
    }
    private val events=java.util.concurrent.CopyOnWriteArrayList<String>()
    private fun mock(){
        check(BuildConfig.AUTH_FUNCTION_URL.startsWith("https://services.invalid/"))
        URL.setURLStreamHandlerFactory { scheme->if(scheme!="https") null else object:URLStreamHandler(){
            override fun openConnection(u:URL):URLConnection=Isolated(u)
        }}
    }
    private fun replyTo(body:JSONObject):Pair<Int,JSONObject>{
        val action=body.getString("action")
        events.add(action)
        return when(action){
            "list_inbox"->if(events.size==2)403 to JSONObject().put("error","forbidden") else
                200 to JSONObject().put("ok",true).put("result",JSONArray().put(JSONObject().put("id",UUID.randomUUID().toString())
                   .put("event_code","appointment_reminder").put("sent_at","2026-12-30T10:00:00Z").put("status","sent")
                   .put("payload_redacted",JSONObject().put("title",if(events.size==1)"Agenda A" else "Agenda C"))))
            "subscription_access"->200 to JSONObject().put("subscription_access",JSONObject().put("state","expired").put("paid_access",false).put("erp_access",false))
            "list_recovery_requests"->200 to JSONObject().put("requests",JSONArray())
            "revoke_device"->403 to JSONObject().put("error","forbidden")
            else->error("unexpected simulation")
        }
    }
    private inner class Isolated(url:URL): HttpsURLConnection(url) {
    private val sink=ByteArrayOutputStream()
    private val reply by lazy { check(url.host=="services.invalid"); replyTo(JSONObject(sink.toString("UTF-8"))) }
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

    @Test fun preference(){
        val repo=lab()
        val a=actor("site_manager")
        val api=AuthApi(ui.activity)
        val pref=NaxaServicesPreferences(ui.activity)
        val initial=pref.themeMode()
        var panel by mutableStateOf(false)
        var landscape by mutableStateOf(false)
        var current by mutableStateOf(lang)
        show{
            if(!panel) SettingsContent(inset,repo,a,api,!night,{},{panel=true},{})
            else {
                val cfg=android.content.res.Configuration(LocalConfiguration.current)
                cfg.orientation=if(landscape)android.content.res.Configuration.ORIENTATION_LANDSCAPE else android.content.res.Configuration.ORIENTATION_PORTRAIT
                CompositionLocalProvider(LocalConfiguration provides cfg){
                    Box(if(landscape)Modifier.height(320.dp) else inset){
                        AppearanceSettingsContent(current,pref,{},{current=it;pref.saveMemberLocale(who,it)})
                    }
                }
            }
        }
        at("ns-preferences","settings-appearance")
        snap("start")
        tap("settings-appearance")
        ui.runOnIdle{check(input.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard))}
        val option=ui.onNode(hasText("English") and hasClickAction())
        option.performScrollTo().assertIsDisplayed().performSemanticsAction(SemanticsActions.RequestFocus)
        option.assertIsFocused()
        snap("during")
        ui.runOnIdle{landscape=true}
        option.performScrollTo().assertIsDisplayed().assertIsFocused().performClick()
        option.assertIsSelected()
        check(pref.memberLocale(who)=="en" && pref.themeMode()==initial)
        snap("finish")
        note("settings compact orientation simulated language=en focus held theme retained")
    }

    @Test fun wave(){
        var recovery by mutableStateOf(false)
        var exits=0
        fun visible()=androidx.core.view.ViewCompat.getRootWindowInsets(ui.activity.window.decorView)?.isVisible(androidx.core.view.WindowInsetsCompat.Type.ime())
        show{ LoginScreen(false,null,lang,{_,_,_->error("login")},{recovery=true},{},!night,{},recovering=recovery,onRecoveryBack={exits++; recovery=false}) }
        val id=node("login-identifier")
        id.performScrollTo().performClick()
        edit("login-identifier","SALON")
        ui.waitUntil(9000){androidx.core.view.ViewCompat.getRootWindowInsets(ui.activity.window.decorView)?.isVisible(androidx.core.view.WindowInsetsCompat.Type.ime())==true}
        id.assertIsFocused()
        snap("start")
        ui.mainClock.autoAdvance=false
        node("access-recover").performSemanticsAction(SemanticsActions.OnClick)
        ui.mainClock.advanceTimeBy(64)
        node("access-wave").assertExists()
        check(recovery && exits==0)
        note("wave entered IME-at-64ms="+visible())
        // Do not advance the panel clock while Android is still independently hiding the IME.
        ui.waitUntil(9000){visible()==false}
        ui.mainClock.advanceTimeBy(48)
        node("access-wave").assertExists()
        check(visible()==false && recovery && exits==0)
        note("wave IME-dismissed=true compose-clock=112ms")
        snap("during")
        ui.runOnUiThread{ui.activity.onBackPressedDispatcher.onBackPressed()}
        ui.mainClock.advanceTimeBy(480)
        ui.mainClock.autoAdvance=true
        ui.waitForIdle()
        note("wave exits="+exits+" login="+(!recovery)+" IME-end="+visible())
        check(!recovery && exits==1)
        check(field("login-identifier")=="SALON")
        node("access-wave").assertDoesNotExist()
        id.performScrollTo().assertIsDisplayed()
        snap("finish")
        note("login IME=true scale=200 wave=112ms back form retained")
    }
    @Test fun indicator(){
        val pref=NaxaServicesPreferences(ui.activity)
        pref.saveStaySignedIn(false)
        show{ LoginScreen(false,null,lang,{_,_,_->error("login")},{},{},!night,{}) }
        val row=node("access-stay")
        row.performScrollTo().assertIsDisplayed().assertIsOff()
        val box=row.fetchSemanticsNode().boundsInRoot
        fun width():Int{
            val b=row.captureToImage().asAndroidBitmap()
            val base=b.getPixel(1,1)
            val first=if(lang=="ar")b.width-1 else 0
            val dir=if(lang=="ar")-1 else 1
            val mid=b.height/2
            val hit=(0 until minOf(64,b.width)).filter{i->
                (maxOf(mid-24,0) until minOf(mid+24,b.height)).any{y->
                    val px=b.getPixel(first+dir*i,y)
                    kotlin.math.abs(android.graphics.Color.green(px)-android.graphics.Color.green(base))>60 ||
                    kotlin.math.abs(android.graphics.Color.red(px)-android.graphics.Color.red(base))>60
                }
            }
            return if(hit.isEmpty())0 else hit.last()-hit.first()+1
        }
        val old=width()
        snap("start")
        ui.mainClock.autoAdvance=false
        row.performSemanticsAction(SemanticsActions.OnClick)
        ui.mainClock.advanceTimeBy(80)
        val mid=width()
        snap("during")
        ui.mainClock.advanceTimeBy(320)
        ui.mainClock.autoAdvance=true
        ui.waitForIdle()
        row.assertIsOn()
        check(pref.staySignedIn() && row.fetchSemanticsNode().boundsInRoot==box)
        val end=width()
        snap("finish")
        note("indicator widths-px="+old+","+mid+","+end+" row=stable")
        check(old>0 && end>old)
    }
    @Test fun veil(){
        val repo=lab()
        val api=AuthApi(ui.activity)
        val pref=NaxaServicesPreferences(ui.activity)
        val a=actor("site_manager")
        var route by mutableStateOf(AppRoute.MENU)
        show{ ErpScreen(true,route,api,a,repo,"Atelier","site_manager",!night,{},{route=it},{},null,{},pref,lang,{},{},"coiffure",{},false,0,{},{}) }
        val anchor=node("ns-header-actions")
        val rect=anchor.fetchSemanticsNode().boundsInRoot
        snap("start")
        node("ns-header-drawer").performClick()
        ui.waitForIdle()
        node("ns-drawer-content").assertIsDisplayed()
        val d=ui.activity.onBackPressedDispatcher
        fun back(f:Float)=androidx.activity.BackEventCompat(0f,440f,f,androidx.activity.BackEventCompat.EDGE_LEFT)
        ui.runOnUiThread{d.dispatchOnBackStarted(back(0f))}
        ui.waitForIdle()
        ui.runOnUiThread{d.dispatchOnBackProgressed(back(.55f))}
        ui.waitForIdle()
        snap("during")
        ui.runOnUiThread{d.dispatchOnBackCancelled()}
        ui.waitForIdle()
        node("ns-drawer-content").assertIsDisplayed()
        check(route==AppRoute.MENU)
        snap("finish")
        ui.runOnUiThread{d.onBackPressed()}
        ui.waitForIdle()
        check(anchor.fetchSemanticsNode().boundsInRoot==rect)
        anchor.performClick()
        waitTag("ns-header-theme")
        node("ns-header-theme").assertIsDisplayed()
        check(route==AppRoute.MENU)
        note("menu drawer dispatch=55% cancelled anchor=stable menu reopened")
    }
}
