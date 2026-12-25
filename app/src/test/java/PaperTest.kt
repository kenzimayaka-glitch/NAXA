package cm.naxa.btp

import org.junit.Test
import org.junit.Assert.*

class PaperTest{
 val id="a"
 val input=listOf("PV-712","TR712","30","120")
 val h:Journal=run{
  var rows:Journal=emptyList()
  rows=rows+listOf(propose(rows,id,0,listOf("TestEst","Argile","kg","130","BE712","3")))
  rows=rows+listOf(propose(rows,id,2,listOf("30","TestNord","TR712")))
  rows=rows+listOf(propose(rows,id,3,listOf("95","INV712")))
  rows
 }
 @Test fun previewAndSourceUnchanged(){
  val before=h.map{it.toList()}
  assertTrue(paperSummary(h,id,input).contains("3600 XAF"))
  assertTrue(runCatching{paperSummary(h,id,listOf("PV-712","TR712","31","120"))}.isFailure)
  assertEquals(before,h)
 }
 @Test fun sourceControls(){
  val arrival=h+listOf(propose(h,id,4,listOf("TR712","AC-9")))
  assertTrue(paperSummary(arrival,id,input).contains("AC-9"))
  assertFalse(paperSummary(arrival,id,input).contains("En transit"))
  assertTrue(runCatching{paperSummary(h,id,input.toMutableList().apply{set(1,"TR713")})}.isFailure)
  assertTrue(runCatching{paperSummary(h,id,input.toMutableList().apply{set(3,"0")})}.isFailure)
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
