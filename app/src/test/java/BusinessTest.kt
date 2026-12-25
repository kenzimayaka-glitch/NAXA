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

 @Test fun independentBooksKeepConflictsAndStopOnRevocation(){
  val second=first.toMutableList().apply{set(1,"b")}
  val rows=listOf(first,second)
  val progress=syncIndependentBooks(rows){line,_->
   if(line[1]=="a")throw RemoteFailure(409)
  }
  assertEquals(setOf("a"),progress.conflicts)
  assertEquals(1,progress.confirmed)
  var n=0
  val denial=runCatching{syncIndependentBooks(rows){_,_->n++;throw RemoteFailure(403)}}.exceptionOrNull()
  assertTrue(denial is RemoteFailure)
  assertEquals(1,n)
 }

 @Test fun receivedInventoryCanBeSpentOnlyOnce(){
  val ledger=mutableListOf(first)
  ledger+=propose(ledger,"a",2,listOf("8","Ouest","T1"))
  assertTrue(inventory(ledger).unassigned.isEmpty())
  assertTrue(balanceText(inventory(ledger).history.getValue("a")).startsWith("12 Sacs"))
  ledger+=propose(ledger,"a",4,listOf("T1","Preuve"))
  assertEquals(8L,inventory(ledger).unassigned.single().amount)
  assertTrue(runCatching{propose(ledger,"a",4,listOf("T1","Bis"))}.isFailure)
  assertTrue(runCatching{propose(ledger,"b",0,listOf("Ouest","Ciment","kg","0","B2","0"))}.isFailure)
  ledger+=propose(ledger,"b",0,listOf("Ouest","Ciment","Sacs","0","B2","0"))
  assertTrue(inventory(ledger).unassigned.isEmpty())
  assertTrue(balanceText(inventory(ledger).history.getValue("b")).startsWith("8 Sacs"))
  ledger+=propose(ledger,"b",1,listOf("8","OUT","Chape"))
  assertTrue(runCatching{propose(ledger,"b",1,listOf("1","OUT2","Chape"))}.isFailure)
  ledger+=propose(ledger,"a",2,listOf("2","ouest","T2"))
  ledger+=propose(ledger,"a",4,listOf("T2","Preuve2"))
  assertTrue(balanceText(inventory(ledger).history.getValue("b")).startsWith("2 Sacs"))
  val order=mutableListOf<String>()
  syncIndependentBooks(ledger){line,seq->order.add(line[1]+seq)}
  assertEquals(listOf("a1","a2","a3","b1","b2","a4","a5"),order)
 }

 @Test fun correctionPreservesDocumentAndImmutableFields(){
  val rows=listOf(first)
  val field=requireNotNull(correctionField(first))
  val input="BN-ACCESS-42"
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
