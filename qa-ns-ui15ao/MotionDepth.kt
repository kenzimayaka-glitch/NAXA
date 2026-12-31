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

    @Test fun due(){
        val repo=lab()
        val r=runBlocking{repo.saveRecurringCharge(org,site,null,"Atelier","Loyer",5000L,"monthly",System.currentTimeMillis()-86400000L,3,who)}
        val list="ns-charges-list"
        val k="Modifier cette charge"
        show{Window("CHARGES"){RecurringChargesContent(inset,repo,actor("promoter"))}}
        val mark=translated("En retard","Overdue","المتأخر")
        seek(list,hasText(mark,substring=true))
        ui.onNodeWithText(mark,substring=true,useUnmergedTree=true).performScrollTo().assertIsDisplayed()
        snap("start")
        expectText(list,k)
        seen(k).performClick()
        at(list,"charge-name")
        edit("charge-name","Salon B")
        check(field("charge-name")=="Salon B")
        snap("during")
        tap("charge-drop")
        node("charge-drop").assertDoesNotExist()
        check(field("charge-name").isEmpty())
        expectText(list,k)
        check(runBlocking{repo.dao.findRecurringCharge(r.id,org,site)}==r)
        snap("finish")
        note("due overdue edit abandoned original retained no payment")
    }

    @Test fun remain(){
        val repo=lab()
        val a=actor("promoter")
        val purchase=runBlocking{
            val s=repo.saveSupplier(org,site,"Atelier","","","","",7,"",who)
            repo.createSupplierPurchase(org,site,s.id,"B-01","",listOf(SupplierPurchaseLineDraft(null,"Coton","operating_expense","u",5.0,200L)),0L,0L,0L,0L,null,"",who)
        }
        fun row()=runBlocking{repo.dao.getPurchaseLines(org,site,purchase.id).single()}
        val initial=row()
        runBlocking{repo.receiveSupplierPurchaseLine(org,site,purchase.id,initial.id,2.0,UUID.randomUUID().toString(),who)}
        val list="orders-list"
        show{Window("PURCHASES"){PurchasesContent(inset.testTag(list),repo,a)}}
        val received=translated("reçu : 2.0 · restant : 3.0","received: 2.0 · remaining: 3.0","المستلم 2.0 · المتبقي 3.0")
        seek(list,hasText(received,substring=true))
        ui.onNodeWithText(received,substring=true,useUnmergedTree=true).performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("operating_expense",substring=true,useUnmergedTree=true).assertDoesNotExist()
        val paid=translated(" · réglé : "," · paid: "," · المدفوع ")
        ui.onNodeWithText(paid,substring=true,useUnmergedTree=true).assertExists()
        ui.onNodeWithText("réglé",substring=true,useUnmergedTree=true).assertDoesNotExist()
        snap("start")
        at(list,"received-now")
        check(field("received-now")=="3.0")
        edit("received-now","1")
        check(field("received-now")=="1")
        snap("during")
        interrupt()
        at(list,"received-now")
        check(row().quantityReceived==2.0 && field("received-now")=="3.0")
        check(runBlocking{repo.dao.observePurchaseReceipts(org,site,purchase.id).first().size}==1)
        snap("finish")
        note("purchase ordered=5 received=2 remaining=3 abandoned=1 receipts=1")
    }

    @Test fun home(){
        val repo=lab()
        val api=AuthApi(ui.activity)
        val pref=NaxaServicesPreferences(ui.activity)
        var a by mutableStateOf(actor("promoter"))
        var route by mutableStateOf(AppRoute.DASHBOARD)
        show{ErpScreen(true,route,api,a,repo,"Atelier","promoter",!night,{},{route=it},{},null,{},pref,lang,{},{},"coiffure",{},false,0,{},{})}
        seek("home-flow",hasText("Salon A"))
        ui.onNode(hasText("Salon A") and hasAnyAncestor(hasTestTag("home-flow")),true).performScrollTo().assertIsDisplayed()
        snap("start")
        ui.runOnIdle{a=actor("promoter",emptyList())}
        at("home-flow","home-site-notice")
        node("home-site-notice").assertTextEquals(translated("Aucun site actif","No active site","لا يوجد موقع نشط"))
        at("home-flow","home-site-action")
        snap("during")
        tap("home-site-action")
        ui.waitUntil(8000){route==AppRoute.LOCAL_SITES}
        val empty=translated("Aucun site affecté","No assigned site","لم يُعيّن موقع")
        ui.waitUntil(13000){ui.onAllNodesWithText(empty,useUnmergedTree=true).fetchSemanticsNodes().isNotEmpty()}
        seen(empty).assertIsDisplayed()
        snap("finish")
        note("offline dashboard active->none shortcut=LOCAL_SITES no online action")
    }

    @Test fun priority(){
        val repo=lab()
        val a=actor("receptionist")
        show{SupportContent(inset,repo,a)}
        at("support-list","priority-high")
        ui.runOnIdle{check(input.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard))}
        firstNode("priority-high").performSemanticsAction(SemanticsActions.RequestFocus)
        node("priority-high").assertIsFocused()
        snap("start")
        tap("priority-high")
        node("priority-high").assertIsSelected()
        node("support-submit").assertIsNotEnabled()
        snap("during")
        tap("support-discard")
        node("priority-normal").performScrollTo().assertIsDisplayed().assertIsSelected()
        node("priority-high").assertIsNotSelected()
        node("support-discard").assertDoesNotExist()
        snap("finish")
        note("help focused priority high cancelled normal no submit")
    }

}
