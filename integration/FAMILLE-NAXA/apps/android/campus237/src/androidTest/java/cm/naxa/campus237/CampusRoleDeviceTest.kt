package cm.naxa.campus237

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test

class CampusRoleDeviceTest {
 @get:Rule val ui=createComposeRule()
 private fun projection(role:String="parent",school:String="north",child:String="one"):CampusProjection {
  val scope=CampusScope(school+child,school,"actor",role,child)
  val grants=campusRoutes.getValue(role)
  return CampusProjection(scope,school,System.currentTimeMillis()+240000,grants.toSet(),
   grants.map{CampusRecord(scope,it,"1","open-"+it,"summary",school+"-"+child+"-"+it)})
 }
 private val state=MutableStateFlow<CampusProjection?>(projection())
 private fun start(){ui.setContent{CampusTheme{CampusPortal(state){}}}}
 private fun tab(name:String)=ui.onNodeWithTag("edu-tab-"+name)
 @Test fun fiveDestinationsForEachAuthenticatedRole(){
  start()
  for((role,center) in mapOf("parent" to "grades","student" to "homework","teacher" to "timetable","director" to "attendance")){
   ui.runOnIdle{state.value=projection(role)}
   ui.onAllNodes(hasTestTag("edu-tab-"+center)).assertCountEquals(1)
   for(resource in campusRoutes.getValue(role)){
    tab(resource).assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
   }
   tab(center).performClick().assertIsSelected()
   ui.onNodeWithText("open-"+center).assertExists()
   ui.onNodeWithTag("edu-detail").assertDoesNotExist()
  }
 }
 @Test fun tabStacksAreIndependentAndSecondTapDoesNotReopen(){
  start();tab("grades").performClick();ui.onNodeWithText("open-grades").performClick()
  tab("attendance").performClick();ui.onNodeWithText("open-attendance").performClick()
  tab("grades").performClick().performClick()
  ui.onNodeWithText("north-one-grades").assertExists()
  tab("attendance").performClick()
  ui.onNodeWithText("north-one-attendance").assertExists()
 }
 @Test fun anotherChildOrSchoolNeverInheritsDetails(){
  start()
  for(change in listOf(projection(child="two"),projection(school="south",child="two"))){
   tab("grades").performClick();ui.onNodeWithText("open-grades").performClick()
   ui.runOnIdle{state.value=change}
   tab("timetable").assertIsSelected()
   tab("grades").performClick()
   ui.onNodeWithTag("edu-detail").assertDoesNotExist()
  }
 }
 @Test fun expiredRevokedDuplicateOrMixedScopeClearsWorkspace(){
  val p=projection();start()
  for(blocked in listOf(p.copy(expiresAt=1L),p.copy(grants=p.grants-"grades"),
   p.copy(records=p.records+p.records.first()),p.copy(records=projection(school="wrong").records),null)){
   ui.runOnIdle{state.value=p}
   tab("grades").performClick()
   ui.onNodeWithText("open-grades").performClick()
   ui.runOnIdle{state.value=blocked}
   tab("grades").assertDoesNotExist()
   ui.onNodeWithTag("edu-detail").assertDoesNotExist()
  }
 }
}
