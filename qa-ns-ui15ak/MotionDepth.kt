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
    @Test fun due(){
        val repo=lab()
        val r=runBlocking{repo.saveRecurringCharge(org,site,null,"Atelier","Loyer",5000L,"monthly",System.currentTimeMillis()-86400000L,3,who)}
        val list="ns-charges-list"
        val k="charge-edit-"+r.id
        show{Window("CHARGES"){RecurringChargesContent(inset,repo,actor("promoter"))}}
        val mark=translated("En retard","Overdue","المتأخر")
        seek(list,hasText(mark,substring=true))
        ui.onNodeWithText(mark,substring=true,useUnmergedTree=true).performScrollTo().assertIsDisplayed()
        snap("start")
        at(list,k)
        tap(k)
        at(list,"charge-name")
        edit("charge-name","Salon B")
        check(field("charge-name")=="Salon B")
        snap("during")
        tap("charge-drop")
        node("charge-drop").assertDoesNotExist()
        check(field("charge-name").isEmpty())
        at(list,k)
        check(runBlocking{repo.dao.findRecurringCharge(r.id,org,site)}==r)
        snap("finish")
        note("due overdue edit abandoned original retained no payment")
    }
    @Test fun objective(){
        val repo=lab()
        val a=actor("promoter",listOf(site,bSite))
        runBlocking{repo.createManagementRecord(org,site,"business_goal","OBJ-01","Cible","daily",5000L,0L,null,"open","{}",who)}
        val list="goal-list"
        show{ObjectivesContent(inset.testTag(list),repo,a)}
        val label=translated("Objectif en cours","Current target","الهدف الحالي")
        val empty=translated("Aucune cible enregistrée pour cette période.","No target recorded for this period.","لا يوجد هدف لهذه الفترة.")
        fun target(){
            seek(list,hasText(label,substring=true))
            ui.onNodeWithText(label,substring=true,useUnmergedTree=true).performScrollTo().assertIsDisplayed()
        }
        target()
        snap("start")
        expectText(list,"Salon A")
        seen("Salon A").performClick()
        seen("Salon B").performClick()
        expectText(list,empty)
        ui.onNodeWithText(label,substring=true,useUnmergedTree=true).assertDoesNotExist()
        snap("during")
        expectText(list,"Salon B")
        seen("Salon B").performClick()
        seen("Salon A").performClick()
        target()
        seen(empty).assertDoesNotExist()
        expectText(list,"Salon A")
        snap("finish")
        note("objectives A=target B=empty A=restored")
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
    @Test fun closing(){
        val repo=lab()
        val a=actor("cashier")
        val base=runBlocking{repo.openCashSession(org,site,"CA1","Atelier",1000L,who)}
        val list="cash-flow"
        show{CashLocalContent(inset.testTag(list),repo,a)}
        at(list,"close-count")
        edit("close-count","-1")
        node("close-submit").assertIsNotEnabled()
        snap("start")
        edit("close-count","1000")
        at(list,"close-submit")
        node("close-submit").assertIsEnabled()
        snap("during")
        val results=runBlocking{List(2){async(Dispatchers.IO){runCatching{repo.closeCashSession(org,site,base.id,1000L,"",who)}}}.awaitAll()}
        check(results.count{it.isSuccess}==1 && results.count{it.exceptionOrNull() is IllegalArgumentException}==1)
        at(list,"last-close")
        node("close-submit").assertDoesNotExist()
        seen("Atelier").assertExists()
        val after=runBlocking{repo.dao.findCashSession(base.id,org,site)!!}
        check(after.status=="closed" && after.countedCloseXaf==1000L && after.varianceXaf==0L)
        snap("finish")
        note("cash invalid corrected simultaneous=2 closed=1 rejected=1 variance=0")
    }
    @Test fun quote(){
        val repo=lab()
        val a=actor("receptionist").let{it.copy(account=it.account.copy(activityProfile="couture"))}
        val r=runBlocking{repo.createManagementRecord(org,site,"work_order","D-01","Coton","Bravo",3000L,0L,null,"quote_pending",JSONObject().put("activity_profile","couture").toString(),who)}
        val list="ns-records"
        show{Window("WORK_ORDERS"){WorkOrdersContent(inset,repo,a,"couture")}}
        val step="order-step-waiting_customer"
        at(list,step)
        node(step).assertIsNotEnabled()
        snap("start")
        edit("order-reason","Accord attendu")
        at(list,"order-reason")
        snap("during")
        interrupt()
        at(list,step)
        check(runBlocking{repo.dao.findManagementRecord(org,site,r.id)}==r)
        check(field("order-reason")=="Accord attendu")
        tap(step)
        ui.waitUntil(12000){runBlocking{repo.dao.findManagementRecord(org,site,r.id)?.status}=="waiting_customer"}
        at(list,"service-history")
        ui.onNodeWithText("Accord attendu",useUnmergedTree=true).assertExists()
        snap("finish")
        note("quote interrupted no-transition resume next=waiting_customer history")
    }
}
