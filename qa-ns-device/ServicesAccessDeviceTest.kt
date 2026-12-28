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
      NaxaServicesTheme(light=route!="rotation"){
        if(route=="login") LoginScreen(busy,error,"fr",{_,_,_->busy=true;submitted=true},{route="recovery"},{},true,{})
        else Box(Modifier.fillMaxSize().safeDrawingPadding()){
            when(route){
                "rotation"->ChangePasswordScreen(busy,error){_:String,_:String,_:String->busy=true}
                "recovery"->RecoveryScreen(false,null,false,{_,_->},{route="login"})
                "discovery"->DiscoveryExit("fr","isolated",save={}){route="arrival"}
                else->Text("Destination de test")
            }
        }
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
 @Test fun inputAndBack(){
    edit("login-identifier").performTextInput("NS-TEST01")
    edit("login-password").performTextInput(java.util.UUID.randomUUID().toString().repeat(2))
    sample("editing",true)
    InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
    sample("firstBack",false)
    screen.onNodeWithTag("login-submit").performScrollTo().assertIsEnabled()
    edit("login-password")
    sample("beforeSubmit",true)
    edit("login-submit")
    sample("pending",false)
    screen.runOnIdle {check(submitted);busy=false;error="Refus de test"}
    screen.onNodeWithText("Refus de test").performScrollTo().assertIsDisplayed()
    sample("error",false)
    screen.runOnIdle {route="rotation";error=null}
    for(t in listOf("current","new","confirm")){
        edit("ns-password-"+t).performTextInput(if(t=="current")java.util.UUID.randomUUID().toString() else "Synthetic9")
        sample("rotation",true)
    }
    edit("ns-password-submit")
    sample("save",false)
    screen.runOnIdle {check(busy);route="discovery";busy=false}
    screen.onNodeWithText("Passer").performClick()
    screen.onNodeWithText("Destination de test").assertIsDisplayed()
    sample("success",false)
 }
 @Test fun activationAndRecovery(){
    edit("activation-open")
    edit("activation-code")
    sample("activation",true)
    InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
    sample("codeBack",false)
    screen.onNodeWithTag("activation-code").assertExists()
    screen.runOnIdle{route="recovery"}
    screen.onAllNodes(hasSetTextAction())[0].performScrollTo().performClick()
    sample("recovery",true)
 }
}
