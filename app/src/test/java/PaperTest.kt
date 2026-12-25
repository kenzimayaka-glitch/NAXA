package cm.naxa.finance

import org.junit.Test
import org.junit.Assert.*

class PaperTest{
 val id="a"
 val input=listOf("EX-772","PI772","1500","2026-12-22")
 val h:Journal=run{
  var rows:Journal=emptyList()
  rows=rows+listOf(propose(rows,id,0,listOf("DV772","Client","1500","300","V1","2099-12-31")))
  rows=rows+listOf(propose(rows,id,1,listOf("FA772","2026-12-21","2027-01-31")))
  rows=rows+listOf(propose(rows,id,2,listOf("AV772","300","Retour")))
  rows=rows+listOf(propose(rows,id,3,listOf("PI772","1500","2026-12-22")))
  rows
 }
 @Test fun previewAndSourceUnchanged(){
  val before=h.map{it.toList()}
  assertTrue(paperSummary(h,id,input).contains("1500 XAF"))
  assertTrue(runCatching{paperSummary(h,id,listOf("EX-772","PI772","1500","2026-12-23"))}.isFailure)
  assertEquals(before,h)
 }
 @Test fun sourceControls(){
  assertTrue(runCatching{paperSummary(h,id,input.toMutableList().apply{set(2,"1501")})}.isFailure)
  assertTrue(runCatching{paperSummary(h,id,input.toMutableList().apply{set(1,"PI771")})}.isFailure)
  val contested=h+listOf(propose(h,id,4,listOf("Motif","Agent")))
  assertTrue(runCatching{paperSummary(contested,id,input)}.isFailure)
  assertTrue(paperSummary(h,id,input.toMutableList().apply{set(1,"pi772")}).contains("PI772"))
 }
 @Test fun duplicateAcrossFoldersAndCase(){
  val first=addPaper(emptyList(),h,id,input)
  val twin=h.map{it.toMutableList().apply{set(1,"b")}}
  val duplicate=input.toMutableList().apply{set(0," "+input.first().lowercase()+" ")}
  assertTrue(runCatching{addPaper(first,twin,"b",duplicate)}.isFailure)
  assertTrue(runCatching{addPaper(first,h,id,input)}.isFailure)
  assertEquals(1,first.size)
 }
 @Test fun cancellationIsScopedAndReissueKeepsHistory(){
  val first=addPaper(emptyList(),h,id,input)
  val record=first.single()[2]
  assertTrue(runCatching{retirePaper(first,"b",record)}.isFailure)
  val closed=retirePaper(first,id,record)
  assertTrue(runCatching{retirePaper(closed,id,record)}.isFailure)
  val next=addPaper(closed,h,id,input)
  assertEquals(2,next.size)
  assertNotEquals(record,next.last()[2])
  assertEquals(input,next.first().drop(5))
  assertEquals(1,next.count{it[4].isEmpty()})
 }
 @Test fun refuseInvalidDataOrMissingLedger(){
  assertTrue(runCatching{paperSummary(h,"b",input)}.isFailure)
  assertTrue(runCatching{paperSummary(h,id,input.drop(1))}.isFailure)
  assertTrue(runCatching{paperSummary(h,id,input.toMutableList().apply{set(0,"a\nb")})}.isFailure)
  assertTrue(runCatching{addPaper(listOf(listOf("corrupt")),h,id,input)}.isFailure)
 }
}
