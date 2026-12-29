package cm.naxa.naxaservices

import android.app.UiAutomation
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
    private fun cardFlow(app:MainActivity){
        val card=java.util.UUID.randomUUID().toString()
        val tenant=java.util.UUID.randomUUID().toString()
        val site=java.util.UUID.randomUUID().toString()
        val program=java.util.UUID.randomUUID().toString()
        val auth=AuthSession(java.util.UUID.randomUUID().toString(),"",60L,false,
            AuthAccount("synthetic","QA","promoter",tenant,"Test","single","fr",listOf(site),emptyList(),
                cardGrants=mapOf("$site:lab" to program)))
        val sendCount=java.util.concurrent.atomic.AtomicInteger()
        val response=java.util.concurrent.atomic.AtomicBoolean(false)
        val sources=androidx.compose.runtime.mutableStateOf(listOf("sale:"+java.util.UUID.randomUUID() to "Ticket A"))
        inst.runOnMainSync {
            app.setContent {
                val config=android.content.res.Configuration(app.resources.configuration).apply {setLocale(java.util.Locale.FRENCH)}
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalConfiguration provides config,
                    androidx.compose.ui.platform.LocalContext provides workspaceContext(app,config),
                    androidx.activity.compose.LocalActivityResultRegistryOwner provides app
                ){
                    NaxaServicesTheme(light=true){
                        Surface(Modifier.fillMaxSize()){
                            Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())){
                                ConnectedCard(auth,site,program,sources.value){b,t->
                                    check(sendCount.incrementAndGet()==1 && b.getString("action")=="read" && t==auth.accessToken)
                                    check(b.getString("org")==tenant && b.getString("site")==site && b.getString("program")==program)
                                    check(b.getString("card")==card && !b.has("confirm"))
                                    response.set(true)
                                    org.json.JSONObject().put("card",card).put("brand","Test").put("site","Site").put("program","Test")
                                        .put("used",0).put("target",10).put("cumulative",4).put("available",0)
                                        .put("benefit","Test").put("review",0).put("reminders",false)
                                }
                            }
                        }
                    }
                }
            }
        }
        SystemClock.sleep(1700)
        fun all(n:AccessibilityNodeInfo?):List<AccessibilityNodeInfo> {
            if(n==null || n.packageName?.toString()!=context.packageName)return emptyList()
            return listOf(n)+(0 until n.childCount).flatMap{all(n.getChild(it))}
        }
        fun scroll(label:String){
            repeat(9){
                if(lookup(ui.rootInActiveWindow,label)!=null)return
                val scrollable=all(ui.rootInActiveWindow).firstOrNull{it.isScrollable}
                scrollable?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
                SystemClock.sleep(410)
            }
            error("card scroll")
        }
        var inactive=find("Actualiser la carte","disabled")
        while(!inactive.isClickable && inactive.parent!=null && inactive.isEnabled)inactive=inactive.parent
        check(!inactive.isEnabled)
        val edit=all(ui.rootInActiveWindow).single{it.isEditable}
        check(edit.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,android.os.Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,card)
        }))
        SystemClock.sleep(700)
        focus("Actualiser la carte","card_read")
        click("Actualiser la carte","card_read")
        check(response.get() && sendCount.get()==1)
        scroll("Cumul 4 / 10")
        focus("Cumul 4 / 10","card_total")
        scroll("Créditer")
        click("Créditer","card_credit")
        focus("Annuler","card_cancel")
        inst.runOnMainSync{sources.value=emptyList()}
        SystemClock.sleep(1200)
        check(lookup(ui.rootInActiveWindow,"Confirmer")==null)
        scroll("Aucune opération")
        focus("Aucune opération","card_empty")
        check(sendCount.get()==1)
        note("ret expired source, only read sent")
    }
    @Test fun entry(){
        check(BuildConfig.AUTH_FUNCTION_URL.isBlank())
        val lang=InstrumentationRegistry.getArguments().getString("lang")!!
        val terms=when(if(lang=="card")"fr" else lang){
            "fr" -> listOf("Français","Mode sombre","Mode clair","Accessibilité · TalkBack","Lecteurs actifs","Fermer")
            "en" -> listOf("English","Dark mode","Light mode","Accessibility · TalkBack","Active readers","Close")
            "ar" -> listOf("العربية","الوضع الداكن","الوضع الفاتح","إمكانية الوصول · TalkBack","خدمات القراءة النشطة","إغلاق")
            else->error("language")
        }
        val prefs=NaxaServicesPreferences(context)
        prefs.saveAccessLanguage(if(lang=="card")"fr" else lang)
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
        if(lang=="card"){
            cardFlow(app as MainActivity)
            inst.runOnMainSync {app.finish()}
            return
        }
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
