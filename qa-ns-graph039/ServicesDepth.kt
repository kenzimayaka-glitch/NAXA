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
    private fun chart(rtl:Boolean) {
        val visible=mutableStateOf(false)
        val model=listOf(PerformancePoint("03/2026",1000L,0,1000,null),PerformancePoint("04/2026",0,1000,-1000,null),PerformancePoint("05/2026",-500,0,-500,null))
        val config=android.content.res.Configuration(ui.activity.resources.configuration).apply{setLocale(if(rtl) Locale.forLanguageTag("ar") else Locale.ENGLISH)}
        ui.setContent {
            CompositionLocalProvider(LocalConfiguration provides config,LocalLayoutDirection provides if(rtl) LayoutDirection.Rtl else LayoutDirection.Ltr){
                NaxaServicesTheme(light=!rtl){
                    Surface(Modifier.fillMaxSize()){
                        Column(Modifier.fillMaxWidth()){
                            if(visible.value) RevenueTrend(model,true,!rtl)
                        }
                    }
                }
            }
        }
        ui.waitForIdle()
        ui.mainClock.autoAdvance=false
        ui.runOnUiThread{visible.value=true}
        val chart=ui.onNodeWithTag("revenue-chart")
        val period=ui.onNodeWithTag("revenue-period")
        fun frame(dt:Long):Pair<Int,Int>{
            ui.mainClock.advanceTimeBy(dt)
            val im=chart.captureToImage().asAndroidBitmap()
            fun depth(x:Int):Int {
                val at=if(rtl) im.width-1-x else x
                return (0 until im.height).count{im.getPixel(at,it)!=im.getPixel(1,it)}
            }
            return depth(im.width/6) to depth(5*im.width/6)
        }
        val a=frame(32)
        val b=frame(128)
        val c=frame(336)
        ui.mainClock.autoAdvance=true
        android.util.Log.i("NsDepth","revenue rtl="+rtl+" extents "+a+" "+b+" "+c)
        check(a.first<b.first && b.first<c.first && a.second<b.second && b.second<c.second)
        check(kotlin.math.abs(c.first-c.second*2)<10)
        period.assertTextContains("-500",substring=true)
        val prev=if(rtl)"الفترة السابقة" else "Previous period"
        val next=if(rtl)"الفترة التالية" else "Next period"
        fun act(label:String){
            val actions=period.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsActions.CustomActions]
            val action=actions.single{it.label==label}
            ui.runOnIdle{check(action.action())}
            ui.waitForIdle()
        }
        act(prev)
        period.assertTextContains("04/2026",substring=true)
        period.assertTextContains("0 FCFA",substring=true)
        chart.performTouchInput {
            click(androidx.compose.ui.geometry.Offset(if(rtl) size.width*0.84f else size.width*0.16f,center.y))
        }
        period.assertTextContains("03/2026",substring=true)
        period.assertTextContains("1000",substring=true)
        act(next)
        period.assertTextContains("04/2026",substring=true)
        android.util.Log.i("NsDepth","revenue RTL="+rtl+" touch and period actions PASS")
    }
    @Test fun rtl(){chart(true)}
    @Test fun ltr(){chart(false)}
}
