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
    @Test fun home(){
        val repo=lab()
        val api=AuthApi(ui.activity)
        val pref=NaxaServicesPreferences(ui.activity)
        var a by mutableStateOf(actor("promoter"))
        var route by mutableStateOf(AppRoute.DASHBOARD)
        show{ErpScreen(true,route,api,a,repo,"Atelier","promoter",!night,{},{route=it},{},null,{},pref,lang,{},{},"coiffure",{},false,0,{},{})}
        expectText("home-flow","Salon A")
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
    @Test fun grant(){
        val a=actor("network_manager",listOf(site,bSite))
        val api=AuthApi(ui.activity)
        val list="staff-list"
        check(teamScopes("workstation_manager",listOf(site,bSite),AuthWorkstation("w",site,"A","Atelier","hair_chair",1,"active")).isEmpty())
        show{TeamManagementContent(inset.testTag(list),api,a)}
        at(list,"grant-name")
        edit("grant-name","Alpha")
        fun box(i:Int)=ui.onAllNodes(isToggleable(),true)[i]
        box(1).performScrollTo().performClick()
        box(0).assertIsOn()
        box(1).assertIsOn()
        snap("start")
        tap("grant-role")
        seen(workspaceRole("workstation_manager",lang=="en",lang=="ar")).performClick()
        box(0).performScrollTo().assertIsOn()
        box(1).assertIsOff()
        node("grant-submit").assertIsNotEnabled()
        snap("during")
        box(1).performScrollTo().performClick()
        box(1).assertIsOn()
        box(0).assertIsOff()
        box(0).performScrollTo().performClick()
        box(1).assertIsOff()
        box(0).assertIsOn()
        at(list,"grant-submit")
        node("grant-submit").assertIsNotEnabled()
        snap("finish")
        note("team sites=2 exclusive=1 switched=1 restored=1 no station-no grant")
    }
    @Test fun advice(){
        val repo=lab()
        var a by mutableStateOf(actor("accountant",listOf(site,bSite)))
        show {key(a.account.memberId,a.account.activeSiteIds){AiInsightsContent(inset,repo,a)}}
        fun scope(n:Int){
            val s=translated("Périmètre : ","Scope: ","النطاق ")+n
            seek("insights-list",hasText(s,substring=true))
            ui.onNodeWithText(s,substring=true,useUnmergedTree=true).performScrollTo().assertIsDisplayed()
        }
        scope(2)
        snap("start")
        ui.runOnIdle{a=actor("accountant",emptyList())}
        scope(0)
        snap("during")
        ui.runOnIdle{a=actor("accountant",listOf(bSite)).let{it.copy(account=it.account.copy(memberId=UUID.randomUUID().toString()))}}
        scope(1)
        snap("finish")
        note("local insights 2->0->1 new session no remote")
    }
    @Test fun fiscal(){
        val repo=lab()
        var a by mutableStateOf(actor("accountant"))
        show{key(a.account.roleCode){
            if(canAccessConfiguredRoute(AppRoute.TAXES,a.account.roleCode,"coiffure"))TaxesContent(inset,repo,a)
            else Text(workspaceRole(a.account.roleCode,lang=="en",lang=="ar"),Modifier.testTag("other-role"))
        }}
        at("tax-list","tax-base")
        edit("tax-base","")
        edit("tax-rate","")
        node("tax-estimate").performScrollTo().assertIsDisplayed()
        snap("start")
        ui.runOnIdle{a=actor("cashier")}
        node("other-role").assertIsDisplayed()
        node("tax-save").assertDoesNotExist()
        snap("during")
        ui.runOnIdle{a=actor("accountant")}
        at("tax-list","tax-base")
        check(field("tax-base").isEmpty())
        check(runBlocking{repo.dao.observeManagementRecords(org,site).first().isEmpty()})
        snap("finish")
        note("tax filter accountant->cashier->accountant empty no write")
    }
    @Test fun priority(){
        val repo=lab()
        val a=actor("receptionist")
        show{SupportContent(inset,repo,a)}
        at("support-list","priority-high")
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
