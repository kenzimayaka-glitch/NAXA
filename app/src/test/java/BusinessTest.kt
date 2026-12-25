package cm.naxa.logistics
import org.junit.Test
import org.junit.Assert.*
class BusinessTest{
 val first=propose(emptyList(),"a",0,listOf("Douala","Yaoundé","2099-05-01","08:30","BUS1","24","5000"))
 @Test fun sequence(){
  var h=listOf(first)
  h=h+listOf(propose(h,"a",1,listOf("1,2","GR1","2")))
  assertTrue(balanceText(h).isNotBlank())
  h=h+listOf(propose(h,"a",2,listOf("GR1","Report")))
  assertTrue(balanceText(h).isNotBlank())
  h=h+listOf(propose(h,"a",3,listOf("Indisponible")))
  assertTrue(balanceText(h).isNotBlank())
  assertEquals(catalogue.size,h.size)
 }
 @Test fun invalidTransition(){assertTrue(runCatching{propose(listOf(first),"a",1,listOf("1,1","GR2","2"))}.isFailure)}
 @Test fun unknownParent(){assertTrue(runCatching{propose(listOf(first),"b",1,listOf("1,2","GR1","2"))}.isFailure)}
 @Test fun replay(){val h=listOf(first);val event=propose(h,"a",1,listOf("1,2","GR1","2"));assertTrue(runCatching{propose(listOf(first,event),"a",1,event.drop(3))}.isFailure)}
 @Test fun summary(){
  val h=listOf(first)
  assertTrue(balanceText(h).contains("24 places"))
 }

 @Test fun followUp(){
  val id="demo"
  var rows:Journal=emptyList()
  rows=rows+listOf(propose(rows,id,0,listOf("Douala","Yaoundé","2099-05-01","08:30","BUS1","24","5000")))
  rows=rows+listOf(propose(rows,id,1,listOf("1,2","GR1","2")))
  rows=rows+listOf(propose(rows,id,2,listOf("GR1","Report")))
  rows=rows+listOf(propose(rows,id,3,listOf("Indisponible")))
  val info=attention(rows,java.time.LocalDateTime.parse("2027-02-02T09:00"))
  assertTrue(info.flags[2])
  assertTrue(info.note.isNotBlank())
 }
}