package cm.naxa.naxaservices
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.*
import androidx.compose.ui.semantics.SemanticsProperties
import kotlinx.coroutines.CompletableDeferred
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[26,35],application=android.app.Application::class,qualifiers="fr-rFR-w360dp-h740dp")
class ServicesTourTest {
 @get:Rule val screen=createComposeRule()
 @Test fun compactLast()=checkEnd("fr",1f,4,"tour-next")
 @Test fun rtlZoomSkip()=checkEnd("ar",2f,0,"tour-skip")
 private fun checkEnd(tag:String,scale:Float,page:Int,action:String) {
    var saves=0
    var advances=0
    var done by mutableStateOf(false)
    val release=CompletableDeferred<Unit>()
    screen.setContent {
       CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density,scale),LocalLayoutDirection provides if(tag=="ar")LayoutDirection.Rtl else LayoutDirection.Ltr) {
          NaxaServicesTheme(light=tag=="fr"){
             if(done)androidx.compose.material3.Text("Arrived")
             else FirstUseTourContent(tag,page,{advances++}){
                saves++
                if(saves==1){release.await();error("synthetic failure")}
                done=true
             }
          }
       }
    }
    fun node(name:String)=screen.onNodeWithTag(name)
    node(action).performScrollTo().assertIsEnabled().assertHeightIsAtLeast(48.dp).performClick()
    node("tour-state").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
    for(name in listOf("tour-next","tour-skip"))node(name).assertIsNotEnabled()
    screen.runOnIdle { Assert.assertEquals(1,saves);release.complete(Unit) }
    screen.waitForIdle()
    node("tour-state").performScrollTo().assertIsDisplayed().assertTextContains(if(tag=="fr") "Enregistrement impossible" else "تعذّر الحفظ",substring=true)
    node(action).performScrollTo().assertIsEnabled().performClick()
    screen.onNodeWithText("Arrived").assertIsDisplayed()
    screen.runOnIdle{ Assert.assertEquals(2,saves);Assert.assertEquals(0,advances) }
 }
}
