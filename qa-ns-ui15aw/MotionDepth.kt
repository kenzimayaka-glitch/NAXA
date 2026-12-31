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
            val p=a.getPixel(x,y);val q=b.getPixel(x,y)
            if(maxOf(kotlin.math.abs(android.graphics.Color.red(p)-android.graphics.Color.red(q)),
                kotlin.math.abs(android.graphics.Color.green(p)-android.graphics.Color.green(q)),
                kotlin.math.abs(android.graphics.Color.blue(p)-android.graphics.Color.blue(q)))>8) n++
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
        note("undo-samples="+listOf(a,b,c).map{android.graphics.Color.red(it.getPixel(1,1))}.joinToString(","))
        val diff=listOf(countChanges(a,b),countChanges(b,c),countChanges(a,c))
        note("reward cancelled unchanged=true stable=true delta="+diff.joinToString(","))
        check(exits==0 && diff[0]>0 && diff[1]>0 && diff[2]==0)
    }
    @Test fun arc(){
        var amount by mutableStateOf(1000L)
        show{TargetRing(amount,4000L)}
        val ring=node("goal-ring")
        ring.assertIsDisplayed()
        val bounds=ring.fetchSemanticsNode().boundsInRoot
        fun measure():Int{
            val b=ring.captureToImage().asAndroidBitmap()
            val r=b.width/2.0-7
            fun rgb(i:Int):Int{
                val a=Math.toRadians(i+.5)
                return b.getPixel((b.width/2+r*kotlin.math.sin(a)).toInt(),(b.height/2-r*kotlin.math.cos(a)).toInt())
            }
            fun red(deg:Int)=android.graphics.Color.red(rgb(deg))
            note("ring size="+b.width+" start-track="+red(5)+","+red(340))
            check(red(5)<126 && red(340)>126)
            return (0..359).count{red(it)<126}
        }
        val initial=measure()
        ui.mainClock.autoAdvance=false
        ui.runOnUiThread{amount=3000}
        fun sample(t:Long):Int{ui.mainClock.advanceTimeBy(t);return measure()}
        val onset=sample(32)
        val early=sample(96)
        val mid=sample(128)
        val late=sample(160)
        val full=sample(96)
        ui.runOnUiThread{amount=500}
        val down=sample(192)
        ui.runOnUiThread{amount=2000}
        val turn=sample(32)
        val recovered=sample(512)
        ui.mainClock.autoAdvance=true
        note("arc degrees="+listOf(initial,onset,early,mid,late,full,down,turn,recovered).joinToString(","))
        check(initial in 88..92 && full in 268..272 && recovered in 178..182)
        check(initial<=onset && onset<early && early<mid && mid<late && late<=full)
        check(down in 46 until full && turn in 46 until full && kotlin.math.abs(down-turn)<52)
        check(bounds==ring.fetchSemanticsNode().boundsInRoot)
    }

    @Test fun choice(){
        val repo=lab()
        val actor=actor("site_manager")
        show{ServicesCatalogContent(Modifier,repo,actor)}
        waitTag("catalogue-list")
        node("catalogue-list").performScrollToNode(hasText("Soin"))
        val row=ui.onNode(hasText("Soin") and hasClickAction())
        row.performScrollTo().assertIsDisplayed().assertIsNotSelected()
        val first=ui.onAllNodes(hasText("Coiffure") and hasClickAction())[0]
        first.assertIsSelected()
        val rect=row.fetchSemanticsNode().boundsInRoot
        fun image()=row.captureToImage().asAndroidBitmap()
        val a=image()
        ui.mainClock.autoAdvance=false
        row.performClick()
        ui.mainClock.advanceTimeBy(80)
        val b=image()
        ui.mainClock.advanceTimeBy(384)
        row.assertIsSelected()
        first.assertIsNotSelected()
        val c=image()
        first.performClick()
        ui.mainClock.advanceTimeBy(80)
        val d=image()
        ui.mainClock.advanceTimeBy(384)
        val e=image()
        ui.mainClock.autoAdvance=true
        note("choice-samples="+listOf(a,b,c,d,e).map{android.graphics.Color.red(it.getPixel(0,0))}.joinToString(","))
        val px=listOf(countChanges(a,b,48),countChanges(b,c,48),countChanges(c,d,48),countChanges(d,e,48),countChanges(e,a,48))
        note("choice radio changes-px="+px.joinToString(","))
        check(px.take(4).all{it>0}&&px.last()==0)
        check(row.fetchSemanticsNode().boundsInRoot==rect)
        row.assertIsNotSelected()
        first.assertIsSelected()
    }

    @Test fun dismiss(){
        show{ServiceMessageDraft(null,"fr")}
        node("service-draft").performClick()
        waitTag("service-preview")
        val button=node("service-cancel")
        button.assertIsDisplayed()
        val rect=button.fetchSemanticsNode().boundsInRoot
        if(android.os.Build.VERSION.SDK_INT==26){
            button.performTouchInput{down(center);advanceEventTime(144);this.cancel()}
            node("service-preview").assertIsDisplayed()
            check(rect==button.fetchSemanticsNode().boundsInRoot)
            button.performClick()
            node("service-preview").assertDoesNotExist()
            node("service-draft").assertIsDisplayed()
            note("cancel API26 semantic-only stable=true closed=1 open-intent=0")
            return
        }
        val before=button.captureToImage().asAndroidBitmap()
        button.performTouchInput{down(center);advanceEventTime(144)}
        ui.mainClock.advanceTimeBy(128)
        android.os.SystemClock.sleep(160)
        val pressed=button.captureToImage().asAndroidBitmap()
        val locked=rect==button.fetchSemanticsNode().boundsInRoot
        button.performTouchInput{this.cancel()}
        ui.mainClock.advanceTimeBy(480)
        android.os.SystemClock.sleep(400)
        node("service-preview").assertIsDisplayed()
        val after=button.captureToImage().asAndroidBitmap()
        val diff=listOf(countChanges(before,pressed),countChanges(pressed,after),countChanges(before,after))
        note("cancel pressed-px="+diff.joinToString(",")+" stable="+locked)
        check(locked && rect==button.fetchSemanticsNode().boundsInRoot)
        button.performClick()
        node("service-preview").assertDoesNotExist()
        node("service-draft").assertIsDisplayed()
        note("cancel closed=1 open-intent=0")
        check(diff[0]>0 && diff[1]>0 && diff[2]==0)
    }
}
