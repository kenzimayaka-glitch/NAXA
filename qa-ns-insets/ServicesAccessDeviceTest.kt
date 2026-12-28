package cm.naxa.naxaservices
import android.view.inputmethod.InputMethodManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ServicesAccessDeviceTest {
 @get:Rule val screen=createAndroidComposeRule<ComponentActivity>()
 lateinit var view:android.view.View
 var route by mutableStateOf("login")
 var busy by mutableStateOf(false)
 var error by mutableStateOf<String?>(null)
 var submitted=false
 @Before fun setup(){
    screen.activityRule.scenario.onActivity{
        it.enableEdgeToEdge()
        it.window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
    }
    screen.setContent{
      view=LocalView.current
      NaxaServicesTheme(light=true){
         LoginScreen(busy,error,"fr",{_,_,_->busy=true;submitted=true},{route="recovery"},{},true,{},
             recovering=route=="recovery",onRecoveryBack={route="login"})
      }
    }
 }
 fun sample(label:String,expected:Boolean){
    var ok=false
    screen.waitUntil(7500){
        screen.activityRule.scenario.onActivity {
            val w=ViewCompat.getRootWindowInsets(view)
            val pixels=w?.getInsets(WindowInsetsCompat.Type.ime())?.bottom?:0
            val active=it.getSystemService(InputMethodManager::class.java).isActive(view)
            val editor=view.onCheckIsTextEditor()
            val visible=w?.isVisible(WindowInsetsCompat.Type.ime())==true
            ok=if(expected) visible&&editor&&active&&pixels>0 else !visible&&pixels==0
            if(ok)android.util.Log.i("ServicesFixture","phase=$label route=$route focus="+view.hasFocus()+" editor=$editor active=$active ime=$visible bottom=$pixels")
        }
        ok
    }
 }
 fun edit(tag:String)=screen.onNodeWithTag(tag).performScrollTo().performClick()
 fun back(){
    InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
    screen.waitForIdle()
 }
 @Test fun transferBetweenForms(){
    edit("login-identifier").performTextInput("NS-ABCDEF012345")
    edit("login-password").performTextInput(java.util.UUID.randomUUID().toString().repeat(2))
    sample("password",true)
    back()
    sample("maskedBack",false)
    edit("access-recover")
    screen.onNodeWithTag("recovery-back-to-login").assertIsDisplayed()
    screen.onAllNodes(hasSetTextAction())[0].performScrollTo().performClick()
    sample("recovery",true)
    back()
    sample("recoveryBack",false)
    screen.onNodeWithTag("recovery-back-to-login").assertIsDisplayed()
    back()
    screen.onNodeWithTag("login-submit").performScrollTo().assertIsEnabled()
    edit("activation-open")
    edit("activation-code").performTextInput("١٢")
    sample("code",true)
    back()
    sample("codeBack",false)
    screen.onNodeWithTag("activation-code").assertExists()
    back()
    screen.onNodeWithTag("login-submit").performScrollTo().assertIsEnabled()
    sample("returned",false)
 }
 @Test fun documentsAndRetry(){
    edit("login-identifier").performTextInput("NS-ABCDEF012345")
    edit("login-password").performTextInput(java.util.UUID.randomUUID().toString())
    sample("editing",true)
    back()
    sample("beforeDocs",false)
    for(i in 0..1){
       edit("access-doc-"+i)
       screen.onNodeWithTag("access-document").assertIsDisplayed()
       screen.onNodeWithTag("access-doc-close").performClick()
       screen.onNodeWithTag("login-submit").performScrollTo().assertIsEnabled()
    }
    edit("login-password")
    sample("again",true)
    edit("login-submit")
    sample("pending",false)
    screen.runOnIdle {check(submitted);busy=false;error="Refus de test"}
    screen.onNodeWithText("Refus de test").performScrollTo().assertIsDisplayed()
    edit("login-password").performTextInput("z")
    sample("afterRefusal",true)
    back()
    sample("finalBack",false)
    screen.onNodeWithTag("login-submit").performScrollTo().assertIsEnabled()
 }
}
