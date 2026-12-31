package cm.naxa.naxaservices

import org.json.JSONObject
import org.json.JSONArray
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.unit.dp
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
class ChartsDepth {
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
    @Test fun bars(){
        val data=listOf("2026-09" to 1200L,"2026-10" to -300L,"2026-11" to 0L,"2026-12" to 2740L).map{(s,t)-> PerformancePoint(s,t,0L,t,null) }
        show { Column(Modifier.fillMaxWidth()){ RevenueTrend(data,true,lang=="en") } }
        check(!android.animation.ValueAnimator.areAnimatorsEnabled())
        val value=node("revenue-period")
        val chart=node("revenue-chart")
        val bounds=chart.getUnclippedBoundsInRoot()
        fun point(i:Int){
            value.assertTextContains(data[i].label,substring=true)
            value.assertTextContains(data[i].actualXaf.toString()+" FCFA",substring=true)
            check(value.fetchSemanticsNode().config[SemanticsProperties.LiveRegion]==LiveRegionMode.Polite)
            check(chart.getUnclippedBoundsInRoot()==bounds)
        }
        point(3)
        snap("start")
        chart.performTouchInput { click(androidx.compose.ui.geometry.Offset(width*(if(lang=="ar").625f else .375f),height*.5f)) }
        point(1)
        snap("during")
        val actions=value.fetchSemanticsNode().config[SemanticsActions.CustomActions]
        check(actions.size==2)
        check(ui.runOnIdle{ actions.last().action() })
        point(2)
        snap("finish")
    }
    @Test fun path(){
        val labels=if(lang=="ar")listOf("استلام","قيد التنفيذ","جاهز") else listOf("Dépôt","En cours","Prêt")
        val steps=labels.indices.map{i->ServiceStep("step"+i,1798720800000L+i*60000L,if(i==0)"" else (i-1).toString(),i.toString(),"")}
        var rows by mutableStateOf(listOf(steps[1],steps[0]))
        show { Column(Modifier.fillMaxWidth()){ ServiceHistory(rows){labels[it.toInt()]} } }
        fun spot(i:Int)=ui.onNodeWithText(labels[i],substring=true,useUnmergedTree=true)
        val top=ui.onAllNodesWithText(labels[0],true,false,true).onFirst()
        val y=top.fetchSemanticsNode().positionInRoot.y
        check(y<spot(1).fetchSemanticsNode().positionInRoot.y)
        spot(2).assertDoesNotExist()
        snap("start")
        ui.mainClock.autoAdvance=false
        try{
            rows=listOf(steps[2],steps[0],steps[1])
            ui.mainClock.advanceTimeBy(96)
            val mid=snap("during")
            ui.mainClock.advanceTimeBy(352)
            val final=snap("finish")
            check(!mid.sameAs(final))
            check(y==top.fetchSemanticsNode().positionInRoot.y)
            val middle=ui.onAllNodesWithText(labels[1],true,false,true).onFirst()
            check(middle.fetchSemanticsNode().positionInRoot.y<spot(2).assertIsDisplayed().fetchSemanticsNode().positionInRoot.y)
        } finally {ui.mainClock.autoAdvance=true}
    }
}