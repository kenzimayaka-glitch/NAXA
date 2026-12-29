package cm.naxa.naxaservices

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.asAndroidBitmap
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

@RunWith(AndroidJUnit4::class)
class ServicesDepth {
    @get:Rule val ui=createAndroidComposeRule<ComponentActivity>()
    private val org=UUID.randomUUID().toString()
    private val member=UUID.randomUUID().toString()
    private val a=UUID.randomUUID().toString()
    private val b=UUID.randomUUID().toString()
    private val sites=mutableStateOf(listOf(a,b))
    private val role=mutableStateOf("promoter")
    private lateinit var db:NsServicesDatabase
    private lateinit var repo:NaxaServicesLocalRepository
    private fun note(value:String) { android.util.Log.i("NsDepth",value) }
    @Before fun start(){
        db=Room.inMemoryDatabaseBuilder(ui.activity.applicationContext,NsServicesDatabase::class.java).allowMainThreadQueries().build()
        repo=NaxaServicesLocalRepository(db,LocalQueueOwner(org,member,"synthetic"))
    }
    @After fun close(){db.close()}
    private fun profile(route:AppRoute=AppRoute.PROFILE){
        val ctx=ui.activity
        val config=android.content.res.Configuration(ctx.resources.configuration).apply {setLocale(Locale.FRENCH)}
        val local=workspaceContext(ctx,config)
        val api=AuthApi(local)
        val prefs=NaxaServicesPreferences(local)
        ui.setContent {
            val user=AuthAccount(member,"QA",role.value,org,"QA","multi_site_network","fr",sites.value,
                sites.value.map{ AuthSite(it,"",if(it==a)"Nord" else "Sud","","") },"pressing")
            CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides local,
                androidx.activity.compose.LocalActivityResultRegistryOwner provides ctx){
                NaxaServicesTheme(light=true){Surface(Modifier.fillMaxSize()){
                    ErpScreen(route==AppRoute.PRESSING,route,api,AuthSession("","",3600L,false,user,"synthetic"),repo,
                        "QA",user.roleCode,true,{},{},{},null,{},prefs,"fr",{},{},"pressing",{},false,0,{},{})
                }}
            }
        }
        ui.waitForIdle()
    }
    private fun scroll(tag:String,what:SemanticsMatcher) {
        ui.onNodeWithTag(tag).performScrollToNode(what)
        ui.waitForIdle()
    }
    @Test fun currentSiteHistory(){
        runBlocking {
            for(id in listOf(a,b)) repo.dao.insertManagementRecord(LocalManagementRecord(
                UUID.randomUUID().toString(),org,id,"sale","QA",if(id==a)"Témoin Nord" else "Témoin Sud",
                "",0,0,null,"draft","{}",member,1L))
        }
        profile()
        scroll("ns-profile-list",hasText("Témoin Nord"))
        ui.onNodeWithText("Témoin Nord").assertIsDisplayed()
        note("history A visible in ErpScreen")
        ui.runOnIdle { sites.value=listOf(b) }
        ui.waitForIdle()
        check(ui.onAllNodesWithText("Témoin Nord").fetchSemanticsNodes().isEmpty()){"stale site after grant change"}
        scroll("ns-profile-list",hasText("Témoin Sud"))
        ui.onNodeWithText("Témoin Sud").assertIsDisplayed()
        note("history B visible in ErpScreen")
        ui.runOnIdle { sites.value=emptyList() }
        ui.waitForIdle()
        ui.onNodeWithText("Témoin Sud").assertDoesNotExist()
        scroll("ns-profile-list",hasText("Aucun point de vente n’est affecté à ce compte."))
        note("history A to B to none PASS")
    }
    @Test fun visibleCodeAndMembership(){
        val id=UUID.randomUUID().toString()
        val foreign=UUID.randomUUID().toString()
        runBlocking {
            repo.ensureDefaultLoyaltyPrograms(org,"pressing")
            for(key in listOf(id,foreign)) repo.dao.insertCustomer(LocalCustomer(key,org,
                if(key==id)a else b,if(key==id)"Carte Nord" else "Carte Sud","","",false,1L))
        }
        profile()
        val entry="Programme de fidélité"
        scroll("ns-profile-list",hasText(entry))
        ui.onNodeWithText(entry).performClick()
        ui.waitForIdle()
        scroll("loyalty-list",hasText("Carte Nord"))
        ui.onNodeWithText("Carte Sud").assertDoesNotExist()
        ui.onNodeWithText("Carte Nord").performClick()
        val code="QR de la carte"
        scroll("loyalty-list",hasContentDescription(code))
        val img=ui.onNodeWithContentDescription(code).performScrollTo().assertIsDisplayed().captureToImage().asAndroidBitmap()
        check(cardFrame(img)==id){"QR readback"}
        note("rendered QR roundtrip PASS")
        val label="Identifiant ou contenu QR"
        scroll("loyalty-list",hasText(label))
        ui.onNodeWithText(label).performTextReplacement("NSC1:"+foreign)
        scroll("loyalty-list",hasText("Carte inconnue sur ce site"))
        ui.onNodeWithContentDescription(code).assertDoesNotExist()
        ui.onNodeWithText("Carte inconnue sur ce site").performScrollTo().assertIsDisplayed()
        ui.runOnIdle { role.value="cashier" }
        ui.waitForIdle()
        ui.onNodeWithTag("loyalty-list").assertDoesNotExist()
        scroll("ns-profile-list",hasText("Historique"))
        ui.onNodeWithText(entry).assertDoesNotExist()
        note("foreign card blocked and promoter removed PASS")
    }
    @Test fun pressingLifecycle(){
        val order=LocalPressingOrder(UUID.randomUUID().toString(),org,a,null,"NS-QA","Essai","","Lot",0,0,
            1811356800000L,actorMemberId=member,createdAtMillis=1L,updatedAtMillis=1L)
        runBlocking { repo.dao.insertPressingOrder(order) }
        role.value="pressing_operator"
        profile(AppRoute.PRESSING)
        val label="Motif obligatoire pour l'étape suivante"
        val steps=listOf("Lancer le traitement" to "in_progress","Marquer le linge prêt" to "ready","Confirmer le retrait" to "picked_up")
        for((i,step) in steps.withIndex()){
            val (button,to)=step
            ui.waitUntil(10000L){ui.onAllNodesWithText(button).fetchSemanticsNodes().isNotEmpty()}
            scroll("ns-ticket-list",hasText(button))
            ui.onNodeWithText(button).assertIsNotEnabled()
            ui.onNodeWithText(label).performTextReplacement("QA")
            ui.onNodeWithText(button).assertIsNotEnabled()
            ui.onNodeWithText(label).performTextReplacement("Essai")
            ui.onNodeWithText(button).assertIsEnabled().performClick()
            ui.waitUntil(10000L){runBlocking { repo.dao.findPressingOrder(order.id,org,a)?.status==to }}
            runBlocking {
                val history=repo.dao.observePressingStatusEvents(order.id,org,a).first()
                check(history.size==i+1 && history.count { it.toStatus==to && it.actorMemberId==member && it.reason=="Essai" }==1)
                check(repo.dao.findPressingOrder(order.id,org,b)==null)
            }
            note("ticket transition "+to+" recorded once PASS")
        }
        ui.waitUntil(10000L){ui.onAllNodesWithText(label).fetchSemanticsNodes().isEmpty()}
        ui.onNodeWithTag("ns-ticket").assertExists()
        for((button,_) in steps) ui.onNodeWithText(button).assertDoesNotExist()
        val stale=runBlocking { runCatching { repo.advancePressingOrder(order,member,"Essai") } }
        check(stale.isFailure && runBlocking {repo.dao.observePressingStatusEvents(order.id,org,a).first().size==3})
        note("completed ticket stale transition rejected PASS")
    }
}
