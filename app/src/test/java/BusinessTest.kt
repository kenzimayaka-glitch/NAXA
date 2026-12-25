package cm.naxa.finance
import org.junit.Test
import org.junit.Assert.*
class BusinessTest{
 val first=propose(emptyList(),"a",0,listOf("DEV1","Alpha","10000","1925","V1","2099-12-31"))
 @Test fun sequence(){
  var h=listOf(first)
  h=h+listOf(propose(h,"a",1,listOf("FAC1","2026-12-25","2027-01-31")))
  assertTrue(balanceText(h).isNotBlank())
  h=h+listOf(propose(h,"a",2,listOf("AV1","1000","Retour")))
  assertTrue(balanceText(h).isNotBlank())
  h=h+listOf(propose(h,"a",3,listOf("REG1","2000","2026-12-26")))
  assertTrue(balanceText(h).isNotBlank())
  h=h+listOf(propose(h,"a",4,listOf("Quantité","Alice")))
  assertTrue(balanceText(h).isNotBlank())
  assertEquals(catalogue.size,h.size)
 }
 @Test fun invalidTransition(){assertTrue(runCatching{propose(listOf(first),"a",1,listOf("F2","2026-12-31","2026-01-01"))}.isFailure)}
 @Test fun unknownParent(){assertTrue(runCatching{propose(listOf(first),"b",1,listOf("FAC1","2026-12-25","2027-01-31"))}.isFailure)}
 @Test fun replay(){val h=listOf(first);val event=propose(h,"a",1,listOf("FAC1","2026-12-25","2027-01-31"));assertTrue(runCatching{propose(listOf(first,event),"a",1,event.drop(3))}.isFailure)}
 @Test fun summary(){
  val h=listOf(first)
  assertTrue(balanceText(h).contains("11925"))
 }

 @Test fun followUp(){
  val id="demo"
  var rows:Journal=emptyList()
  rows=rows+listOf(propose(rows,id,0,listOf("DEV1","Alpha","10000","1925","V1","2099-12-31")))
  rows=rows+listOf(propose(rows,id,1,listOf("FAC1","2026-12-25","2027-01-31")))
  rows=rows+listOf(propose(rows,id,2,listOf("AV1","1000","Retour")))
  rows=rows+listOf(propose(rows,id,3,listOf("REG1","2000","2026-12-26")))
  rows=rows+listOf(propose(rows,id,4,listOf("Quantité","Alice")))
  val info=attention(rows,java.time.LocalDateTime.parse("2027-02-02T09:00"))
  assertTrue(info.flags[1])
  assertTrue(info.note.isNotBlank())
 }
}