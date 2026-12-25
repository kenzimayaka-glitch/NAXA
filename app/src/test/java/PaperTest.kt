package cm.naxa.collect

import org.junit.Test
import org.junit.Assert.*

class PaperTest{
 val id="a"
 val input=listOf("BD-772","5000","1000x3 500x4")
 val h:Journal=run{
  var rows:Journal=emptyList()
  rows=rows+listOf(propose(rows,id,0,listOf("CLIENT772","2026-12-21","Visite","SMS","2026-12-28")))
  rows=rows+listOf(propose(rows,id,1,listOf("5000","2026-12-29","Oui")))
  rows
 }
 @Test fun previewAndSourceUnchanged(){
  val before=h.map{it.toList()}
  assertTrue(paperSummary(h,id,input).contains("7 coupures"))
  assertTrue(runCatching{paperSummary(h,id,listOf("BD-772","5000","1000x3 500x3"))}.isFailure)
  assertEquals(before,h)
 }
 @Test fun sourceControls(){
  fun reject(value:String)=assertTrue(runCatching{paperSummary(h,id,input.take(2)+value)}.isFailure)
  reject("1000x2 1000x3")
  reject("3000x1 2000x1")
  reject("1000x0")
  reject("1000x2 5000x1")
  assertTrue(paperSummary(h,id,listOf("BD2","2000","1000×2")).contains("2000 XAF"))
  assertTrue(decisionSummary(h).contains("Aucun encaissement"))
 }
 @Test fun duplicateAcrossFoldersAndCase(){
  val first=addPaper(emptyList(),h,id,input)
  val twin=h.map{it.toMutableList().apply{set(1,"b")}}
  val duplicate=input.toMutableList().apply{set(0," "+input.first().lowercase()+" ")}
  assertTrue(runCatching{addPaper(first,twin,"b",duplicate)}.isFailure)
  assertTrue(runCatching{addPaper(first,h,id,input)}.isFailure)
  val equivalent=listOf("BD-999","5000","500×4   1000X3")
  assertTrue(paperSummary(h,id,equivalent).contains("7 coupures"))
  assertTrue(runCatching{addPaper(first,h,id,equivalent)}.isFailure)
  assertEquals(2,addPaper(first,h,id,listOf("BD-999","5000","5000x1")).size)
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
