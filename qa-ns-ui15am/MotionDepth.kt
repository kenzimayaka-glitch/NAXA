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
    @Test fun local(){
        val repo=lab()
        val api=AuthApi(ui.activity)
        val pref=NaxaServicesPreferences(ui.activity)
        var a by mutableStateOf(actor("site_manager"))
        show{ErpScreen(true,AppRoute.LOCAL_SITES,api,a,repo,"Atelier","site_manager",!night,{},{},{},null,{},pref,lang,{},{},"coiffure",{},false,0,{},{})}
        fun present(s:String){
            val match=hasText(s) and hasAnyAncestor(hasScrollToIndexAction())
            ui.waitUntil(12000){ui.onAllNodes(match,true).fetchSemanticsNodes().size==1}
            ui.onNode(match,true).performScrollTo().assertIsDisplayed()
        }
        present("Salon A")
        snap("start")
        ui.runOnIdle{a=a.copy(account=a.account.copy(activeSites=emptyList()))}
        present(translated("Site indisponible","Location unavailable","موقع غير متاح"))
        seen("Salon A").assertDoesNotExist()
        snap("during")
        ui.runOnIdle{a=a.copy(account=a.account.copy(activeSiteIds=emptyList()))}
        present(translated("Aucun site affecté","No assigned site","لم يُعيّن موقع"))
        seen("Salon A").assertDoesNotExist()
        snap("finish")
        note("erp offline site=assigned->missing->none")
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

    @Test fun expired(){
        mock()
        val session=actor("promoter")
        val api=AuthApi(ui.activity)
        val list="periods"
        val action=translated("Vérifier les droits payés","Check paid access","التحقق من الوصول المدفوع")
        val outcome=translated("Période payée expirée","Paid period expired","انتهت الفترة المدفوعة")
        show{Window("SUBSCRIPTIONS"){SubscriptionsContent(inset.testTag(list),api,session)}}
        expectText(list,action)
        snap("start")
        seen(action).performClick()
        expectText(list,outcome)
        snap("during")
        interrupt()
        expectText(list,action)
        seen(outcome).assertDoesNotExist()
        check(events.toList()==listOf("subscription_access"))
        snap("finish")
        note("subscription expired consult=1 no intent no payment")
    }
    @Test fun refusal(){
        mock()
        val session=actor("promoter")
        val api=AuthApi(ui.activity)
        val list="access-admin"
        show{Window("SECURITY"){AccessManagementContent(inset.testTag(list),api,session)}}
        at(list,"revoke-id")
        edit("revoke-id","LAB-01")
        node("revoke-id").performScrollTo().assertIsDisplayed()
        snap("start")
        tap("revoke-submit")
        at(list,"revoke-problem")
        check(field("revoke-id")=="LAB-01")
        check(node("revoke-problem").fetchSemanticsNode().config[SemanticsProperties.LiveRegion]==LiveRegionMode.Assertive)
        snap("during")
        interrupt()
        at(list,"revoke-id")
        check(field("revoke-id")=="LAB-01")
        edit("revoke-id","LAB-02")
        node("revoke-problem").assertDoesNotExist()
        check(events.count{it=="revoke_device"}==1 && events.all{it=="list_recovery_requests"||it=="revoke_device"})
        snap("finish")
        note("revocation fake 403 local alert retained retry=0 no device")
    }
}
