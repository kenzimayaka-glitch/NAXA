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
    private fun show(lang:String,large:Boolean=false,night:Boolean=false,body:@Composable ()->Unit){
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
                NaxaServicesTheme(light=!night){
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
    private fun alignment(lang:String,night:Boolean) {
        fun day(d:Int)=point(java.time.LocalDate.of(2026,12,28).plusDays(d.toLong()).toString(),60L*(d+1))
        var values by mutableStateOf((0..2).map(::day))
        show(lang,true,night){ DailySales(values,values.size,lang=="en") }
        val switch=ui.onNodeWithTag("sales-switch")
        switch.performClick()
        fun child(id:String)=ui.onNodeWithTag(id,useUnmergedTree=true)
        val now=child("daily-now")
        val earlier=child("daily-before")
        now.assertTextEquals(if(lang=="en")"12/30/2026 · 180 FCFA" else "30/12/2026 · 180 FCFA")
        earlier.assertTextEquals(if(lang=="en")"12/29/2026 · 120 FCFA" else "29/12/2026 · 120 FCFA")
        check(now.getUnclippedBoundsInRoot().bottom<=earlier.getUnclippedBoundsInRoot().top)
        val headings=(0..6).map { child("weekday-"+it).getUnclippedBoundsInRoot() }
        check(headings.map{it.bottom-it.top}.distinct().size==1)
        check(headings.zipWithNext().all{ (a,b) -> if(lang=="ar")a.left>=b.right else a.right<=b.left })
        check((28..30).map { child("day-2026-12-"+it).getUnclippedBoundsInRoot().top }.distinct().size==1)
        child("day-2026-12-29").performScrollTo().performClick()
        record()
        ui.runOnIdle{values=(0..5).map(::day)}
        child("day-2026-12-29").assertIsSelected()
        switch.performScrollTo().performClick()
        switch.performClick()
        child("day-2026-12-29").assertIsSelected()
        ui.runOnIdle{values=(3..5).map(::day)}
        child("day-2027-01-02").assertIsSelected()
    }
    @Test fun alignedFR()=alignment("fr",false)
    @Test fun alignedEN()=alignment("en",false)
    @Test fun alignedAR()=alignment("ar",true)
    @Test fun alignedFF()=alignment("ff",true)
    @Test fun lightAR()=alignment("ar",false)
    @Test fun lightFF()=alignment("ff",false)
    private fun goal(lang:String,night:Boolean){
        var actual by mutableStateOf(80L)
        var target by mutableStateOf(100L)
        show(lang,false,night){ TargetRing(actual,target) }
        val gauge=ui.onNodeWithTag("goal-ring",useUnmergedTree=true)
        val label=ui.onNodeWithTag("goal-center",useUnmergedTree=true)
        val box=gauge.getUnclippedBoundsInRoot()
        val center=label.getUnclippedBoundsInRoot()
        check(center.left>box.left && center.right<box.right && center.top>box.top && center.bottom<box.bottom)
        check(kotlin.math.abs((center.left+center.right-box.right-box.left).value)<2)
        check(kotlin.math.abs((center.top+center.bottom-box.top-box.bottom).value)<2)
        record()
        ui.runOnIdle{actual=Long.MAX_VALUE}
        label.assertDoesNotExist()
        gauge.assertIsDisplayed()
        ui.runOnIdle{target=0}
        gauge.assertDoesNotExist()
    }
    @Test fun goalFR()=goal("fr",false)
    @Test fun goalAR()=goal("ar",true)
    @Test fun goalEN()=goal("en",true)
    @Test fun goalFF()=goal("ff",false)
}
