package cm.naxa.naxaservices

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.Locale

/** Actual native MainActivity + hosted Auth, two isolated authorized account
 * executions. Navigation only; no ERP writes, legal acceptance or password rotation. */
@RunWith(AndroidJUnit4::class)
class HostedBusinessNavigationUiTest {
 @get:Rule val compose=createAndroidComposeRule<MainActivity>()
 @Test fun loginAndNavigateActualApp() {
  val enabled=InstrumentationRegistry.getArguments().getString("nsHostedBusinessUi")=="true"
  assumeTrue("Dedicated hosted native UI recipe only",enabled)
  val c=ApplicationProvider.getApplicationContext<Context>()
  check(BuildConfig.AUTH_FUNCTION_URL=="https://127.0.0.1:8443/functions/v1/naxa-services-auth")
  val input=File(c.filesDir,"ns-hosted-ui-input.json")
  val creds=try{JSONObject(input.readText())}finally{input.delete()}
  var stage="login"
  val ui=InstrumentationRegistry.getInstrumentation().getUiAutomation(android.app.UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
  fun accessible(route:String){
   val manager=c.getSystemService(Context.ACCESSIBILITY_SERVICE) as android.view.accessibility.AccessibilityManager
   val linked=manager.getEnabledAccessibilityServiceList(android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK).any{it.resolveInfo.serviceInfo.packageName=="com.google.android.marvin.talkback"}
   check(linked&&manager.isTouchExplorationEnabled)
   fun nodes(v:android.view.accessibility.AccessibilityNodeInfo):List<android.view.accessibility.AccessibilityNodeInfo> = listOf(v)+(0 until v.childCount).mapNotNull{v.getChild(it)}.flatMap{nodes(it)}
   compose.waitUntil(15000){
     val root=ui.rootInActiveWindow?:return@waitUntil false
     if(root.packageName?.toString()!=c.packageName)return@waitUntil false
     val visible=nodes(root).filter{it.isVisibleToUser}
     val labels=visible.filter{!it.text.isNullOrBlank()||!it.contentDescription.isNullOrBlank()}
     val focus=labels.any{it.isAccessibilityFocused||it.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS)}
     focus&&labels.size>=2&&visible.any{it.isClickable}
   }
   File(c.filesDir,"ns-local-progress.txt").appendText("PASS READER "+route+" rotation="+c.resources.configuration.orientation+"\n")
  }
  fun text(id:Int):SemanticsMatcher {
   val labels=listOf("fr","en","ff-CM").map { language ->
    c.createConfigurationContext(Configuration(c.resources.configuration).apply{setLocale(Locale.forLanguageTag(language))}).getString(id)
   }.distinct()
   return labels.map{hasText(it)}.reduce{a,b->a or b}
  }
  fun exists(m:SemanticsMatcher)=compose.onAllNodes(m).fetchSemanticsNodes().isNotEmpty()
  fun click(id:Int){
   val node=compose.onNode(text(id) and hasClickAction())
   if(id==R.string.local_pin_create||id==R.string.local_pin_unlock)node.performScrollTo().assertIsDisplayed().assertIsEnabled()
   node.performClick()
  }
  fun field(id:Int,value:String)=compose.onNode(text(id) and hasSetTextAction()).performScrollTo().assertIsDisplayed().performTextReplacement(value)
  try {
   compose.waitUntil(30000){exists(hasTestTag("login-identifier"))}
   compose.onNodeWithTag("login-identifier").performScrollTo().performTextReplacement(creds.getString("login"))
   compose.onNodeWithTag("login-password").performScrollTo().performTextReplacement(creds.getString("password"))
   compose.onNodeWithTag("login-submit").performScrollTo().performClick()
   stage="authentication"
   compose.waitUntil(60000){exists(text(R.string.local_pin_entry))||exists(hasTestTag("ns-nav-menu"))}
   if(exists(text(R.string.local_pin_entry))){
    stage="local_pin"
    // Fresh emulator-only PIN; no account password or legal agreement changes.
    field(R.string.local_pin_entry,"5831")
    if(exists(text(R.string.local_pin_confirmation))){
     field(R.string.local_pin_confirmation,"5831")
     click(R.string.local_pin_create)
    }else click(R.string.local_pin_unlock)
    compose.waitUntil(30000){!exists(text(R.string.local_pin_entry))}
    File(c.filesDir,"ns-local-progress.txt").appendText("PASS LOCAL PIN VISIBLE AND COMPLETED orient="+c.resources.configuration.orientation+"\n")
   }
   stage="dashboard"
   val onboarding=listOf("ACTIVITY_SETUP","LEGAL_ACCEPTANCE","DISCOVERY","CHANGE_PASSWORD")
   for(route in onboarding){
    if(compose.onAllNodesWithTag("ns-route-"+route,useUnmergedTree=true).fetchSemanticsNodes().isNotEmpty()){
     stage="onboarding_"+route.lowercase(Locale.ROOT)
     throw AssertionError("Onboarding must be completed by authorized account owner")
    }
   }
   compose.waitUntil(60000){exists(hasTestTag("ns-nav-menu"))}
   compose.onNodeWithTag("ns-nav-menu").assertHasClickAction()
   println("NS_NATIVE_LOCAL_UI_LOGIN_PASS")
   accessible("dashboard")
   stage="menu"
   compose.onNodeWithTag("ns-nav-menu").performClick()
   compose.waitUntil(10000){exists(hasTestTag("ns-module-menu"))}
   println("NS_NATIVE_LOCAL_UI_MENU_PASS")
   // Canonical modules, using the actual role-filtered menu. Menu must disappear
   // on navigation. A missing route is a failure, not an inferred pass.
   val routes=listOf(R.string.module_services,R.string.module_customers,R.string.module_cash,R.string.module_stock,R.string.module_reports,R.string.module_help)
   val keys=listOf("SERVICES","CUSTOMERS","CASH","STOCK","REPORTS","HELP")
   for((i,id) in routes.withIndex()){
    stage="module_"+(i+1)
    val key=keys[i]
    compose.onNodeWithTag("ns-module-menu").performScrollToKey("module-"+key)
    stage="click_"+key
    compose.onNodeWithTag("ns-module-"+key).assertHasClickAction().assert(text(id)).performClick()
    stage="destination_"+key
    compose.waitUntil(10000){!exists(hasTestTag("ns-module-menu"))}
    compose.waitUntil(15000){compose.onAllNodesWithTag("ns-route-"+key,useUnmergedTree=true).fetchSemanticsNodes().isNotEmpty()}
    File(c.filesDir,"ns-local-progress.txt").appendText("NS_NATIVE_LOCAL_UI_NAVIGATION_PASS_"+key+"\n")
    accessible(key)
    stage="return_"+key
    compose.waitForIdle()
    // A child of the selected Menu tab must be popped. A different tab switches back to Menu.
    if(exists(hasTestTag("ns-nav-menu") and isSelected())){
     InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
    }else{
     compose.onNodeWithTag("ns-nav-menu").performClick()
    }
    compose.waitUntil(20000){exists(hasTestTag("ns-module-menu"))}
    compose.onNodeWithTag("ns-nav-menu").assertIsSelected()
   }
   stage="logout"
   compose.onNodeWithTag("ns-module-menu").performScrollToKey("exit")
   click(R.string.sign_out)
   compose.waitUntil(30000){exists(hasTestTag("login-identifier"))}
   println("NS_NATIVE_LOCAL_UI_LOGOUT_PASS")
  }catch(problem:Throwable){
   // Never expose semantics trees containing private user data or passwords.
   val route=listOf("LOGIN","RECOVERY","CHANGE_PASSWORD","ACTIVITY_SETUP","LEGAL_ACCEPTANCE","DISCOVERY","DASHBOARD","MENU").firstOrNull{
    runCatching{compose.onAllNodesWithTag("ns-route-"+it,useUnmergedTree=true).fetchSemanticsNodes().isNotEmpty()}.getOrDefault(false)
   }?.lowercase(Locale.ROOT)?:"other"
   val pin=runCatching{exists(text(R.string.local_pin_entry))}.getOrDefault(false)
   throw AssertionError("NS_NATIVE_LOCAL_UI_FAILED_STAGE_"+stage+"_"+problem.javaClass.simpleName+"_"+problem.stackTrace.firstOrNull{it.fileName=="HostedBusinessNavigationUiTest.kt"}?.lineNumber+"_route_"+route+"_pin_"+pin)
  }
 }
}
