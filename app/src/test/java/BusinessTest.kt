package cm.naxa.collect
import org.junit.Test
import org.junit.Assert.*
class BusinessTest{
 val first=propose(emptyList(),"a",0,listOf("C1","2026-12-20","À rappeler","Téléphone","2026-12-28"))
 @Test fun sequence(){
  var h=listOf(first)
  h=h+listOf(propose(h,"a",1,listOf("5000","2026-12-29","Oui")))
  assertTrue(balanceText(h).isNotBlank())
  h=h+listOf(propose(h,"a",2,listOf("Disponibilité","Reporter","Superviseur")))
  assertTrue(balanceText(h).isNotBlank())
  h=h+listOf(propose(h,"a",3,listOf("2026-12-30","Indisponible")))
  assertTrue(balanceText(h).isNotBlank())
  assertEquals(catalogue.size,h.size)
 }
 @Test fun invalidTransition(){assertTrue(runCatching{propose(listOf(first),"a",1,listOf("0","2026-12-31","Non"))}.isFailure)}
 @Test fun unknownParent(){assertTrue(runCatching{propose(listOf(first),"b",1,listOf("5000","2026-12-29","Oui"))}.isFailure)}
 @Test fun replay(){val h=listOf(first);val event=propose(h,"a",1,listOf("5000","2026-12-29","Oui"));assertTrue(runCatching{propose(listOf(first,event),"a",1,event.drop(3))}.isFailure)}
 @Test fun summary(){
  val h=listOf(first)
  assertTrue(balanceText(h).contains("2026-12-28"))
 }

 @Test fun followUp(){
  val id="demo"
  var rows:Journal=emptyList()
  rows=rows+listOf(propose(rows,id,0,listOf("C1","2026-12-20","À rappeler","Téléphone","2026-12-28")))
  rows=rows+listOf(propose(rows,id,1,listOf("5000","2026-12-29","Oui")))
  rows=rows+listOf(propose(rows,id,2,listOf("Disponibilité","Reporter","Superviseur")))
  rows=rows+listOf(propose(rows,id,3,listOf("2026-12-30","Indisponible")))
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

 @Test fun sameDayNormalizesClientAndChecksChannel(){
  val duplicate=first.drop(3).toMutableList().apply{set(0," c1 ")}
  assertTrue(runCatching{propose(listOf(first),"b",0,duplicate)}.isFailure)
  val otherDay=duplicate.toMutableList().apply{set(1,"2026-12-21")}
  assertEquals("b",propose(listOf(first),"b",0,otherDay)[1])
  assertTrue(runCatching{propose(emptyList(),"a",0,duplicate.apply{set(3,"Autre")})}.isFailure)
  assertTrue(runCatching{propose(listOf(first),"a",1,listOf("100","2026-12-22","?"))}.isFailure)
 }

 @Test fun correctionPreservesDocumentAndImmutableFields(){
  val rows=listOf(first)
  val field=requireNotNull(correctionField(first))
  val input="C-ACCESS-42"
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
