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
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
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

@RunWith(AndroidJUnit4::class)
class ServicesDepth {
    @get:Rule val ui=createAndroidComposeRule<ComponentActivity>()

    private fun chart(lang:String,stack:Boolean){
        val ar=lang=="ar"
        val conf=android.content.res.Configuration(ui.activity.resources.configuration).apply{
            setLocale(Locale.forLanguageTag(lang))
            fontScale=if(stack)2f else 1f
            screenWidthDp=if(stack)340 else 390
        }
        val local=workspaceContext(ui.activity,conf)
        val values=mutableStateOf(listOf(200L,300L,500L))
        var palette=listOf<Int>()
        ui.setContent {
            CompositionLocalProvider(LocalConfiguration provides conf,LocalContext provides local,
                LocalDensity provides androidx.compose.ui.unit.Density(LocalDensity.current.density,conf.fontScale),
                LocalLayoutDirection provides if(ar) LayoutDirection.Rtl else LayoutDirection.Ltr){
                NaxaServicesTheme(light=!ar){
                    val scheme=MaterialTheme.colorScheme
                    palette=listOf(scheme.secondary.toArgb(),scheme.tertiary.toArgb(),scheme.onSurfaceVariant.toArgb())
                    Surface(Modifier.fillMaxSize()){
                        Column(Modifier.verticalScroll(rememberScrollState())){
                            PaymentShares(values.value,lang=="en")
                        }
                    }
                }
            }
        }
        val key=if(stack)"shares-stack" else "shares-ring"
        fun plot()=ui.onNodeWithTag(key)
        fun channel(i:Int)=ui.onNodeWithTag("shares-channel-$i")
        ui.mainClock.advanceTimeBy(750)
        ui.waitForIdle()
        val bitmap=plot().performScrollTo().assertIsDisplayed().captureToImage().asAndroidBitmap()
        check(palette.distinct().size==3)
        val counts=IntArray(3)
        val n=if(stack)bitmap.width else 360
        for(i in 0 until n){
            val angle=Math.toRadians(i.toDouble()-90)
            val x=if(stack){if(ar)n-i-1 else i}else (bitmap.width*(0.5+80.0/188*kotlin.math.cos(angle))).toInt()
            val y=if(stack)bitmap.height/2 else (bitmap.height*(0.5+80.0/188*kotlin.math.sin(angle))).toInt()
            val k=palette.indexOf(bitmap.getPixel(x,y))
            if(k>=0)counts[k]++
            if(i==n/10)check(k==0)
            if(i==n*35/100)check(k==1)
            if(i==n*75/100)check(k==2)
        }
        android.util.Log.i("NsDepth","PASS sampling $lang $key n=$n bins="+counts.toList())
        for(i in 0..2){
            check(kotlin.math.abs(counts[i]-n*listOf(0.2,0.3,0.5)[i])<=4)
            channel(i).performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp).assertHasClickAction()
            val text=channel(i).fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }
            check(text.contains(values.value[i].toString()+" FCFA"))
            if(ar)check(text.contains("\u2066"+values.value[i]+" FCFA\u2069"))
        }
        channel(2).performSemanticsAction(SemanticsActions.OnClick)
        channel(2).assertIsSelected()
        ui.runOnIdle { values.value=listOf(100L,200L,300L) }
        channel(2).assertIsNotSelected()
        ui.runOnIdle { values.value=listOf(Long.MAX_VALUE,Long.MAX_VALUE,10L) }
        plot().assertDoesNotExist()
        channel(0).assertDoesNotExist()
        ui.runOnIdle { values.value=listOf(0L,0L,0L) }
        plot().assertDoesNotExist()
        val empty=when(lang){"ar"->"لا توجد مبيعات مسجّلة هذا الشهر";"en"->"No sales recorded this month";"ff"->"Alaa coodgol winndangol e lewru nduu";else->"Aucune vente enregistrée ce mois-ci"}
        ui.onNodeWithText(empty).performScrollTo().assertIsDisplayed()
        android.util.Log.i("NsDepth","PASS $lang channel semantics, reset on changed input, overflow and zero")
    }
    @Test fun ringFr()=chart("fr",false)
    @Test fun ringAr()=chart("ar",false)
    @Test fun stackAr()=chart("ar",true)
    @Test fun stackEn()=chart("en",true)
    @Test fun stackFf()=chart("ff",true)
}
