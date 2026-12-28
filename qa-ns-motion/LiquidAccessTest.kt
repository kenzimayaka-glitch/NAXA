package cm.naxa.naxaservices

import cm.naxa.naxaservices.auth.*
import cm.naxa.naxaservices.data.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.*
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[26,35],application=android.app.Application::class,qualifiers="fr-rFR-w360dp-h740dp")
class LiquidAccessTest {
 @get:Rule val screen=createComposeRule()
 @Test fun stillAnimatesByDefault() {
    var recovery by mutableStateOf(false)
    lateinit var view:android.view.View
    var submitted=false
    val sdk=android.os.Build.VERSION.SDK_INT
    val app=org.robolectric.RuntimeEnvironment.getApplication()
    check(android.animation.ValueAnimator.areAnimatorsEnabled())
    check(!checkNotNull(app.getSystemService(android.view.accessibility.AccessibilityManager::class.java)).isTouchExplorationEnabled)
    screen.setContent {
        view=androidx.compose.ui.platform.LocalView.current
        NaxaServicesTheme(light=sdk==26) {
            LoginScreen(false,null,"fr",{id,pw,_->submitted=id=="NS-000001"&&pw.length==10},
              {recovery=true},{},sdk==26,{},recovering=recovery,onRecoveryBack={recovery=false})
        }
    }
    fun node(tag:String)=screen.onNodeWithTag(tag)
    node("login-identifier").performTextInput("NS-000001")
    node("login-password").performTextInput("x".repeat(10))
    node("access-stay").performClick()
    node("services-accessibility").assertIsDisplayed()
    node("access-language").assertIsDisplayed()
    node("services-brand").assertIsDisplayed()
    node("access-language").performClick()
    node("locale-fr").assertIsSelected()
    node("locale-ar").assertHasClickAction()
    node("locale-ff").assertHasClickAction()
    node("locale-en").assertHasClickAction()
    node("locale-fr").performClick()
    screen.waitForIdle()
    val header=node("access-header").fetchSemanticsNode().boundsInRoot
    val panel=node("access-panel").fetchSemanticsNode().boundsInRoot
    screen.mainClock.advanceTimeBy(800)
    screen.waitForIdle()
    screen.mainClock.autoAdvance=false
    var baseline:android.graphics.Bitmap?=null
    fun capture(name:String) {
        screen.waitForIdle()
        Assert.assertEquals(header,node("access-header").fetchSemanticsNode().boundsInRoot)
        Assert.assertEquals(panel,node("access-panel").fetchSemanticsNode().boundsInRoot)
        screen.runOnIdle {
            val frame=android.graphics.Bitmap.createBitmap(view.width,view.height,android.graphics.Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(frame))
            java.io.File(System.getenv("RUNNER_TEMP"),"access-"+sdk+"-"+name+".png").outputStream().use {
                check(frame.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))
            }
            val fixed=android.graphics.Bitmap.createBitmap(frame,0,0,frame.width,panel.top.toInt())
            if(baseline==null)baseline=fixed else Assert.assertTrue("fixed "+name,baseline!!.sameAs(fixed))
        }
    }
    fun morph(tag:String,name:String){
        val button=node(tag).assertIsDisplayed()
        if(name=="1") button.performClick()
        else button.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        screen.runOnIdle { Assert.assertEquals("recovery route "+name,name=="1",recovery) }
        screen.mainClock.advanceTimeBy(96)
        capture(name+"a")
        node("access-wave").assertExists()
        screen.mainClock.advanceTimeBy(176)
        capture(name+"b")
        screen.mainClock.advanceTimeBy(300)
        node("access-wave").assertDoesNotExist()
        capture(name+"c")
    }
    capture("0")
    morph("access-recover","1")
    node("login-submit").assertDoesNotExist()
    morph("recovery-back-to-login","2")
    node("access-stay").assertIsOn()
    morph("activation-open","3")
    node("activation-code").assertExists()
    screen.mainClock.autoAdvance=true
    node("activation-back").performScrollTo().performClick()
    screen.mainClock.advanceTimeBy(700)
    screen.waitForIdle()
    node("login-password").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
    node("login-submit").performScrollTo().performClick()
    screen.runOnIdle { Assert.assertTrue(submitted) }
    node("access-recover").performScrollTo().performClick()
    screen.mainClock.advanceTimeBy(700)
    node("recovery-back-to-login").assertIsDisplayed().performTouchInput {
        advanceEventTime(800)
        click()
    }
    screen.mainClock.advanceTimeBy(700)
    node("login-password").assertIsDisplayed()
    screen.runOnIdle { Assert.assertFalse(recovery) }
 }
}
