package cm.naxa.logistics

import org.junit.Test
import org.junit.Assert.*

class PaperTest{
 val id="a"
 val input=listOf("ET-772","GR772","23","18")
 val h:Journal=run{
  var rows:Journal=emptyList()
  rows=rows+listOf(propose(rows,id,0,listOf("Yaoundé","Douala","2099-05-01","09:30","BUS772","24","5000")))
  rows=rows+listOf(propose(rows,id,1,listOf("1,23","GR772","2")))
  rows
 }
 @Test fun previewAndSourceUnchanged(){
  val before=h.map{it.toList()}
  assertTrue(paperSummary(h,id,input).contains("18 kg"))
  assertTrue(runCatching{paperSummary(h,id,listOf("ET-772","GR772","22","18"))}.isFailure)
  assertEquals(before,h)
 }
 @Test fun sourceControls(){
  val released=h+listOf(propose(h,id,2,listOf("GR772","Libéré")))
  val cancelled=h+listOf(propose(h,id,3,listOf("Annulation")))
  assertTrue(runCatching{paperSummary(released,id,input)}.isFailure)
  assertTrue(runCatching{paperSummary(cancelled,id,input)}.isFailure)
  assertTrue(runCatching{paperSummary(h,id,input.toMutableList().apply{set(3,"0")})}.isFailure)
  assertTrue(paperSummary(h,id,input.toMutableList().apply{set(2,"01")}).contains("siège 1"))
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
