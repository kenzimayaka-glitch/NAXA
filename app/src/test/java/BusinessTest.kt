package cm.naxa.btp
import org.junit.Test
import org.junit.Assert.*
class BusinessTest{
 val first=propose(emptyList(),"a",0,listOf("Est","Ciment","Sacs","20","BR1","8"))
 @Test fun sequence(){
  var h=listOf(first)
  h=h+listOf(propose(h,"a",1,listOf("14","BS1","Dalle")))
  assertTrue(balanceText(h).isNotBlank())
  h=h+listOf(propose(h,"a",2,listOf("2","Ouest","BT1")))
  assertTrue(balanceText(h).isNotBlank())
  h=h+listOf(propose(h,"a",3,listOf("3","INV1")))
  assertTrue(balanceText(h).isNotBlank())
  h=h+listOf(propose(h,"a",4,listOf("BT1","PR1")))
  assertTrue(balanceText(h).isNotBlank())
  h=h+listOf(propose(h,"a",5,listOf("4","BR2")))
  assertTrue(balanceText(h).isNotBlank())
  assertEquals(catalogue.size,h.size)
 }
 @Test fun invalidTransition(){assertTrue(runCatching{propose(listOf(first),"a",1,listOf("21","BS2","Zone A"))}.isFailure)}
 @Test fun unknownParent(){assertTrue(runCatching{propose(listOf(first),"b",1,listOf("14","BS1","Dalle"))}.isFailure)}
 @Test fun replay(){val h=listOf(first);val event=propose(h,"a",1,listOf("14","BS1","Dalle"));assertTrue(runCatching{propose(listOf(first,event),"a",1,event.drop(3))}.isFailure)}
 @Test fun summary(){
  val h=listOf(first)
  assertTrue(balanceText(h).contains("20 Sacs"))
 }

 @Test fun followUp(){
  val id="demo"
  var rows:Journal=emptyList()
  rows=rows+listOf(propose(rows,id,0,listOf("Est","Ciment","Sacs","20","BR1","8")))
  rows=rows+listOf(propose(rows,id,1,listOf("14","BS1","Dalle")))
  rows=rows+listOf(propose(rows,id,2,listOf("2","Ouest","BT1")))
  rows=rows+listOf(propose(rows,id,3,listOf("3","INV1")))
  rows=rows+listOf(propose(rows,id,4,listOf("BT1","PR1")))
  rows=rows+listOf(propose(rows,id,5,listOf("4","BR2")))
  val info=attention(rows,java.time.LocalDateTime.parse("2027-02-02T09:00"))
  assertTrue(info.flags[0])
  assertTrue(info.note.isNotBlank())
 }
}