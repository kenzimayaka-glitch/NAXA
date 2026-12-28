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
}
