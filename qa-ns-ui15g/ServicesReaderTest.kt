package cm.naxa.naxaservices

import android.app.UiAutomation
import cm.naxa.naxaservices.data.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.LayoutDirection
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import cm.naxa.naxaservices.auth.AuthSession
import cm.naxa.naxaservices.auth.AuthAccount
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
        var n=find(label,id)
        while(!n.isClickable || n.actionList.none { it.id==AccessibilityNodeInfo.ACTION_CLICK }){
            n=n.parent?:error("no actionable parent "+id)
            check(n.packageName.toString()==context.packageName)
        }
        check(n.isEnabled && n.performAction(AccessibilityNodeInfo.ACTION_CLICK)){"action refused "+id}
        note("click "+id)
        SystemClock.sleep(950)
    }

    @Test fun entry(){
        check(BuildConfig.AUTH_FUNCTION_URL.startsWith("https://services.invalid/"))
        val lang=InstrumentationRegistry.getArguments().getString("lang")!!
        val terms=when(lang){
            "fr" -> listOf("Réception confirmée","Espèces","Afficher le calendrier","En hausse")
            "en" -> listOf("Receipt confirmed","Cash","Show calendar","Up")
            "ar" -> listOf("تم الاستلام","نقدًا","عرض التقويم","ارتفاع")
            "ff" -> listOf("Heɓaama","Ceede","Hollu kalandiriye","Ɓeydi")
            else -> error("lang")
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
        check((app as MainActivity).launchTicket?.active!=true)
        note("bound "+lang)
        SystemClock.sleep(3100)

        val host=app as MainActivity
        val part=androidx.compose.runtime.mutableIntStateOf(0)
        inst.runOnMainSync {
            val config=android.content.res.Configuration(host.resources.configuration).apply{
                setLocale(java.util.Locale.forLanguageTag(if(lang=="ff")"ff-CM" else lang))
            }
            val local=workspaceContext(host,config)
            host.setContent {
                CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides local,
                    LocalLayoutDirection provides if(lang=="ar")LayoutDirection.Rtl else LayoutDirection.Ltr){
                    NaxaServicesTheme(light=lang!="ar"){
                        Surface(Modifier.fillMaxSize()){
                            Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())){
                                when(part.intValue){
                                    0->ServiceHistory(listOf(ServiceStep("a",1767000000000L,"approved","received",""))){ transferStage(it) }
                                    1->PaymentShares(listOf(10L,30L,0L),lang=="en")
                                    else->DailySales(listOf(PerformancePoint("2026-12-29",120L,0L,120L,null),
                                        PerformancePoint("2026-12-30",180L,0L,180L,null)),2,lang=="en")
                                }
                            }
                        }
                    }
                }
            }
        }
        for(i in 0..2) {
            inst.runOnMainSync {part.intValue=i}
            SystemClock.sleep(1700)
            focus(terms[i],lang+"_"+i)
            if(i>0)click(terms[i],lang+"_"+i)
        }
        SystemClock.sleep(900)
        focus(terms[3],lang+"_3")
        inst.runOnMainSync {host.finish()}
    }
}
