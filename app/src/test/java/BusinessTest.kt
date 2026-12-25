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

 @Test fun occupiedSeatsUseNumericIdentity(){
  val group=propose(listOf(first),"a",1,listOf("01,2","G1","2"))
  assertEquals(setOf("1","2"),occupied(listOf(first,group)))
  assertTrue(runCatching{propose(listOf(first,group),"a",1,listOf("1","G2","1"))}.isFailure)
  val cancelled=propose(listOf(first,group),"a",2,listOf("G1","Retrait"))
  assertTrue(occupied(listOf(first,group,cancelled)).isEmpty())
 }

 @Test fun correctionPreservesDocumentAndImmutableFields(){
  val rows=listOf(first)
  val field=requireNotNull(correctionField(first))
  val input="BUS-ACCESS-42"
  val change=correctedDraft(rows,"a",input).single()
  assertEquals("a",change[1])
  assertEquals(first[0],change[0])
  assertEquals(first.drop(3).toMutableList().apply{set(field,input)},change.drop(3))
  assertTrue(runCatching{correctedDraft(rows,"a","")}.isFailure)
  assertTrue(runCatching{correctedDraft(rows,"a",first[3+field])}.isFailure)
  assertTrue(runCatching{correctedDraft(rows,"b",input)}.isFailure)
  assertEquals(first,rows.single())
 }

 @Test fun reselectSeatsWithoutChangingPassengers(){
  val line=propose(listOf(first),"a",1,listOf("1,2","G1","2"))
  val all=listOf(first,line)
  assertTrue(runCatching{correctedDraft(all,"a","3")}.isFailure)
  assertTrue(runCatching{correctedDraft(all,"a","3,03")}.isFailure)
  val changed=correctedDraft(all,"a","3,4")
  assertEquals(first,changed.first())
  assertEquals(listOf("3,4","G1","2"),changed.last().drop(3))
 }
}
