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

 @Test fun independentBooksKeepConflictsAndStopOnRevocation(){
  val second=first.toMutableList().apply{set(1,"b")}
  val rows=listOf(first,second)
  val progress=syncIndependentBooks(rows){
   if(it.first()[1]=="a")throw RemoteFailure(409)
   it.size
  }
  assertEquals(setOf("a"),progress.conflicts)
  assertEquals(1,progress.confirmed)
  var n=0
  val denial=runCatching{syncIndependentBooks(rows){n++;throw RemoteFailure(403)}}.exceptionOrNull()
  assertTrue(denial is RemoteFailure)
  assertEquals(1,n)
 }

 @Test fun referencesSpanDocumentsButDoNotConsumeDisputeReasons(){
  val quote=first.drop(3).toMutableList().apply{set(0," dev1 ")}
  assertTrue(runCatching{propose(listOf(first),"b",0,quote)}.isFailure)
  val ledger=mutableListOf(first)
  ledger+=propose(ledger,"a",1,listOf("FAC1","2026-12-25","2027-01-31"))
  ledger+=propose(ledger,"a",4,listOf("D2","Agent"))
  assertTrue(runCatching{propose(ledger,"b",0,quote.apply{set(0,"fac1")})}.isFailure)
  assertEquals("b",propose(ledger,"b",0,quote.apply{set(0,"D2")})[1])
 }

 @Test fun correctionPreservesDocumentAndImmutableFields(){
  val rows=listOf(first)
  val field=requireNotNull(correctionField(first))
  val input="Q-ACCESS-42"
  val change=correctedDraft(rows,"a",input).single()
  assertEquals("a",change[1])
  assertEquals(first[0],change[0])
  assertEquals(first.drop(3).toMutableList().apply{set(field,input)},change.drop(3))
  assertTrue(runCatching{correctedDraft(rows,"a","")}.isFailure)
  assertTrue(runCatching{correctedDraft(rows,"a",first[3+field])}.isFailure)
  assertTrue(runCatching{correctedDraft(rows,"b",input)}.isFailure)
  assertEquals(first,rows.single())
 }
}
