package cm.naxa.loyable
import org.junit.Assert.*
import org.junit.Test

class MaintenanceVisibilityTest {
 @Test fun lifecycleDoesNotOfferPrematureClosure(){
  val steps=listOf("received" to "triage","qualified" to "assign","assigned" to "start",
   "in_progress" to "complete","work_completed" to "rework","rework_requested" to "start","work_completed" to "close")
  for((state,op) in steps){
   assertTrue(maintenanceActionVisible("n5_maintenance_"+op,state,false))
   assertEquals(state=="work_completed",maintenanceActionVisible("n5_maintenance_close",state,false))
   assertFalse(maintenanceActionVisible("n5_maintenance_"+op,"closed",true))
  }
 }
 @Test fun quoteAndRoleRemainIndependent(){
  val approve="n5_maintenance_quote_approve"
  assertFalse(maintenanceActionVisible(approve,"assigned",false))
  assertTrue(maintenanceActionVisible(approve,"assigned",true))
  assertFalse(b5PageAllowed("concierge",approve))
  assertFalse(b5PageAllowed("manager","n5_maintenance_close"))
  assertFalse(b5PageAllowed("tenant","n5_maintenance_assign"))
 }
}
