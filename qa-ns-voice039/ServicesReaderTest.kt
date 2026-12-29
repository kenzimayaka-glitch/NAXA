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
import cm.naxa.naxaservices.data.*
import cm.naxa.naxaservices.auth.*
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
    private fun scrollNode(n:AccessibilityNodeInfo?):AccessibilityNodeInfo?{
        if(n==null || n.packageName?.toString()!=context.packageName)return null
        if(n.isVisibleToUser && n.actionList.any{it.id==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD})return n
        for(i in 0 until n.childCount)scrollNode(n.getChild(i))?.let{return it}
        return null
    }
    private fun reach(text:String){
        repeat(12){
            if(lookup(ui.rootInActiveWindow,text)!=null)return
            val node=scrollNode(ui.rootInActiveWindow)
            if(node!=null)node.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
            SystemClock.sleep(740)
        }
        error("unreachable action")
    }
    private fun option(text:String, expected:Boolean, stage:String) {
        val until=SystemClock.elapsedRealtime()+5200
        var last=""
        while(SystemClock.elapsedRealtime()<until){
            var n=lookup(ui.rootInActiveWindow,text)
            var depth=0
            var visibleTick=false
            var reportsState=false
            var match=false
            var reported=false
            last=""
            while(n!=null && n.packageName?.toString()==context.packageName && depth<3){
                visibleTick=visibleTick || n.text?.contains("✓")==true || n.contentDescription?.contains("✓")==true
                val clickable=n.isClickable
                last+=" level="+depth+" clickable="+clickable+" selected="+n.isSelected+" checkable="+n.isCheckable+" checked="+n.isChecked
                if(clickable){
                    reportsState=n.isCheckable||n.isSelected
                    reported=n.isSelected||(n.isCheckable&&n.isChecked)
                    match=reported==expected
                    break
                }
                n=n.parent
                depth++
            }
            if(match && reportsState && visibleTick==expected){
                note(stage+" tick="+visibleTick+last)
                return
            }
            SystemClock.sleep(240)
        }
        note(stage+" failed"+last)
        error("choice mismatch "+stage)
    }
    @Test fun entry(){
        check(BuildConfig.AUTH_FUNCTION_URL.isBlank())
        val lang=InstrumentationRegistry.getArguments().getString("lang")!!
        val prefs=NaxaServicesPreferences(context)
        prefs.saveAccessLanguage(lang)
        val manager=context.getSystemService(AccessibilityManager::class.java)
        check(ui!=null && manager.isEnabled && manager.isTouchExplorationEnabled){"TalkBack inactive"}
        check(manager.getEnabledAccessibilityServiceList(android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
             .any{it.resolveInfo.serviceInfo.packageName=="com.android.talkback"})
        val app=inst.startActivitySync(Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        check(app.resources.configuration.fontScale>=1.99f)
        check((app as MainActivity).launchTicket?.active!=true)
        note("bound "+lang)
        SystemClock.sleep(3100)
        val db=androidx.room.Room.inMemoryDatabaseBuilder(context,NsServicesDatabase::class.java).build()
        val repo=NaxaServicesLocalRepository(db,LocalQueueOwner("qa","lab","test"))
        val profile="coiffure"
        val program=kotlinx.coroutines.runBlocking {
            repo.ensureDefaultLoyaltyPrograms("qa",profile)
            repo.dao.insertCustomer(LocalCustomer("holder","qa","one","QA","","",false,1L))
            repo.dao.findLoyaltyProgram("qa",profile,"points")!!
        }
        val auth=AuthSession("","",120L,false,AuthAccount("lab","QA","promoter","qa","Local","solo",lang,listOf("one"),listOf(AuthSite("one","","QA","","")),profile))
        val route=if(lang=="fr") AppRoute.AGENDA else AppRoute.WORK_ORDERS
        val api=AuthApi(context)
        inst.runOnMainSync {
            (app as MainActivity).setContent {
                val config=android.content.res.Configuration(app.resources.configuration).apply {setLocale(java.util.Locale.forLanguageTag(lang))}
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalConfiguration provides config,
                    androidx.compose.ui.platform.LocalContext provides workspaceContext(app,config),
                    androidx.compose.ui.platform.LocalLayoutDirection provides if(lang=="ar") androidx.compose.ui.unit.LayoutDirection.Rtl else androidx.compose.ui.unit.LayoutDirection.Ltr,
                    androidx.activity.compose.LocalActivityResultRegistryOwner provides app
                ){
                    NaxaServicesTheme(light=lang!="ar"){
                        Surface(Modifier.fillMaxSize()){
                            if(lang=="en"){
                                Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())){
                                    RetentionPanel(repo,auth,"one",program,"holder",0L)
                                }
                            } else ErpScreen(true,route,api,auth,repo,"QA","promoter",lang!="ar",{},{},{},null,{},prefs,lang,{},{},profile,{},false,0,{},{})
                        }
                    }
                }
            }
        }
        SystemClock.sleep(2800)
        when(lang){
            "en"->{
                focus("Membership and returns","en_0")
                click("Membership and returns","en_0")
                reach("Attest customer agreement to join")
                focus("Attest customer agreement to join","en_1")
                click("Attest customer agreement to join","en_1")
                reach("Leave and stop reminders")
                focus("Leave and stop reminders","en_2")
                click("Leave and stop reminders","en_2")
                val entries=kotlinx.coroutines.runBlocking {repo.dao.retentionJournal("qa","one",program.id,"holder")}
                check(entries.map{it.value}==listOf("yes","no"))
                note("journal changed then withdrawn")
            }
            "ar"->{
                reach("الضفائر")
                focus("الضفائر","ar_0")
                click("الضفائر","ar_0")
                option("الضفائر",true,"first")
                option("قص الشعر",false,"other")
                focus("قص الشعر","ar_1")
                click("قص الشعر","ar_1")
                option("قص الشعر",true,"second")
                option("الضفائر",false,"previous")
                note("previous choice unselected")
            }
            else->error("language")
        }
        inst.runOnMainSync {app.finish()}
    }
}
