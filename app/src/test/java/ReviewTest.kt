package cm.naxa.finance

import org.junit.Test
import org.junit.Assert.*

class ReviewTest{
 @Test fun partialStatementCannotHideExcess(){
  val extra=h+listOf(listOf("3","a","t","R3","1"))
  assertTrue(runCatching{point("R1|3000",extra)}.isFailure)
  assertTrue(runCatching{point("R1|3000",h+listOf(listOf("2","a","t","A2","1")))}.isFailure)
  assertTrue(point("R1|3000").contains("Non pointés · R2"))
 }
 @Test fun unselectedLineMustBelongToTheInvoice(){
  val alien=h.dropLast(1)+listOf(h.last().toMutableList().apply{set(1,"b")})
  assertTrue(runCatching{point("R1|3000",alien)}.isFailure)
  assertTrue(runCatching{point("R1|3000",h,h+listOf(listOf("3","b","t"," r2 ","1")))}.isFailure)
  assertTrue(runCatching{point("R1|3000",h,h.dropLast(1))}.isFailure)
 }

 val h=listOf(listOf("0","a","t","DV1","Client","10000","1000","v1","2099-01-01"),listOf("1","a","t","F1"),listOf("2","a","t","A1","1500"),listOf("3","a","t","R1","3000"),listOf("3","a","t","R2","6500"))
 fun point(input:String,folder:Journal=h,all:Journal=folder)=review(folder,all,listOf(input))
 @Test fun allMatchedAfterCredit(){assertTrue(point("r1 | 3000\nR2|6500").contains("Reste à justifier · 0 XAF"))}
 @Test fun partialAndPending(){
  val s=point("R2 | 6500")
  assertTrue(s.contains("Reste à justifier · 3000 XAF"))
  assertTrue(s.contains("Non pointés · R1"))
 }
 @Test fun rejectDuplicateAmountOrMissingReference(){
  for(bad in listOf("R1|3000\nr1|3000","R3 | 4000","R1|3001","|0","R1|","R1"))assertTrue(runCatching{point(bad)}.isFailure)
 }
 @Test fun noCrossAllocation(){
  val all=h+listOf(listOf("3","b","t","R3","2000"))
  assertTrue(runCatching{point("R3|2000",h,all)}.isFailure)
 }
 @Test fun refusedIfDisputedOrExcess(){
  assertTrue(runCatching{point("R1|3000",h+listOf(listOf("4","a","t")))}.isFailure)
  assertTrue(runCatching{point("R1|3000\nR2|6500",h+listOf(listOf("2","a","t","A2","1")))}.isFailure)
 }

 @Test fun oneLedgerLineCannotBeCountedTwiceViaCaseAliases(){
  val entries=h.take(3)+listOf(listOf("3","a","t","PI01","3000"))
  assertTrue(runCatching{point("PI01|3000\nPı01|3000",entries)}.isFailure)
  assertTrue(runCatching{point("PI01|3000\nPi01|3000",entries)}.isFailure)
  assertTrue(point(" pi01 | 3000",entries).contains("Reste à justifier · 6500 XAF"))
 }
 @Test fun rejectAmbiguousReferenceAcrossJournals(){
  val entries=h+listOf(listOf("3","b","t"," r1 ","3000"))
  assertTrue(runCatching{point("R1 | 3000",h,entries)}.isFailure)
 }
}
