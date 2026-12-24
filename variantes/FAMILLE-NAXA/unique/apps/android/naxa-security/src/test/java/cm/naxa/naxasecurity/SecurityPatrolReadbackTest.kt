package cm.naxa.naxasecurity
import org.junit.Assert.*
import org.junit.Test

class SecurityPatrolReadbackTest {
 @Test fun assignedAgentCanStartThenSubmitButCannotReview() {
  assertEquals("patrol_start",nativeFieldChoices("patrol","planned",true).single().op)
  assertEquals(listOf("patrol_check","patrol_submit"),nativeFieldChoices("patrol","running",true).map{it.op})
  assertTrue(nativeFieldChoices("patrol","submitted",true).isEmpty())
  assertEquals("patrol_review",nativeFieldChoices("patrol","submitted",false).single().op)
 }
 @Test fun wrongTargetOrStaleStateNeverConfirms() {
  assertFalse(patrolReadbackMatches("b","a","submitted","submitted","",null))
  assertFalse(patrolReadbackMatches("a","a","running","submitted","",null))
  assertTrue(patrolReadbackMatches("a","a","submitted","submitted","",null))
 }
 @Test fun administrativeClosureRequiresExactReviewer() {
  assertFalse(patrolReadbackMatches("a","a","reviewed","reviewed","other","manager"))
  assertTrue(patrolReadbackMatches("a","a","reviewed","reviewed","manager","manager"))
 }
}
