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
                NaxaServicesTheme(light=lang!="ar" && lang!="ff"){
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
    private fun sectors(lang:String) {
        var data by mutableStateOf(listOf(10L,30L,0L))
        show(lang) { PaymentShares(data,lang=="en") }
        val toggle=ui.onNodeWithTag("shares-style")
        toggle.assertHeightIsAtLeast(48.dp).performClick()
        val pie=ui.onNodeWithTag("shares-pie")
        pie.performScrollTo()
        val img=pie.captureToImage().asAndroidBitmap()
        val a=img.getPixel(img.width*6/10,img.height*4/10)
        val b=img.getPixel(img.width*4/10,img.height*4/10)
        check(a!=b)
        val px=IntArray(img.width*img.height)
        img.getPixels(px,0,img.width,0,0,img.width,img.height)
        check(px.count{it==a}.toDouble()/px.count{it==b} in 0.31..0.36)
        pie.performTouchInput { click(androidx.compose.ui.geometry.Offset(width*.6f,height*.4f)) }
        ui.onNodeWithTag("shares-channel-0").assertIsSelected()
        ui.onNodeWithTag("shares-detail").assertTextContains("10 FCFA",substring=true)
        record()
        toggle.performScrollTo().performClick()
        ui.onNodeWithTag("shares-channel-0").assertIsSelected()
        toggle.performClick()
        ui.runOnIdle{data=listOf(0L,40L,0L)}
        ui.onNodeWithTag("shares-detail").assertTextContains("40 FCFA",substring=true)
        ui.onNodeWithTag("shares-channel-1").assertIsNotSelected()
        ui.runOnIdle{ data=listOf(Long.MAX_VALUE,1L,0L) }
        pie.assertDoesNotExist()
    }
    private fun spark(lang:String,up:String,flat:String,down:String) {
        val d1=point("2026-12-29",120)
        val d2=point("2026-12-30",180)
        var data by mutableStateOf(listOf(d1,d2))
        show(lang,true){DailySales(data,data.size,lang=="en")}
        ui.onNodeWithTag("sales-switch").performClick()
        val trend=ui.onNodeWithTag("daily-direction")
        trend.performScrollTo().assertTextContains(up,substring=true).assertTextContains("120 FCFA",substring=true)
        ui.onNodeWithTag("spark").performScrollTo()
        record()
        ui.runOnIdle{data=listOf(d1,point("2026-12-30",120))}
        trend.assertTextContains(flat,substring=true)
        ui.runOnIdle{data=listOf(d1,point("2026-12-30",0))}
        trend.assertTextContains(down,substring=true)
        ui.runOnIdle{data=listOf(point("2026-12-28",120),d2)}
        trend.assertDoesNotExist()
        ui.onNodeWithTag("spark").assertDoesNotExist()
    }
    @Test fun pieFR()=sectors("fr")
    @Test fun pieEN()=sectors("en")
    @Test fun pieAR()=sectors("ar")
    @Test fun pieFF()=sectors("ff")
    @Test fun dailyFR()=spark("fr","En hausse","Stable","En baisse")
    @Test fun dailyEN()=spark("en","Up","Stable","Down")
    @Test fun dailyAR()=spark("ar","ارتفاع","مستقر","انخفاض")
    @Test fun dailyFF()=spark("ff","Ɓeydi","Waylaaki","Ustii")
}
