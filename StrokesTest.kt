package cm.naxa.kiosko

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class StrokesTest {
    @get:Rule val compose=createAndroidComposeRule<ComponentActivity>()
    @Test fun brightLeft()=inspect(false)
    @Test fun darkRight()=inspect(true)
    private fun inspect(rtl:Boolean) {
        compose.mainClock.autoAdvance=false
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides if(rtl)LayoutDirection.Rtl else LayoutDirection.Ltr) {
                Column(Modifier.width(200.dp).background(if(rtl) Color.Black else Color.White)) {
                    for (moving in listOf(true,false)) {
                        Column(Modifier.fillMaxWidth().testTag(moving.toString()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                            LoadingStrokes(listOf(1f,.70f),14.dp,7.dp,(if(rtl)Color.White else Color.Black).copy(alpha=.1f),moving)
                        }
                    }
                }
            }
        }
        fun sample(moving:Boolean):Pair<Float,Float> {
            val node=compose.onNodeWithTag(moving.toString())
            node.assertHeightIsEqualTo(38.dp)
            val pixels=node.captureToImage().toPixelMap()
            val y=pixels.height*7/38
            fun value(x:Int):Float {
                val red=pixels[x,y].red
                return if(rtl)1f-red else red
            }
            return value(pixels.width/4) to value(pixels.width*3/4)
        }
        compose.mainClock.advanceTimeBy(336)
        val before=sample(true)
        val still=sample(false)
        assertEquals(still.first,still.second,.01f)
        compose.mainClock.advanceTimeBy(320)
        val after=sample(true)
        assertEquals(still,sample(false))
        val dir=if(rtl)-1 else 1
        assertTrue((before.first-before.second)*dir>.02f)
        assertTrue((after.second-after.first)*dir>.02f)
        compose.mainClock.advanceTimeBy(480)
        assertEquals(still,sample(true))
    }
}
