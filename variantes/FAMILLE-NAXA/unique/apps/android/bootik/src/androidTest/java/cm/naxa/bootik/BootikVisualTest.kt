package cm.naxa.bootik

import android.content.ContentValues
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.*
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.json.JSONObject
import androidx.compose.ui.test.performImeAction
import kotlinx.coroutines.launch

class BootikVisualTest {
 @get:Rule val rule=createAndroidComposeRule<ComponentActivity>()
 private val frames=java.util.Collections.synchronizedList(mutableListOf<Long>())
 private val tracker=android.view.Window.OnFrameMetricsAvailableListener{_,metrics,_->
  val duration=metrics.getMetric(android.view.FrameMetrics.TOTAL_DURATION)
  if(duration>0)frames.add(duration)
 }
 @org.junit.Before fun trace(){
  rule.runOnUiThread{val activity=rule.activity
   activity.enableEdgeToEdge()
   activity.window.addOnFrameMetricsAvailableListener(tracker,android.os.Handler(android.os.Looper.getMainLooper()))
  }
 }
 @org.junit.After fun report(){
  rule.runOnUiThread{rule.activity.window.removeOnFrameMetricsAvailableListener(tracker)}
  val times=synchronized(frames){frames.sorted()}
  if(times.isNotEmpty())android.util.Log.i("BootikReview","frames="+times.size+" median_ns="+times[times.size/2]+" p95_ns="+times[(times.lastIndex*95)/100]+" over32ms="+times.count{it>32000000})
 }
 private val site=BootikSite("A","Marché central · Recette")
 private val user=BootikSession("test","user","demo","manager",listOf(site),Long.MAX_VALUE)
 private val owner=user.copy(role="promoteur")
 private val api=BootikApi("https://example.invalid",networkAvailable={false},fixtureRequest={_,_,_->throw java.io.IOException("Offline test")})
 private fun capture(name:String){
  rule.waitForIdle()
  if(android.os.Build.VERSION.SDK_INT<29)return
  val ins=InstrumentationRegistry.getInstrumentation()
  val bitmap=checkNotNull(ins.uiAutomation.takeScreenshot())
  val resolver=ins.targetContext.contentResolver
  val uri=checkNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,ContentValues().apply{
   put(MediaStore.MediaColumns.DISPLAY_NAME,"bk-$name.png")
   put(MediaStore.MediaColumns.MIME_TYPE,"image/png")
   put(MediaStore.MediaColumns.RELATIVE_PATH,"Download/")
  }))
  checkNotNull(resolver.openOutputStream(uri)).use{check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))}
  bitmap.recycle()
 }
 @Test fun actualPanels(){
  var mode by mutableStateOf(false)
  var route by mutableStateOf("overview")
  val screens=listOf("overview","stock","profile","cash","purchases","catalog","finance","customers","team","billing","security","tours","quantities","support","recovery","credit","partners","distribution","loyalty","crew","planning","importStock","consignment","summary","business")
  var step by mutableStateOf(false)
  rule.setContent{
   val db=remember{androidx.room.Room.inMemoryDatabaseBuilder(rule.activity.applicationContext,cm.naxa.bootik.data.BootikLocalDatabase::class.java).build()}
   DisposableEffect(db){onDispose{db.close()}}
   BootikTheme(dark=mode){
    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density,1.3f)){
     Surface(Modifier.fillMaxSize()){
      key(route,mode){
       Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp).testTag("sample-"+route),verticalArrangement=Arrangement.spacedBy(12.dp)){
        val target=when(route){
         "support"->"assistance"
         "recovery"->"cash"
         "loyalty","credit"->"customers"
         "crew"->"team"
         "planning"->"finance"
         "importStock"->"stock"
         "tours","quantities","business","distribution","partners","consignment","summary"->"overview"
         else->route
        }
        BootikWorkspaceHeader(if(route in listOf("cash","profile","stock","catalog","purchases","billing","security","overview"))user else if(route=="tours")user.copy(functionCode="delivery") else owner,site.id,false,target,{}){}
        when(route){
         "overview"->BootikRoleDashboard(user,site.id){}
         "stock"->BootikSalesPanel(api,db.scoped(),user,site.id)
         "profile"->BootikAccountActions(user,false,{},{},{},{}){}
         "cash"->BootikCashPanel(api,user,site.id)
         "purchases"->BootikPurchasePanel(api,user,site.id,"fixture")
         "finance"->BootikFinancePanel(api,owner,site.id,"fixture")
         "customers"->BootikCrmProfilesPanel(api,owner,site.id,"fixture")
         "team"->BootikAttendancePanel(api,owner,site.id)
         "support"->BootikSupportTickets(api,owner,site.id)
         "recovery"->BootikReturnsPanel(api,owner,site.id,"fixture")
         "credit"->BootikCreditPanel(api,owner,site.id,"fixture")
         "partners"->BootikNetworkInvitations(api,owner,site.id,"fixture")
         "distribution"->BootikNetworkTrade(api,owner,site.id,"fixture")
         "loyalty"->BootikLoyaltyPanel(api,owner,site.id,"fixture")
         "crew"->BootikStaffPanel(api,owner,site.id,"fixture")
         "planning"->BootikManagementPanel(api,owner,site.id,"fixture")
         "importStock"->BootikStockImportPanel(api,owner,site.id,"fixture")
         "consignment"->BootikConsignmentPanel(api,owner,site.id,"fixture")
         "summary"->BootikMultisiteSummary(api,owner)
         "business"->BootikBusinessPanel(api,owner,site.id,"fixture","Commerce témoin")
         "billing"->BootikPaymentPanel(api,user,site.id,"retailer","access")
         "security"->BootikSecurityPanel(api,user,site.id)
         "tours"->BootikB2bTours(api,user.copy(functionCode="delivery"),site.id,"fixture")
         "quantities"->{
          ReceiptProgress(if(step)"18" else "0","24")
          TourProofs(listOf(true,step,false))
          GoalBar(if(step)"100" else "35")
          SiteRevenueBars(listOf(site to JSONObject().put("activity_count",1).put("revenue_fcfa",if(step)1200 else 600),
           BootikSite("B","Recette B") to JSONObject().put("activity_count",1).put("revenue_fcfa",900)),7,"retailer")
         }
         else->BootikMasterPanel(api,user,site.id,route)
        }
       }
      }
     }
    }
   }
  }
  val errors=mutableListOf<String>()
  for(dark in listOf(false,true)){
   for(id in screens){
    android.util.Log.i("BootikReview","screen=$id dark=$dark")
    try{
    rule.runOnIdle{
     mode=dark;route=id;step=false
     val window=rule.activity.window
     androidx.core.view.WindowCompat.getInsetsController(window,window.decorView).apply{
      isAppearanceLightStatusBars=!dark
      isAppearanceLightNavigationBars=!dark
     }
    }
    rule.onNodeWithTag("sample-"+id).assertIsDisplayed()
    rule.onNodeWithTag("workspace-options").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
    rule.onNodeWithTag("workspace-drawer-open").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
    capture("$id-$dark")
    if(id=="cash"){
     val pixel=rule.onNodeWithTag("bootik-cash-pane-position").captureToImage().toPixelMap()
     val luma=pixel[pixel.width/2,6].luminance()
     assertTrue("Cash surface dark=$dark light=$luma",if(dark)luma<0.2f else luma>0.8f)
    }
    if(id=="stock"){
     rule.onNodeWithText("Aucun catalogue local").assertExists()
     rule.onNodeWithText("Actualiser le catalogue").performScrollTo().performClick()
     val failed="Opération non confirmée. Vérifiez la connexion et les droits."
     rule.waitUntil(15000){rule.onAllNodesWithText(failed).fetchSemanticsNodes().isNotEmpty()}
     rule.onNodeWithText(failed).performScrollTo().assertIsDisplayed()
     capture("stock-offline-$dark")
    }
    if(id=="cash"){
     for(view in listOf("sale","receipts","journal")){
      rule.onNodeWithTag("bootik-cash-view-"+view).performScrollTo().performClick().assertIsSelected()
      rule.onNodeWithTag("bootik-cash-pane-"+view).performScrollTo()
      capture("cash-$view-$dark")
     }
    }
    if(id=="quantities"){
     rule.runOnIdle{step=true}
     rule.onNodeWithText("Objectif atteint").assertExists()
     rule.onNodeWithText("Quantité reçue · 18 sur 24").assertExists()
     capture("quantities-after-$dark")
    }
    }catch(error:AssertionError){errors.add("$id/$dark "+error.message)}
   }
  }
  assertTrue(errors.joinToString("\n"),errors.isEmpty())
 }
 @Test fun tabDraftScrollAndSecondaryBack(){
  val h=BootikHistory("manager",null)
  rule.setContent{
   BootikTheme{
    Column(Modifier.fillMaxSize().safeDrawingPadding()){
     BootikStage(h,Modifier.weight(1f).fillMaxWidth()){route->
      Surface(Modifier.fillMaxSize()){
       Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)){
        BootikWorkspaceHeader(user,site.id,true,route,h::select){}
        when(route){
         "overview"->BootikRoleDashboard(user,site.id,h::select)
         "cash"->BootikCashPanel(api,user,site.id)
         "security"->BootikSecurityPanel(api,user,site.id)
         "catalog"->BootikMasterPanel(api,user,site.id,route)
         else->Text(route)
        }
       }
      }
     }
     BootikWorkspaceNav("manager",h.tab,h::select)
    }
   }
  }
  rule.onNodeWithTag("route-cash").performClick()
  rule.onNodeWithTag("bootik-cash-view-sale").performScrollTo().performClick()
  rule.onNodeWithText("Rechercher un article").performScrollTo().performTextInput("Savon")
  rule.runOnIdle{rule.activity.currentFocus?.let{view->rule.activity.getSystemService(android.view.inputmethod.InputMethodManager::class.java).hideSoftInputFromWindow(view.windowToken,0)}}
  rule.waitForIdle()
  rule.onNodeWithTag("route-catalog").performClick()
  rule.onNodeWithTag("route-cash").performClick()
  rule.onNodeWithTag("bootik-cash-view-sale").assertIsSelected()
  rule.onNodeWithText("Savon").assertExists()
  rule.runOnIdle{h.select("security")}
  rule.waitForIdle()
  rule.runOnIdle{assertEquals("security",h.stack.last())}
  capture("nav-security")
  val back=rule.activity.onBackPressedDispatcher
  fun event(progress:Float)=androidx.activity.BackEventCompat(0f,350f,progress,androidx.activity.BackEventCompat.EDGE_LEFT)
  rule.runOnIdle{back.dispatchOnBackStarted(event(0f))}
  rule.runOnIdle{back.dispatchOnBackProgressed(event(.52f))}
  rule.runOnIdle{assertEquals("security",h.stack.last())}
  rule.runOnIdle{back.dispatchOnBackCancelled()}
  rule.waitForIdle()
  rule.runOnIdle{assertEquals("security",h.stack.last())}
  capture("nav-cancel")
  rule.runOnIdle{back.dispatchOnBackStarted(event(0f))}
  rule.runOnIdle{back.dispatchOnBackProgressed(event(.8f))}
  rule.runOnIdle{rule.activity.onBackPressedDispatcher.onBackPressed()}
  rule.waitForIdle()
  rule.runOnIdle{assertEquals(listOf("cash"),h.stack)}
  capture("nav-return")
  rule.onNodeWithTag("bootik-cash-view-sale").assertIsSelected()
 }
}
