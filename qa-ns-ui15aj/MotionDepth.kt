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
    @Test fun perimeter(){
        val repo=lab()
        val api=AuthApi(ui.activity)
        runBlocking{
            repo.dao.insertSite(LocalSite(site,org,"A","Atelier A","","",createdAtMillis=1L))
            repo.dao.insertSite(LocalSite(bSite,org,"B","Atelier B","","",createdAtMillis=2L))
        }
        var a by mutableStateOf(actor("network_manager",listOf(site,bSite)))
        val both=a.account.activeSites
        show{Window("NETWORK"){OrganizationWorkspaceContent(inset,AppRoute.NETWORK,repo,api,a,{error("write")})}}
        val list="workspace-org-list"
        expectText(list,"Atelier B")
        snap("start")
        ui.runOnIdle{a=a.copy(account=a.account.copy(activeSiteIds=listOf(site),activeSites=both))}
        expectText(list,"Atelier A")
        seen("Atelier B").assertDoesNotExist()
        expectText(list,"Salon A")
        seen("Salon B").assertDoesNotExist()
        snap("during")
        ui.runOnIdle{a=a.copy(account=a.account.copy(activeSiteIds=emptyList()))}
        interrupt()
        expectText(list,translated("Aucun point de vente affecté.","No assigned locations.","لم تُعيّن نقطة بيع."))
        seen("Salon A").assertDoesNotExist()
        seen("Atelier A").assertDoesNotExist()
        check(runBlocking{repo.dao.observeSites(org).first().size}==2)
        snap("finish")
        note("network active-and-local 2->1->0 metadata=stale db=2")
    }
    @Test fun location(){
        val repo=lab()
        val api=AuthApi(ui.activity)
        val a=actor("promoter")
        show{Window("SITES"){OrganizationWorkspaceContent(inset,AppRoute.SITES,repo,api,a,{error("write")})}}
        val list="workspace-org-list"
        at(list,"site-name")
        edit("site-code","A1")
        edit("site-name","A".repeat(121))
        at(list,"site-name-error")
        node("site-create").assertIsNotEnabled()
        snap("start")
        interrupt()
        at(list,"site-name-error")
        check(field("site-name").length==121 && field("site-code")=="A1")
        edit("site-name","Salon C")
        node("site-name-error").assertDoesNotExist()
        node("site-name").performScrollTo().assertIsDisplayed()
        snap("during")
        interrupt()
        at(list,"site-create")
        node("site-create").assertIsEnabled()
        check(field("site-name")=="Salon C" && runBlocking{repo.dao.observeSites(org).first().isEmpty()})
        snap("finish")
        note("site name=121 refused interrupted corrected restored submit=not-tapped sites=0")
    }
    @Test fun owner(){
        val repo=lab()
        val api=AuthApi(ui.activity)
        val a=actor("network_manager")
        var route by mutableStateOf(AppRoute.ORGANIZATION)
        show{key(route){OrganizationWorkspaceContent(inset,route,repo,api,a,{error("write")})}}
        val list="workspace-org-list"
        expectText(list,"Salon")
        ui.onAllNodes(hasSetTextAction(),true).assertCountEquals(0)
        snap("start")
        ui.runOnIdle{route=AppRoute.NETWORK}
        expectText(list,"Salon A")
        node("site-create").assertDoesNotExist()
        snap("during")
        ui.runOnIdle{route=AppRoute.ORGANIZATION}
        expectText(list,translated("Seul le promoteur peut modifier les informations de l’entreprise.","Only the owner can change business details.","يمكن لصاحب المشروع فقط تعديل بيانات المنشأة."))
        ui.onAllNodes(hasSetTextAction(),true).assertCountEquals(0)
        check(runBlocking{repo.dao.observeOrganizationProfile(org).first()}==null)
        snap("finish")
        note("organization read-only edits=0 return=network_manager writes=0")
    }
    @Test fun local(){
        val repo=lab()
        val api=AuthApi(ui.activity)
        val pref=NaxaServicesPreferences(ui.activity)
        var a by mutableStateOf(actor("site_manager"))
        show{ErpScreen(true,AppRoute.LOCAL_SITES,api,a,repo,"Atelier","site_manager",!night,{},{},{},null,{},pref,lang,{},{},"coiffure",{},false,0,{},{})}
        fun present(s:String){
            ui.waitUntil(12000){ui.onAllNodesWithText(s,useUnmergedTree=true).fetchSemanticsNodes().isNotEmpty()}
            seen(s).assertIsDisplayed()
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
    @Test fun assistance(){
        val repo=lab()
        val a=actor("receptionist")
        show{Window("LIVECHAT"){LivechatContent(inset.testTag("live-list"),repo,a)}}
        at("live-list","support-subject")
        edit("support-subject","Agenda")
        edit("support-body","ABC")
        tap("support-save")
        at("live-list","support-error")
        snap("start")
        interrupt()
        at("live-list","support-subject")
        check(field("support-subject")=="Agenda" && field("support-body")=="ABC")
        snap("during")
        edit("support-body","Agenda 12345")
        node("support-body").performScrollTo().assertIsDisplayed()
        check(runBlocking{repo.dao.observeOwnedSupportRequests(org,who,dev,site).first().isEmpty()})
        node("support-error").assertDoesNotExist()
        snap("finish")
        note("support invalid interrupted restored corrected no queue no send")
    }
    @Test fun hours(){
        val repo=lab()
        val a=actor("accountant",listOf(site,bSite))
        show{Window("TEAM_PERFORMANCE"){TeamPerformanceContent(inset,repo,a)}}
        val list="ns-hours"
        expectText(list,"Salon A")
        snap("start")
        seen("Salon A").performClick()
        seen("Salon B").performClick()
        expectText(list,translated("Horaires récents","Recent attendance","الحضور الأخير"))
        node("ns-pay-editor").assertDoesNotExist()
        snap("during")
        interrupt()
        expectText(list,"Salon B")
        node("ns-pay-editor").assertDoesNotExist()
        check(runBlocking{repo.dao.observeManagementRecords(org,bSite).first().isEmpty()})
        snap("finish")
        note("attendance accountant A->B restored empty no payroll editor")
    }
    @Test fun profile(){
        val repo=lab()
        val api=AuthApi(ui.activity)
        val pref=NaxaServicesPreferences(ui.activity)
        val a=actor("hair_stylist")
        val invoice=runBlocking{repo.createManagementRecord(org,site,"invoice","FA-02","Alpha","Bravo",4000L,0L,null,"open","{}",who)}
        check(!profileRecordVisible(a,site,"coiffure",invoice))
        show{Window("PROFILE"){ProfileContent(inset,a,api,"coiffure",repo,pref,{},{})}}
        val list="ns-profile-list"
        at(list,"member-reference")
        snap("start")
        tap("member-reference")
        expectText(list,who)
        snap("during")
        interrupt()
        at(list,"member-reference")
        seen(who).assertDoesNotExist()
        at(list,"profile-history-empty")
        check(runBlocking{repo.dao.observeManagementRecords(org,site).first().single()}==invoice)
        snap("finish")
        note("profile restricted hidden-invoice=1 reference=hidden-on-return empty-history")
    }
}
