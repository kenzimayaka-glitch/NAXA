package cm.naxa.logistics

import org.junit.Test
import org.junit.Assert.*

class ReviewTest{
 @Test fun correctionChangesTheActualSetOfSeats(){
  for(s in listOf("28,1","01,028","028,01")){
   assertTrue(runCatching{correctedDraft(h,"a",s)}.isFailure)
  }
  val changed=correctedDraft(h,"a","1,27")
  assertEquals(setOf("1","27"),occupied(changed))
  assertEquals("G1",changed.last()[4])
  assertEquals(setOf("1","28"),occupied(h))
 }
 @Test fun confirmPassengerCountAndRouteBeforeSaving(){
  assertTrue(runCatching{propose(h,"a",1,listOf("2","G2","001"))}.isFailure)
  assertTrue(runCatching{propose(emptyList(),"b",0,root.drop(3).toMutableList().apply{set(0," Douala ")})}.isFailure)
  assertEquals("2",propose(h,"a",1,listOf("2","G2","1"))[3])
 }

 val root=listOf("0","a","t","Bafoussam","Douala","2099-05-10","23:45","A","32","5000")
 val h=listOf(root,listOf("1","a","t","1,28","G1","2"))
 fun other(date:String,time:String)=root.toMutableList().apply{set(1,"b");set(5,date);set(6,time);set(7,"B")}
 fun inspect(extra:Journal=emptyList(),cap:String="32")=review(h,h+extra,listOf(" b ",cap,"60"))
 @Test fun seatsMustBeReassigned(){assertTrue(inspect(cap="15").contains("sièges 28"))}
 @Test fun rejectCapacity(){
  for(s in listOf("1","0","81","a"))assertTrue(runCatching{inspect(cap=s)}.isFailure)
 }
 @Test fun adjacentDayOverlap(){
  assertTrue(runCatching{inspect(listOf(other("2099-05-11","00:30")))}.isFailure)
  assertTrue(runCatching{inspect(listOf(other("2099-05-10","23:15")))}.isFailure)
 }
 @Test fun exactIntervalAndCancelled(){
  assertTrue(inspect(listOf(other("2099-05-11","00:45"))).contains("compatibles"))
  assertTrue(inspect(listOf(other("2099-05-11","00:00"),listOf("3","b","t","Annulé"))).contains("compatibles"))
 }
 @Test fun ignoredReleasedGroupAndClosedTrip(){
  val next=h+listOf(listOf("2","a","t","G1","Retrait"))
  assertTrue(review(next,next,listOf("B","10","90")).contains("0 sur 10"))
  assertTrue(runCatching{review(next+listOf(listOf("3","a","t")),next,listOf("B","10","90"))}.isFailure)
 }
}
