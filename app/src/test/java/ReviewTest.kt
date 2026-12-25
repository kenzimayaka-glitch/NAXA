package cm.naxa.btp

import org.junit.Test
import org.junit.Assert.*

class ReviewTest{
 @Test fun varianceRemainsVisibleUntilNextCount(){
  val h=sample+listOf(listOf("5","a","t","3","BR2"))
  assertTrue(attention(h).flags[2])
  assertTrue(decisionSummary(h).contains("Écart observé · -2 kg"))
  assertTrue(balanceText(h).startsWith("68 kg"))
  val counted=h+listOf(propose(h,"a",3,listOf("68","I2")))
  assertFalse(attention(counted).flags[2])
  assertTrue(balanceText(counted).startsWith("68 kg"))
 }
 @Test fun referenceWithOuterSpacesIsNotNew(){
  assertTrue(runCatching{propose(sample,"a",5,listOf("30"," be1 "))}.isFailure)
  assertTrue(runCatching{propose(sample,"a",3,listOf("30"," t1 "))}.isFailure)
  assertEquals("I2",propose(sample,"a",3,listOf("30","I2")).last())
 }

 val start=listOf("0","a","t","Nord","Ciment","kg","100","BE1","4")
 val sample=listOf(start,listOf("2","a","t","30","Sud","T1"),listOf("3","a","t","68","I1"),listOf("1","a","t","5","BS1","Zone A"))
 fun show(h:Journal,value:String="1000")=review(h,h,listOf(value))
 @Test fun valuationExcludesTransfers(){
  val r=show(sample)
  assertTrue(r.contains("65 kg · 65000 XAF"))
  assertTrue(r.contains("30 kg · 30000 XAF"))
 }
 @Test fun historicalVarianceSurvivesSubsequentMovements(){
  val r=show(sample)
  assertTrue(r.contains("attendu 70 kg"))
  assertTrue(r.contains("-2 kg · -2000 XAF"))
 }
 @Test fun deliveredLeavesTransitOnce(){
  val r=show(sample+listOf(listOf("4","a","t","T1","RE")))
  assertTrue(r.contains("En transit · 0 kg · 0 XAF"))
  assertTrue(r.contains("Disponible · 65 kg"))
 }
 @Test fun exactXafWithoutOverflow(){
  val row=start.toMutableList().apply{set(6,"999999999999")}
  assertTrue(show(listOf(row),"999999999999").contains("999999999998000000000001 XAF"))
 }
 @Test fun rejectInvalidUnitCost(){
  listOf("0","-1","1.50","1000000000000").forEach{assertTrue(runCatching{show(sample,it)}.isFailure)}
 }
}
