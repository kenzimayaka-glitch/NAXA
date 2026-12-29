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
        repo=NaxaServicesLocalRepository(db)
    }
    @After fun close(){db.close()}
    private fun profile(){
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
                    ProfileContent(Modifier,AuthSession("","",3600L,false,user),api,"pressing",repo,prefs,{},{})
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
        ui.runOnIdle { sites.value=listOf(b) }
        ui.waitForIdle()
        check(ui.onAllNodesWithText("Témoin Nord").fetchSemanticsNodes().isEmpty()){"stale site after grant change"}
        scroll("ns-profile-list",hasText("Témoin Sud"))
        ui.onNodeWithText("Témoin Sud").assertIsDisplayed()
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
        ui.onNodeWithText("Carte inconnue sur ce site").assertIsDisplayed()
        ui.runOnIdle { role.value="cashier" }
        ui.waitForIdle()
        ui.onNodeWithTag("loyalty-list").assertDoesNotExist()
        scroll("ns-profile-list",hasText("Historique"))
        ui.onNodeWithText(entry).assertDoesNotExist()
        note("foreign card blocked and promoter removed PASS")
    }
    @Test fun pressingMotion(){
        val state=mutableStateOf("received")
        ui.setContent {
            NaxaServicesTheme(light=true){
                Column {
                    for (dir in listOf(LayoutDirection.Ltr,LayoutDirection.Rtl)) {
                        CompositionLocalProvider(LocalLayoutDirection provides dir) {
                            Surface(Modifier.fillMaxWidth().testTag(dir.name)){TicketProgress(state.value)}
                        }
                    }
                }
            }
        }
        ui.waitForIdle()
        ui.mainClock.autoAdvance=false
        fun frame(tag:String):IntArray{
            val image=ui.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
            val row=IntArray(image.width)
            image.getPixels(row,0,row.size,0,image.height/2,row.size,1)
            if(tag=="Rtl")row.reverse()
            return row
        }
        val tags=listOf("Ltr","Rtl")
        val initial=tags.map{frame(it)}
        ui.runOnUiThread { state.value="in_progress" }
        ui.mainClock.advanceTimeBy(112)
        val mid=tags.map{frame(it)}
        ui.mainClock.advanceTimeBy(320)
        val final=tags.map{frame(it)}
        ui.mainClock.autoAdvance=true
        for(i in tags.indices){
            val n=initial[i].size
            fun count(row:IntArray)= (n/16..n*3/10).count{initial[i][it]!=row[it]}
            val part=count(mid[i])
            val total=count(final[i])
            note("ticket "+tags[i]+" pixels 0 / "+part+" / "+total)
            check(part>0 && part<total && total>n/5){"pressing direction"}
        }
    }
}
