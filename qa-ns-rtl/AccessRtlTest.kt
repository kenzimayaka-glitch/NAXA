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
class AccessRtlTest {
 @get:Rule val screen=createComposeRule()
 @Test fun activationArabicLarge(){
    val generated=java.security.SecureRandom().nextInt(100000).toString().padStart(6,'0')
    val api=AuthApi(org.robolectric.RuntimeEnvironment.getApplication())
    var calls=0
    val tag="ar"
    val scale=2f
    lateinit var view:android.view.View
    screen.setContent {
        val ctx=androidx.compose.ui.platform.LocalContext.current
        val cfg=remember { android.content.res.Configuration(ctx.resources.configuration).apply{setLocale(java.util.Locale.forLanguageTag(tag))} }
        val local=remember {ctx.createConfigurationContext(cfg)}
        view=androidx.compose.ui.platform.LocalView.current
        CompositionLocalProvider(androidx.compose.ui.platform.LocalContext provides local,
            androidx.compose.ui.platform.LocalConfiguration provides cfg,
            androidx.compose.ui.platform.LocalLayoutDirection provides if(tag=="ar") LayoutDirection.Rtl else LayoutDirection.Ltr,
            LocalDensity provides Density(LocalDensity.current.density,scale)) {

        NaxaServicesTheme(light=true){
            LoginScreen(false,null,tag,{_,_,_->error("unexpected login")},{},{},true,{}) {id,code,personal,alias->
                val payload=api.servicesActivationPayload(id,code,personal,alias)
                check(payload.length()==6 && payload.getString("app_code")=="naxa-services")
                check(payload.getString("action")=="activate_promoter" && payload.getString("identifier")==id)
                check(payload.get("activation_code") is String && payload.getString("activation_code")==generated && generated.first()=='0')
                check(payload.getString("personal_login")==alias && payload.getString("new_password")==personal)
                calls++
                check(alias=="amina.douala" && id=="NS-ABCDEF012345" && code==generated && personal=="Sample8x")
            }
        }
    }
    }
    fun node(tag:String)=screen.onNodeWithTag(tag)
    node("services-accessibility").assertIsDisplayed().assertWidthIsAtLeast(48.dp)
    node("login-theme-toggle").assertIsDisplayed().assertWidthIsAtLeast(48.dp)
    node("access-language").assertIsDisplayed().performClick()
    node("locale-ar").assertIsSelected().performClick()
    node("access-account").performScrollTo().assertTextContains("هل تحتاج إلى حساب؟")
    node("login-identifier").performScrollTo().performTextInput("ns-abcdef012345")
    screen.onNodeWithTag("activation-open").performScrollTo().performClick()
    screen.onNodeWithTag("login-password").assertDoesNotExist()
    node("personal-login").performScrollTo()
    screen.runOnIdle {
        val bitmap=android.graphics.Bitmap.createBitmap(view.width,view.height,android.graphics.Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        java.io.File(System.getenv("RUNNER_TEMP"),"access-ar-200-"+android.os.Build.VERSION.SDK_INT+".png").outputStream().use {
            check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))
        }
    }
    screen.onNodeWithTag("personal-login").performScrollTo().performTextInput("amina.douala")
    screen.onNodeWithTag("activation-code").performScrollTo().assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password)).performTextInput(generated)
    screen.onNodeWithTag("activation-personal").performScrollTo().performTextInput("Sample8x")
    screen.onNodeWithTag("activation-submit").performScrollTo().performClick()
    screen.runOnIdle { Assert.assertEquals(0,calls) }
    screen.onNodeWithTag("activation-confirm").performScrollTo().performTextInput("Sample8x")
    screen.onNodeWithTag("activation-submit").performScrollTo().performClick()
    screen.runOnIdle { Assert.assertEquals(1,calls) }
    screen.onNodeWithTag("activation-code").assertDoesNotExist()
    screen.onNodeWithTag("login-password").assertExists()
 }

 @Test fun stillAnimatesByDefault(){
    var mode by mutableStateOf(0)
    screen.setContent { NaxaServicesTheme(light=true) { LiquidAccess(mode){ androidx.compose.material3.Text("panel-"+it) } } }
    screen.waitForIdle()
    screen.mainClock.autoAdvance=false
    screen.runOnIdle { mode=1 }
    screen.mainClock.advanceTimeBy(96)
    screen.onNodeWithTag("access-wave").assertExists()
    screen.mainClock.advanceTimeBy(480)
    screen.onNodeWithTag("access-wave").assertDoesNotExist()
    screen.onNodeWithText("panel-1").assertExists()
    screen.mainClock.autoAdvance=true
 }
 @Test fun exploration()=instant(true)
 @Test fun animationsOff()=instant(false)
 private fun instant(exploring:Boolean){
    val app=org.robolectric.RuntimeEnvironment.getApplication()
    val manager=checkNotNull(app.getSystemService(android.view.accessibility.AccessibilityManager::class.java))
    val shadow=org.robolectric.Shadows.shadowOf(manager)
    val scale=android.animation.ValueAnimator::class.java.getDeclaredMethod("setDurationScale",java.lang.Float.TYPE).apply {isAccessible=true}
    val previous=manager.isTouchExplorationEnabled
    try {
        if(exploring) shadow.setTouchExplorationEnabled(true) else scale.invoke(null,0f)
        if(exploring) check(manager.isTouchExplorationEnabled) else check(!android.animation.ValueAnimator.areAnimatorsEnabled())
        var recovery by mutableStateOf(false)
        screen.setContent {
            NaxaServicesTheme(light=false) {
                LoginScreen(false,null,"fr",{_,_,_->},{recovery=true},{},false,{},recovering=recovery,onRecoveryBack={recovery=false})
            }
        }
        screen.waitForIdle()
    screen.mainClock.autoAdvance=false
        for(tag in listOf("access-recover","recovery-back-to-login","activation-open")){
            screen.onNodeWithTag(tag).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            screen.runOnIdle { check(recovery==(tag=="access-recover")) }
            screen.mainClock.advanceTimeBy(80)
            screen.waitForIdle()
            screen.onNodeWithTag("access-wave").assertDoesNotExist()
            screen.onNodeWithTag(when(tag){"access-recover"->"recovery-back-to-login";"activation-open"->"activation-code";else->"login-password"}).assertExists()
        }
    } finally {
        screen.mainClock.autoAdvance=true
        if(exploring)shadow.setTouchExplorationEnabled(previous) else scale.invoke(null,1f)
    }
 }
}
