package cm.naxa.naxaservices

import android.app.UiAutomation
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityManager
import android.content.Intent
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ServicesReaderTest {
    private val inst=InstrumentationRegistry.getInstrumentation()
    private val context=inst.targetContext
    private val ui by lazy {inst.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)}
    private fun note(code:String){android.util.Log.i("NsSpeech",code)}
    private fun lookup(node:AccessibilityNodeInfo?,label:String):AccessibilityNodeInfo?{
        if(node==null || node.packageName?.toString()!=context.packageName)return null
        if(node.isVisibleToUser && (node.contentDescription?.toString()?.contains(label)==true || node.text?.toString()?.contains(label)==true))return node
        for(i in 0 until node.childCount) lookup(node.getChild(i),label)?.let{return it}
        return null
    }
    private fun find(label:String,stage:String,focused:Boolean=false):AccessibilityNodeInfo{
        val until=SystemClock.elapsedRealtime()+10000
        while(SystemClock.elapsedRealtime()<until){
            val n=lookup(ui.rootInActiveWindow,label)
            if(n!=null && (!focused||n.isAccessibilityFocused))return n
            SystemClock.sleep(160)
        }
        error("node unavailable "+stage)
    }
    private fun focus(label:String,id:String) {
        val n=find(label,id)
        if(n.isAccessibilityFocused){n.performAction(AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS);SystemClock.sleep(350)}
        note("focus "+id)
        check(find(label,id).performAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS)){"focus refused "+id}
        find(label,id,true)
        SystemClock.sleep(1900)
        note("held "+id)
    }
    private fun click(label:String,id:String) {
        check(find(label,id).performAction(AccessibilityNodeInfo.ACTION_CLICK)){"action refused "+id}
        note("click "+id)
        SystemClock.sleep(950)
    }
    @Test fun entry(){
        check(BuildConfig.AUTH_FUNCTION_URL.isBlank())
        val lang=InstrumentationRegistry.getArguments().getString("lang")!!
        val terms=when(lang){
            "fr" -> listOf("Français","Mode sombre","Mode clair","Accessibilité · TalkBack","Lecteurs actifs","Fermer")
            "en" -> listOf("English","Dark mode","Light mode","Accessibility · TalkBack","Active readers","Close")
            "ar" -> listOf("العربية","الوضع الداكن","الوضع الفاتح","إمكانية الوصول · TalkBack","خدمات القراءة النشطة","إغلاق")
            else->error("language")
        }
        val prefs=NaxaServicesPreferences(context)
        prefs.saveAccessLanguage(lang)
        prefs.saveTheme("light",1200,420,false)
        val manager=context.getSystemService(AccessibilityManager::class.java)
        check(ui!=null && manager.isEnabled && manager.isTouchExplorationEnabled){"TalkBack inactive"}
        check(manager.getEnabledAccessibilityServiceList(android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
             .any{it.resolveInfo.serviceInfo.packageName=="com.android.talkback"})
        val app=inst.startActivitySync(Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        check(app.resources.configuration.fontScale>=1.99f)
        note("bound "+lang)
        SystemClock.sleep(3100)
        focus(terms[0],lang+"_language")
        focus(terms[1],lang+"_dark")
        click(terms[1],lang+"_dark")
        check(!prefs.isLightNow()){"theme did not change"}
        focus(terms[0],lang+"_language")
        focus(terms[2],lang+"_light")
        click(terms[3],lang+"_reader")
        focus(terms[4],lang+"_reader")
        click(terms[5],lang+"_close")
        find(terms[2],"return")
        inst.runOnMainSync {app.finish()}
    }
}
