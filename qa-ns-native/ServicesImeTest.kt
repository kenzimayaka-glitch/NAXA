package cm.naxa.naxaservices

import android.graphics.Rect
import android.os.SystemClock
import android.view.KeyEvent
import android.view.accessibility.AccessibilityWindowInfo
import android.view.accessibility.AccessibilityManager
import android.view.inputmethod.InputMethodManager
import android.accessibilityservice.AccessibilityServiceInfo
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ServicesImeTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    private val inst get()=InstrumentationRegistry.getInstrumentation()
    private fun node(tag:String)=ui.onNodeWithTag(tag)
    private fun seen(tag:String)=ui.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    private fun note(msg:String)=android.util.Log.i("NsProof",msg)
    private fun checkFor(name:String,condition:()->Boolean){
        val limit=SystemClock.elapsedRealtime()+12000
        while(!condition()){
            if(SystemClock.elapsedRealtime()>limit)error("stage="+name)
            SystemClock.sleep(100)
        }
    }
    private fun keyboard():Rect? {
        val w=inst.uiAutomation.windows.firstOrNull{it.type==AccessibilityWindowInfo.TYPE_INPUT_METHOD}?:return null
        return Rect().also(w::getBoundsInScreen).takeIf{it.height()>100}
    }
    private fun inset():Int=ui.runOnIdle {
        ViewCompat.getRootWindowInsets(ui.activity.window.decorView)?.getInsets(WindowInsetsCompat.Type.ime())?.bottom?:0
    }
    private fun length(id:String)=node(id).fetchSemanticsNode().config[SemanticsProperties.EditableText].length
    private fun press(code:Int){ inst.sendKeyDownUpSync(code);SystemClock.sleep(350);ui.waitForIdle() }
    private fun enterAndReturn(id:String,digit:Boolean=false){
        note("focus "+id)
        node(id).performScrollTo().performTouchInput{click()}
        checkFor("ime-"+id){keyboard()!=null}
        SystemClock.sleep(850)
        node(id).assertIsFocused().assertIsDisplayed()
        val k=checkNotNull(keyboard())
        val field=node(id).fetchSemanticsNode().boundsInWindow
        val active=ui.runOnIdle { ui.activity.getSystemService(InputMethodManager::class.java).isActive }
        val start=inset()
        note("open "+id+" focus=true active="+active+" top="+k.top+" height="+k.height()+" inset="+start+" field="+field.top.toInt()+".."+field.bottom.toInt())
        check(active && field.height>32 && field.bottom<=k.top+2){"editor occluded"}
        // Examine the keyboard surface only in memory, before any key is typed. No image is retained.
        val pixels=checkNotNull(inst.uiAutomation.takeScreenshot())
        var rows=0
        try {
            val bottom=minOf(pixels.height,k.bottom)
            for(y in k.top.coerceAtLeast(0) until bottom step 2){
                var light=0
                var dark=0
                for(x in 4 until pixels.width-4 step 2){
                    val c=android.graphics.Color.green(pixels.getPixel(x,y))
                    if(c>168)light++ else if(c<115)dark++
                }
                if(dark>=4 && light>=4)rows++
            }
        } finally {pixels.recycle()}
        note("keyboard contrasting rows="+rows)
        check(rows>8){"no contrasting keyboard rows"}
        val before=length(id)
        press(if(digit)KeyEvent.KEYCODE_3 else KeyEvent.KEYCODE_M)
        checkFor("input-"+id){length(id)==before+1}
        press(KeyEvent.KEYCODE_BACK)
        checkFor("dismiss-"+id){keyboard()==null && inset()==0}
        check(!ui.activity.isFinishing && !ui.activity.isDestroyed)
        node(id).assertIsDisplayed()
        check(length(id)==before+1)
        if(id=="login-password"||digit)check(node(id).fetchSemanticsNode().config.contains(SemanticsProperties.Password))
        note("dismissed "+id+" retained=true insets=0 sameRoute=true")
    }
    @Test fun launchKeyboardAndBack(){
        check(BuildConfig.AUTH_FUNCTION_URL.isEmpty() && BuildConfig.SUPABASE_ANON_KEY.isEmpty())
        val a=inst.uiAutomation
        a.serviceInfo=a.serviceInfo.apply{flags=flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS}
        checkFor("login"){seen("login-identifier")}
        check(ui.activity.coldEntrance){"initial entry"}
        note("cold entry=true")
        enterAndReturn("login-password")
        node("activation-open").performScrollTo().performClick()
        checkFor("route-activation"){seen("activation-code")}
        enterAndReturn("activation-code",true)
        press(KeyEvent.KEYCODE_BACK)
        checkFor("pop-activation"){!seen("activation-code")&&seen("login-password")}
        note("activation second back=login")
        node("access-recover").performScrollTo().performClick()
        checkFor("route-recovery"){seen("recovery-back-to-login")}
        press(KeyEvent.KEYCODE_BACK)
        checkFor("pop-recovery"){!seen("recovery-back-to-login")&&seen("login-password")}
        note("recovery back=login")
        ui.activityRule.scenario.recreate()
        checkFor("restored"){seen("login-identifier")}
        check(!ui.activity.coldEntrance)
        note("restored entry=false")
    }
}
