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
    @Test fun bill(){
        check(!BuildConfig.BILLING_SETTLEMENT_ENABLED)
        val repo=lab()
        val original=runBlocking{repo.createManagementRecord(org,site,"invoice","FA-01","Coupe","Alpha",4000L,0L,null,"open","{}",who)}
        fun rows()=runBlocking{repo.dao.observeManagementRecords(org,site).first()}
        show{Window("BILLING"){ BillingContent(inset,repo,actor("accountant")) }}
        seek("bill-list",hasText("FA-01",substring=true))
        ui.onNodeWithText("FA-01",substring=true,useUnmergedTree=true).performScrollTo().assertIsDisplayed()
        snap("start")
        at("bill-list","billing-type-credit_note")
        tap("billing-type-credit_note")
        edit("bill-person","Alpha")
        edit("bill-label","FA-01")
        edit("bill-total","0")
        tap("bill-save")
        node("bill-error").performScrollTo().assertIsDisplayed().assertTextEquals(translated("Vérifie le client, le libellé et les montants.","Check the customer, description and amounts.","تحقّق من العميل والتسمية والمبالغ."))
        check(rows().single()==original)
        snap("during")
        edit("bill-total","1200")
        interrupt()
        seek("bill-list",hasTestTag("bill-total"))
        check(field("bill-label")=="FA-01" && field("bill-person")=="Alpha" && field("bill-total")=="1200")
        node("billing-type-credit_note").assertIsSelected()
        node("bill-error").assertDoesNotExist()
        node("bill-total").performScrollTo().assertIsDisplayed()
        snap("finish")
        tap("bill-save")
        ui.waitUntil(10000){rows().size==2}
        val after=rows()
        check(original in after && after.single{it.recordType=="credit_note"}.let{it.title=="FA-01" && it.amountXaf==1200L && it.paidXaf==0L})
        note("bill refusal=0 mutations=0 restore=type+person+title+amount original=intact credit=1 settlement=off")
    }
    @Test fun pickup(){
        val repo=lab()
        val a=actor("pressing_operator").let{it.copy(account=it.account.copy(activityProfile="pressing"))}
        val initial=runBlocking{repo.createPressingOrder(org,site,null,"Alpha","","Coton",4000L,0L,System.currentTimeMillis()+86400000L,who)}
        fun order()=runBlocking{repo.dao.findPressingOrder(initial.id,org,site)!!}
        fun events()=runBlocking{repo.dao.observePressingStatusEvents(initial.id,org,site).first()}
        runBlocking{repo.advancePressingOrder(initial,who,"Atelier")}
        runBlocking{repo.advancePressingOrder(order(),who,"Controle")}
        val ready=order()
        val before=events()
        check(ready.status=="ready")
        val drafts=mutableStateMapOf<Triple<String,String,String>,String>()
        show{Window("PRESSING"){PressingLocalContent(inset,repo,a,drafts)}}
        seek("ns-ticket-list",hasText("Controle"))
        ui.onNodeWithText("Controle",useUnmergedTree=true).performScrollTo().assertIsDisplayed()
        snap("start")
        val limit="a".repeat(501)
        edit("pickup-reason",limit)
        node("pickup-limit").performScrollTo().assertIsDisplayed().assertTextEquals(translated("Raccourcissez le motif à 500 caractères maximum.","Shorten the reason to 500 characters or fewer.","اختصر السبب إلى 500 حرف كحد أقصى."))
        node("pickup-advance").assertIsNotEnabled()
        snap("during")
        interrupt()
        seek("ns-ticket-list",hasTestTag("pickup-limit"))
        check(field("pickup-reason")==limit && order()==ready && events()==before)
        node("pickup-advance").assertIsNotEnabled()
        edit("pickup-reason","Retrait")
        node("pickup-limit").assertDoesNotExist()
        node("pickup-advance").performScrollTo().assertIsDisplayed().assertIsEnabled()
        ui.onNodeWithText("Controle",useUnmergedTree=true).assertExists()
        snap("finish")
        tap("pickup-advance")
        ui.waitUntil(10000){events().size==before.size+1}
        ui.waitForIdle()
        check(order().status=="picked_up" && events().count{it.reason=="Retrait"}==1)
        ui.runOnIdle{check(drafts.isEmpty())}
        note("pickup ready refusal=501 restore=reason+history transitions=1 draft=cleared")
    }
    @Test fun lost(){
        val old=AuthWorkstation(UUID.randomUUID().toString(),site,"A1","Alpha","hair_chair",1,"active")
        var assigned by mutableStateOf<AuthWorkstation?>(null)
        val update=CompletableDeferred<List<AuthWorkstation>>()
        var calls=0
        show{Column(inset.verticalScroll(rememberScrollState())){
            StationPanel(site,false,{if(++calls==1)listOf(old) else update.await()},assigned,{assigned=it})
        }}
        waitTag("station-choice-0")
        tap("station-choice-0")
        ui.runOnIdle {check(teamScopes("workstation_manager",listOf(site),assigned).size==1)}
        node("station-choice-0").performScrollTo().assertIsDisplayed()
        snap("start")
        tap("station-refresh")
        node("station-choice-0").assertDoesNotExist()
        ui.runOnIdle{check(assigned==null && teamScopes("workstation_manager",listOf(site),assigned).isEmpty())}
        snap("during")
        update.complete(listOf(old.copy(status="inactive"),old.copy(id=UUID.randomUUID().toString(),siteId=bSite)))
        waitTag("station-empty")
        node("station-empty").performScrollTo().assertIsDisplayed().assertTextEquals(translated("Aucun poste actif sur ce site.","No active workstation at this location.","لا توجد محطة نشطة في هذا الموقع."))
        node("station-choice-0").assertDoesNotExist()
        node("station-refresh").assertIsEnabled()
        ui.runOnIdle{check(calls==2 && assigned==null && teamScopes("workstation_manager",listOf(site),assigned).isEmpty())}
        snap("finish")
        note("lost selected=1 pending=0 inactive=0 otherSite=0 scopes=0")
    }
}
