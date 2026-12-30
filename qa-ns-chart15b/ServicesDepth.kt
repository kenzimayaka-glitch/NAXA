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
class ServicesDepth {
    @get:Rule val ui=createAndroidComposeRule<ComponentActivity>()
    private fun show(lang:String,large:Boolean=false,body:@Composable ()->Unit){
        val config=android.content.res.Configuration(ui.activity.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(lang))
            screenWidthDp=if(large)320 else 360
            fontScale=if(large)2f else 1f
        }
        val local=workspaceContext(ui.activity,config)
        ui.setContent {
            CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides local,
                LocalDensity provides androidx.compose.ui.unit.Density(LocalDensity.current.density,config.fontScale),
                LocalLayoutDirection provides if(lang=="ar")LayoutDirection.Rtl else LayoutDirection.Ltr){
                NaxaServicesTheme(light=lang!="ar"){
                    Surface { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(8.dp)){body()} }
                }
            }
        }
    }
    private fun record(){
        val image=ui.onRoot().captureToImage().asAndroidBitmap()
        File(ui.activity.filesDir,"panel.png").outputStream().use { check(image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)) }
    }
    private fun point(day:String,x:Long)=PerformancePoint(day,x,0L,x,null)
    private fun curve(lang:String){
        var series by mutableStateOf(listOf(point("2024-02-28",50),point("2024-03-01",50),point("2024-03-02",100)))
        check(!hasPreviousSaleDay(series,3,"2024-02-28"))
        check(!hasPreviousSaleDay(series,3,"2024-03-01"))
        check(hasPreviousSaleDay(series,3,"2024-03-02"))
        check(hasPreviousSaleDay(series,4,"2024-02-28"))
        show(lang,true){RevenueTrend(series,false,lang=="en")}
        val chart=ui.onNodeWithTag("revenue-chart")
        // The tag follows padding(vertical=10.dp) in the modifier chain.
        chart.assertHeightIsEqualTo(76.dp)
        val bounds=chart.getUnclippedBoundsInRoot()
        val before=ui.onNodeWithTag("revenue-period").getUnclippedBoundsInRoot()
        val after=ui.onNodeWithText("2024-02-28").getUnclippedBoundsInRoot()
        check(bounds.top-before.bottom==10.dp && after.top-bounds.bottom==10.dp)
        check(after.top-before.bottom==96.dp)
        val rtl=lang=="ar"
        fun snap()=chart.captureToImage().asAndroidBitmap()
        val gap=snap()
        val x=if(rtl)gap.width*2/3 else gap.width/3
        chart.performTouchInput {click(androidx.compose.ui.geometry.Offset(width*(if(rtl).84f else .16f),height*.5f))}
        ui.onNodeWithTag("revenue-period").assertTextContains("2024-02-28",substring=true)
        ui.runOnIdle{series=listOf(point("2024-02-29",50),point("2024-03-01",50),point("2024-03-02",100))}
        ui.onNodeWithTag("revenue-period").assertTextContains("2024-03-02",substring=true)
        val full=snap()
        check((0 until gap.height).count {gap.getPixel(x,it)!=full.getPixel(x,it)}>2)
        record()
    }
    @Test fun gapEN()=curve("en")
    @Test fun gapAR()=curve("ar")
    private fun calendar(lang:String){
        val p=(0..13).map {point(java.time.LocalDate.of(2024,2,19).plusDays(it.toLong()).toString(),if(it==9)0L else 180L)}
        show(lang,true){DailySales(p,5,lang=="en")}
        val switch=ui.onNodeWithTag("sales-switch")
        switch.assertHeightIsAtLeast(48.dp).performClick()
        fun day(date:String)=ui.onNodeWithTag("day-"+date).performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
        val label=ui.onNodeWithTag("sales-day")
        day("2024-02-27")
        label.assertTextContains(when(lang){"ar"->"لا توجد بيانات";"ff"->"Alaa humpito";else->"No data"},substring=true)
        day("2024-02-28")
        label.assertTextContains("0 FCFA",substring=true)
        day("2024-02-29")
        label.assertTextContains("180 FCFA",substring=true)
        label.assertTextContains("2024-02-29",substring=true)
        record()
        switch.performScrollTo().performClick()
        ui.onNodeWithTag("revenue-chart").assertExists()
    }
    @Test fun leapAR()=calendar("ar")
    @Test fun leapEN()=calendar("en")
    @Test fun leapFF()=calendar("ff")
    private fun shares(lang:String,stack:Boolean){
        var values by mutableStateOf(listOf(1L,0L,3L))
        show(lang,stack){PaymentShares(values,lang=="en")}
        val chart=ui.onNodeWithTag(if(stack)"shares-stack" else "shares-ring")
        val first=ui.onNodeWithTag("shares-channel-0")
        val other=ui.onNodeWithTag("shares-channel-2")
        ui.onNodeWithTag("shares-channel-1").assertDoesNotExist()
        first.performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
        first.assertIsSelected()
        if(!stack){
            chart.performTouchInput { click(androidx.compose.ui.geometry.Offset(width*.12f,height*.12f)) }
            first.assertIsSelected()
            chart.performTouchInput { click(androidx.compose.ui.geometry.Offset(width*.085f,height*.5f)) }
            other.assertIsSelected()
        }else{
            val img=chart.captureToImage().asAndroidBitmap()
            val y=img.height/3
            val c=img.getPixel(if(lang=="ar")img.width-2 else 1,y)
            val width=(0 until img.width).count{img.getPixel(it,y)==c}
            check(width.toDouble()/img.width in 0.24..0.26)
        }
        record()
        ui.runOnIdle{values=listOf(0L,0L,4L)}
        other.assertIsNotSelected()
        first.assertDoesNotExist()
        other.performScrollTo().performClick().assertIsSelected()
    }
    @Test fun ringFR()=shares("fr",false)
    @Test fun ringAR()=shares("ar",false)
    @Test fun stackAR()=shares("ar",true)
    @Test fun stackEN()=shares("en",true)
}
