package cm.naxa.naxaservices

import android.graphics.Rect
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.runtime.*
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
class ServicesExtraTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    private val inst get()=InstrumentationRegistry.getInstrumentation()
    private fun node(tag:String)=if(tag=="recovery-input")ui.onAllNodes(hasSetTextAction())[0] else ui.onNodeWithTag(tag)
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
        fun windowBottom()=ui.runOnIdle {
            val available=Rect()
            ui.activity.window.decorView.getWindowVisibleDisplayFrame(available)
            available.bottom
        }
        val beforeBottom=windowBottom()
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
        checkFor("viewport-"+id){windowBottom()==beforeBottom}
        note("visible-bottom-restored "+beforeBottom)
        note("dismissed "+id+" retained=true insets=0 sameRoute=true")
    }

    private fun activateWindowInfo(){
        check(BuildConfig.AUTH_FUNCTION_URL.isBlank() && BuildConfig.SUPABASE_ANON_KEY.isBlank())
        val a=inst.uiAutomation
        a.serviceInfo=a.serviceInfo.apply{flags=flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS}
        checkFor("login"){seen("login-identifier")}
    }
    @Test fun recoveryWithRealKeyboard(){
        activateWindowInfo()
        node("access-recover").performScrollTo().performClick()
        checkFor("recovery"){seen("recovery-back-to-login")}
        enterAndReturn("recovery-input")
        press(KeyEvent.KEYCODE_BACK)
        checkFor("login-again"){seen("login-password")&&!seen("recovery-back-to-login")}
        note("recovery second back=login")
    }
    @Test fun rotatedCredentialInActivityWindow(){
        activateWindowInfo()
        var busy by mutableStateOf(false)
        var failed by mutableStateOf(false)
        var calls=0
        // The production change screen is protected by a session. Mount only that form
        // in the same Activity window, replacing the submit listener with a local refusal.
        ui.runOnIdle {
            ui.activity.setContent {
                NaxaServicesTheme(light=true) {
                    androidx.compose.material3.Surface(Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxSize().safeDrawingPadding()){
                            ChangePasswordScreen(busy, if(failed)"Test" else null) { _:String,_:String,_:String ->
                                busy=true
                                calls++
                            }
                        }
                    }
                }
            }
        }
        checkFor("form"){seen("ns-password-current")}
        enterAndReturn("ns-password-current")
        val pending=java.util.UUID.randomUUID().toString()+"Ab5"
        node("ns-password-current").performTextInput(java.util.UUID.randomUUID().toString())
        node("ns-password-new").performScrollTo().performTextInput(pending)
        node("ns-password-confirm").performScrollTo().performTouchInput{click()}
        node("ns-password-confirm").performTextInput(pending)
        checkFor("confirm-keyboard"){keyboard()!=null}
        SystemClock.sleep(650)
        ui.waitForIdle()
        val button=node("ns-password-submit").performScrollTo().assertIsDisplayed()
        ui.waitForIdle()
        SystemClock.sleep(500)
        val bounds=button.fetchSemanticsNode().boundsInWindow
        val top=checkNotNull(keyboard()).top
        note("submit area="+bounds.top.toInt()+".."+bounds.bottom.toInt()+" ime-top="+top)
        check(bounds.bottom<=top+2 && bounds.height>=90){"submit clipped"}
        check(length("ns-password-confirm")==pending.length && length("ns-password-new")==pending.length){"input length"}
        check(!button.fetchSemanticsNode().config.contains(SemanticsProperties.Disabled)){"submit disabled"}
        button.performTouchInput{click()}
        ui.waitForIdle()
        SystemClock.sleep(600)
        note("dispatched calls="+calls+" busy="+busy+" keyboard="+(keyboard()!=null)+" inset="+inset()+
            " focused="+node("ns-password-confirm").fetchSemanticsNode().config[SemanticsProperties.Focused])
        check(calls==1 && busy){"submit did not reach local listener"}
        checkFor("post-submit"){ui.waitForIdle();keyboard()==null && inset()==0}
        check(calls==1 && busy)
        check(!seen("login-password"))
        node("ns-password-confirm").assertIsNotFocused()
        note("pending submitted=true focus=false ime=false inset=0")
        ui.runOnIdle {busy=false;failed=true}
        ui.waitForIdle()
        check(length("ns-password-confirm")==pending.length)
        node("ns-password-current").performScrollTo().performTextClearance()
        node("ns-password-submit").assertIsNotEnabled()
        note("refusal retained=true editable=true")
    }
}
