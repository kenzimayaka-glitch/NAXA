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
            screenWidthDp=360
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

    private lateinit var input:androidx.compose.ui.input.InputModeManager
    private fun countChanges(a:android.graphics.Bitmap,b:android.graphics.Bitmap,w:Int=a.width):Int{
        check(a.width==b.width && a.height==b.height)
        var n=0
        for(y in 0 until a.height)for(x in 0 until minOf(w,a.width)){
            if(a.getPixel(x,y)!=b.getPixel(x,y)) n++
        }
        return n
    }
    private fun seek(list:String,matcher:SemanticsMatcher){
        ui.waitUntil(16000){runCatching{node(list).performScrollToNode(matcher)}.isSuccess}
    }
    @Test fun undo(){
        val repo=lab()
        val client=UUID.randomUUID().toString()
        val t=System.currentTimeMillis()
        val reward=runBlocking{
            repo.ensureDefaultLoyaltyPrograms(org,"coiffure")
            val p=repo.dao.findLoyaltyProgram(org,"coiffure","points")!!
            repo.dao.insertCustomer(LocalCustomer(client,org,site,"Alpha","","",false,t))
            val granted=LocalLoyaltyEvent(UUID.randomUUID().toString(),org,site,p.id,client,"reward_earned",0L,0L,1,null,"available","",who,t)
            repo.dao.insertLoyaltyEvent(granted)
            granted
        }
        var current by mutableStateOf(actor("promoter"))
        var exits=0
        show { LoyaltyProgramsContent(Modifier.windowInsetsPadding(WindowInsets.safeDrawing),repo,current,"coiffure",{exits++}) }
        seek("loyalty-list",hasText("Alpha"))
        ui.onNodeWithText("Alpha").performScrollTo().assertIsDisplayed()

        ui.onNodeWithText("Alpha").performClick()
        val label="Marquer comme utilisée"
        seek("loyalty-list",hasText(label))
        val use=ui.onNode(hasText(label) and hasClickAction())
        use.performScrollTo().assertIsDisplayed().assertIsEnabled()
        val rect=use.fetchSemanticsNode().boundsInRoot
        fun shot()=use.captureToImage().asAndroidBitmap()
        val a=shot()
        use.performTouchInput{down(center);advanceEventTime(144)}
        ui.mainClock.advanceTimeBy(144)
        android.os.SystemClock.sleep(145)
        val b=shot()
        check(use.fetchSemanticsNode().boundsInRoot==rect)
        use.performTouchInput{this.cancel()}
        ui.mainClock.advanceTimeBy(448)
        android.os.SystemClock.sleep(448)
        val c=shot()
        use.assertIsDisplayed().assertIsEnabled()
        check(use.fetchSemanticsNode().boundsInRoot==rect)
        check(runBlocking{repo.dao.findLoyaltyEventById(org,reward.id)}==reward)
        val diff=listOf(countChanges(a,b),countChanges(b,c),countChanges(a,c))
        note("reward cancelled unchanged=true stable=true delta="+diff.joinToString(","))
        check(exits==0 && diff[0]>0 && diff[1]>0 && diff[2]==0)
    }
}
