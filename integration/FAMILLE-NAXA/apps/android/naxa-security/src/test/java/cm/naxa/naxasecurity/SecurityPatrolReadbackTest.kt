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
 private val first=PatrolVisit("p","a",1,"Nord")
 private val second=PatrolVisit("p","a",2,"Sud")
 @Test fun visitOrderRejectsGapsAndDuplicates(){
  assertEquals(listOf(first,second),validatedVisits("p","a",2,listOf(second,first)))
  assertNull(validatedVisits("p","a",2,listOf(second)))
  assertNull(validatedVisits("p","a",2,listOf(first,first)))
  assertNull(validatedVisits("p","a",1,listOf(first,second)))
 }
 @Test fun visitScopeAndAgentMustMatch(){
  assertNull(validatedVisits("q","a",2,listOf(first)))
  assertNull(validatedVisits("p","b",2,listOf(first)))
  assertNull(validatedVisits("p","a",2,listOf(first.copy(note=" "))))
 }
 @Test fun declarationNeedsSameNoteIndexAndServerCount(){
  assertTrue(visitConfirmed(listOf(first),1,1,"Nord"))
  assertFalse(visitConfirmed(listOf(first),1,1,"Sud"))
  assertFalse(visitConfirmed(listOf(first),0,1,"Nord"))
  assertFalse(visitConfirmed(emptyList(),1,1,"Nord"))
  assertFalse(visitConfirmed(listOf(first,second),2,1,"Nord"))
 }
}
