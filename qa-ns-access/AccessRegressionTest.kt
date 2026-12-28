package cm.naxa.naxaservices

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
@Config(sdk=[35],application=android.app.Application::class,qualifiers="w360dp-h740dp")
class AccessRegressionTest {
 @get:Rule val screen=createComposeRule()
 @Test fun pendingAndRefusal(){
    var busy by mutableStateOf(false)
    var message by mutableStateOf<String?>(null)
    var submitted=""
    screen.setContent {
        NaxaServicesTheme(light=true){
            LoginScreen(busy,message,"fr",{_,value,_->submitted=value;busy=true},{},{},true,{})
        }
    }
    val pass=screen.onNodeWithTag("login-password")
    val submit=screen.onNodeWithTag("login-submit")
    screen.onNodeWithTag("login-identifier").performScrollTo().performTextInput("ns-test01")
    pass.performScrollTo().performTextInput("sample1")
    submit.performScrollTo().performClick()
    screen.runOnIdle { Assert.assertEquals("sample1",submitted) }
    submit.assertIsNotEnabled()
    screen.runOnIdle { busy=false;message="Refus test" }
    screen.onNodeWithText("Refus test").performScrollTo().assertIsDisplayed()
    pass.performScrollTo().performTextInput("x")
    submit.performScrollTo().performClick()
    screen.runOnIdle { Assert.assertEquals("sample1x",submitted) }
 }
 @Test fun oneTimeSecretHiddenByDefault(){
    screen.setContent { NaxaServicesTheme(light=false){ Column { TemporaryCredential("ephemeral") } } }
    val reveal=screen.onNode(hasClickAction())
    screen.onNodeWithText("ephemeral").assertDoesNotExist()
    reveal.performClick()
    screen.onNodeWithText("ephemeral").assertIsDisplayed()
    reveal.performClick()
    screen.onNodeWithText("ephemeral").assertDoesNotExist()
 }
 @Test fun largeTextAndLanguage(){
    screen.setContent {
        val density=LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density,1.3f)){
            NaxaServicesTheme(light=false){ Box(Modifier.width(320.dp).height(580.dp)) {
                LoginScreen(false,null,"fr",{_,_,_->},{},{},false,{})
            } }
        }
    }
    for(tag in listOf("login-theme-toggle","locale-fr","locale-en","locale-ff","login-identifier","login-password","login-submit"))
        screen.onNodeWithTag(tag).performScrollTo().assertIsDisplayed()
    screen.onNodeWithTag("locale-fr").assertIsSelected()
    screen.onNodeWithTag("locale-ff").assertContentDescriptionContains("Fulfulde")
 }
 @Test fun rotationAndMask(){
    screen.setContent { NaxaServicesTheme(light=true){ChangePasswordScreen(false,null){_,_->}} }
    for(tag in listOf("current","new","confirm")){
        val field=screen.onNodeWithTag("ns-password-"+tag)
        field.performScrollTo().assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
        field.performTextInput("Demo8")
        fun rendered()=field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        Assert.assertEquals("•••••",rendered())
        val button=screen.onNode(hasAnyAncestor(hasTestTag("ns-password-"+tag)) and hasClickAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription),useUnmergedTree=true)
        button.performClick()
        Assert.assertEquals("Demo8",rendered())
        button.performClick()
        Assert.assertEquals("•••••",rendered())
        field.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
    }
 }

 @Test fun accountDraftOnly(){
    for(tag in listOf("fr","en","ar","ff-CM")){
        val uri=servicesAccountUri(tag)
        Assert.assertEquals("https",uri.scheme)
        Assert.assertEquals("wa.me",uri.host)
        Assert.assertEquals("/237681972237",uri.path)
        Assert.assertEquals(setOf("text"),uri.queryParameterNames)
        Assert.assertTrue(uri.getQueryParameter("text")!!.contains("NAXA Services"))
    }
 }
 @Test fun readerIdentityAndIntent(){
    Assert.assertTrue(talkBackComponent("com.google.android.marvin.talkback","com.google.android.marvin.talkback.TalkBackService"))
    Assert.assertFalse(talkBackComponent("other","x.TalkBackService"))
    Assert.assertFalse(talkBackComponent("com.google.android.marvin.talkback","x.OtherService"))
    val intent=talkBackSettings()
    Assert.assertEquals(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS,intent.action)
    Assert.assertNull(intent.extras)
    Assert.assertNull(intent.data)
 }
 @Test fun recoveryReader(){
    screen.setContent { NaxaServicesTheme(light=false){ RecoveryScreen(false,null,false,{_,_->},{}) } }
    screen.onNodeWithTag("services-accessibility").performScrollTo().performClick()
    screen.onNodeWithTag("reader-status").assertIsDisplayed()
    screen.onNodeWithTag("reader-close").performScrollTo().performClick()
    screen.onNodeWithTag("reader-status").assertDoesNotExist()
 }
 @Test fun dayFrench()=render("fr",true,1f,"Besoin d’un compte ?")
 @Test fun nightEnglish()=render("en",false,1f,"Need an account?")
 @Test fun dayArabic()=render("ar",true,1f,"هل تحتاج إلى حساب؟")
 @Test fun nightArabicLarge()=render("ar",false,2f,"هل تحتاج إلى حساب؟")
 private fun render(tag:String,light:Boolean,scale:Float,label:String){
    var forgot=false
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
            NaxaServicesTheme(light=light){
                LoginScreen(false,null,tag,{_,_,_->},{forgot=true},{},light,{})
            }
        }
    }
    screen.onNodeWithTag("locale-"+tag).assertIsSelected()
    screen.onNodeWithTag("access-account").assertTextContains(label).assertHasClickAction()
    screen.onNodeWithTag("login-theme-toggle").assertIsDisplayed()
    screen.onNodeWithTag("business-photo-backdrop").assertIsDisplayed()
    screen.onNodeWithTag("services-brand").assertIsDisplayed().assertContentDescriptionEquals("NAXA Services")
    screen.waitForIdle()
    screen.runOnIdle {
        val bitmap=android.graphics.Bitmap.createBitmap(view.width,view.height,android.graphics.Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        val output=java.io.File(System.getenv("RUNNER_TEMP"),"access-"+tag+"-"+light+".png")
        output.outputStream().use { check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)) }
    }
    val access=screen.onNodeWithTag("services-accessibility").performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    access.performClick()
    screen.onNodeWithTag("reader-status").performScrollTo().assertIsDisplayed().assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
    screen.onNodeWithTag("reader-settings").performScrollTo().assertIsDisplayed().assertHasClickAction().assertHeightIsAtLeast(48.dp)
    screen.onNodeWithTag("reader-close").performScrollTo().performClick()
    screen.onNodeWithTag("access-account").performScrollTo().assertIsDisplayed()
    val recover=screen.onNodeWithTag("access-recover").performScrollTo().assertIsDisplayed()
    val a=screen.onNodeWithTag("access-stay").fetchSemanticsNode().boundsInRoot
    val b=recover.fetchSemanticsNode().boundsInRoot
    if(scale==1f){
        Assert.assertTrue(if(tag=="ar") b.right<=a.left else a.right<=b.left)
        Assert.assertTrue(a.top<b.bottom && b.top<a.bottom)
    }
    recover.performClick()
    screen.runOnIdle { Assert.assertTrue(forgot) }
 }
}
