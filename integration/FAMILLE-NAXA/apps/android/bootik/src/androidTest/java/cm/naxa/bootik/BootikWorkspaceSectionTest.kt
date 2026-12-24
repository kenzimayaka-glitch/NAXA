package cm.naxa.bootik
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.material3.Surface
import android.provider.MediaStore
import android.content.ContentValues
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Rule
import org.junit.Test
class BootikWorkspaceSectionTest {
 @get:Rule val rule=createComposeRule()
 @Test fun cashierWorkspaceInBothThemes(){
  val session=BootikSession("test","m","o","staff",listOf(BootikSite("s","Boutique test")),Long.MAX_VALUE,functionCode="cashier")
  var night by mutableStateOf(false)
  rule.setContent{
   BootikTheme(dark=night){
    Surface{
     Column{
      BootikWorkspaceHeader(session,"s",true,"overview",{}){}
      BootikRoleDashboard(session,"s"){}
      BootikWorkspaceNav("staff","overview",{},"cashier")
     }
    }
   }
  }
  for(mode in listOf(false,true)){
   rule.runOnIdle{night=mode}
   rule.waitForIdle()
   rule.onNodeWithTag("route-profile").assertIsDisplayed()
   val bitmap=rule.onRoot().captureToImage().asAndroidBitmap()
   val context=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
   if(android.os.Build.VERSION.SDK_INT<29)continue
   val values=ContentValues().apply{
    put(MediaStore.MediaColumns.DISPLAY_NAME,"cashier-$mode.png")
    put(MediaStore.MediaColumns.MIME_TYPE,"image/png")
    put(MediaStore.MediaColumns.RELATIVE_PATH,"Download/")
   }
   val uri=checkNotNull(context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values))
   checkNotNull(context.contentResolver.openOutputStream(uri)).use{
    check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))
   }
  }
 }
 @Test fun drawerAndOptionsAreIndependent(){
  val session=BootikSession("test","m","o","staff",listOf(BootikSite("s","Boutique test")),Long.MAX_VALUE,functionCode="cashier")
  var opened=false
  var selected=""
  rule.setContent{
   BootikTheme{
    BootikWorkspaceHeader(session,"s",true,"overview",{selected=it}){opened=true}
   }
  }
  rule.onNodeWithTag("workspace-options").performClick()
  rule.onNodeWithText("Mon profil").performClick()
  rule.runOnIdle{org.junit.Assert.assertEquals("profile",selected);org.junit.Assert.assertFalse(opened)}
  rule.onNodeWithTag("workspace-drawer-open").performClick()
  rule.runOnIdle{org.junit.Assert.assertTrue(opened)}
 }
 @Test fun hiddenDestinationDoesNotDisplayAndRetainsDraft(){
  rule.setContent{
   var route by remember{mutableStateOf("cash")}
   Column{
    Button(onClick={route=if(route=="cash")"profile" else "cash"}){Text("Changer de rubrique")}
    BootikWorkspaceSection(route=="cash"){
     var draft by remember{mutableStateOf(0)}
     Button(onClick={draft++}){Text("Ajouter")}
     Text("Brouillon "+draft)
    }
    BootikWorkspaceSection(route=="profile"){Text("Mon compte")}
   }
  }
  rule.onNodeWithText("Ajouter").performClick()
  rule.onNodeWithText("Brouillon 1").assertIsDisplayed()
  rule.onNodeWithText("Changer de rubrique").performClick()
  rule.onNodeWithText("Mon compte").assertIsDisplayed()
  rule.onNodeWithText("Brouillon 1").assertIsNotDisplayed()
  rule.onNodeWithText("Changer de rubrique").performClick()
  rule.onNodeWithText("Brouillon 1").assertIsDisplayed()
 }
 @Test fun fivePrimaryDestinationsAndSecondarySelectionAreReachable(){
  rule.setContent{
   var route by remember{mutableStateOf("overview")}
   Column{
    BootikWorkspaceNav("staff",route,{route=it},"cashier")
    Text("Destination "+route)
    BootikSecondaryDrawer("staff",route,"cashier","Site test"){route=it}
   }
  }
  rule.onNodeWithTag("route-overview").assertIsSelected()
  rule.onNodeWithTag("route-cash").performClick()
  rule.onNodeWithTag("route-cash").assertIsSelected()
  rule.onNodeWithText("Destination cash").assertExists()
  rule.onNodeWithTag("route-profile").performClick().assertIsSelected()
  rule.onNodeWithText("Destination profile").assertExists()
  rule.onNodeWithTag("drawer-security").performScrollTo().performClick()
  rule.onNodeWithTag("drawer-security").assertIsSelected()
  rule.onNodeWithText("Destination security").assertExists()
 }
 @Test fun financePeriodKeepsSelectionAndReadsFullUnitInBothLanguages(){
  var days by mutableStateOf(7)
  var english by mutableStateOf(false)
  var enabled by mutableStateOf(true)
  val selection=mutableListOf<Int>()
  rule.setContent {
   BootikTheme {
    CompositionLocalProvider(LocalBootikEnglish provides english){
     BootikPeriod(days,enabled,listOf(7,30,90)){
      selection.add(it)
      days=it
     }
    }
   }
  }
  rule.onNodeWithContentDescription("7 jours").assertExists()
  rule.onNodeWithTag("bootik-period-7").assertIsSelected().performClick()
  rule.runOnIdle { org.junit.Assert.assertTrue(selection.isEmpty()) }
  rule.onNodeWithTag("bootik-period-30").performClick().assertIsSelected()
  rule.runOnIdle {
   org.junit.Assert.assertEquals(listOf(30),selection)
   english=true
   enabled=false
  }
  rule.onNodeWithContentDescription("30 days").assertExists()
  rule.onNodeWithTag("bootik-period-30").assertIsSelected().assertIsNotEnabled()
 }

}
