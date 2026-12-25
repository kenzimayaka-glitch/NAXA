package cm.naxa.grillad

import org.junit.Assert.*
import org.junit.Test

class TeamBonusReceiptTest {
 private val a="00000000-0000-4000-8000-000000000001"
 private val b="00000000-0000-4000-8000-000000000002"
 private val month="2028-02-01"

 @Test fun ruleIsBoundToTheFirstOfTheRequestedMonth(){
  assertTrue(validBonusMonth(month))
  for(id in listOf("2028-02-29","2028-02-02","2027-13-01","2027-2-01","2027-02-29","2100-02-01"))
   assertFalse(validBonusMonth(id))
  assertTrue(runCatching{checkedBonus(month,"2028-03-01",1,51,listOf(a,b))}.isFailure)
  assertEquals(BonusRule(0,null,emptySet()),checkedBonus(month,month,0,null,null))
 }

 @Test fun compareAllBeneficiariesPoolAndNextRevision(){
  assertTrue(matchesGrilladAward(a,5001L,a,5001,"approved"))
  assertFalse(matchesGrilladAward(a,5001L,b,5001,"approved"))
  assertFalse(matchesGrilladAward(a,5001L,a,"5001","approved"))
  assertFalse(matchesGrilladAward(a,5001L,a,5000L,"approved"))
  assertFalse(matchesGrilladAward(a,5001L,a,5001,"ready"))
  val expected=BonusRule(3,10001L,setOf(a,b))
  assertEquals(expected,checkedBonus(month,month,3,10001,listOf(b,a)))
  assertNotEquals(expected,checkedBonus(month,month,2,10001,listOf(b,a)))
  assertNotEquals(expected,checkedBonus(month,month,3,10000,listOf(b,a)))
  assertNotEquals(expected,checkedBonus(month,month,3,10001,listOf(a)))
 }

 @Test fun forbidSilentCoercionAndMissingMembers(){
  for(members in listOf(listOf(a,a),emptyList(),listOf("invalid"),List(101){a},null))
   assertTrue(runCatching{checkedBonus(month,month,1,5,members)}.isFailure)
  for(sum in listOf(null,"10",-1,1.5,1000000001L))assertTrue(runCatching{checkedBonus(month,month,1,sum,listOf(a))}.isFailure)
  for(rev in listOf(null,"1",-1,0))assertTrue(runCatching{checkedBonus(month,month,rev,1,listOf(a))}.isFailure)
 }
}
