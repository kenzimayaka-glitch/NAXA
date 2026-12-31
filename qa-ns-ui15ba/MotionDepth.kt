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
    @Test fun arc(){
        var amount by mutableStateOf(1000L)
        show{TargetRing(amount,4000L)}
        val ring=node("goal-ring")
        ring.assertIsDisplayed()
        val bounds=ring.fetchSemanticsNode().boundsInRoot
        fun measure():Int{
            val b=ring.captureToImage().asAndroidBitmap()
            val r=b.width/2.0-3.5
            fun rgb(i:Int):Int{
                val a=Math.toRadians(i+.5)
                return b.getPixel((b.width/2+r*kotlin.math.sin(a)).toInt(),(b.height/2-r*kotlin.math.cos(a)).toInt())
            }
            fun red(deg:Int)=android.graphics.Color.red(rgb(deg))
            note("ring size="+b.width+" start-track="+red(5)+","+red(340))
            val ink=(3..33).map{red(it)}.sorted()[15]
            val track=(318..348).map{red(it)}.sorted()[15]
            check(track-ink>70 && ink<100 && track>185)
            val cutoff=(ink+track)/2
            // Per-frame calibration on two sectors whose states are invariant throughout.
            val count=(0..359).count{red(it)<cutoff}
            val chroma=(0..359).count{android.graphics.Color.blue(rgb(it))-red(it)>50}
            note("arc sectors="+ink+","+track+" deg="+count+" chroma="+chroma)
            return count
        }
        ui.waitForIdle()
        android.os.SystemClock.sleep(460)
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

}
