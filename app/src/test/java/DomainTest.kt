package cm.naxa.btp

import org.junit.Test
import org.junit.Assert.*
class DomainTest {
 val valid=listOf("Alpha","B","Coulage","4","8")
 @Test fun nominal(){assertEquals("32 h-personnes",summary(valid))}
 @Test fun missing(){valid.indices.forEach{i->assertNull(summary(valid.toMutableList().apply{set(i," ")}))}}
 @Test fun amount(){listOf("0","-1","x").forEach{bad->assertNull(summary(valid.dropLast(1)+bad))}}
 @Test fun rule(){assertNull(summary(valid.toMutableList().apply{set(4,"25")}))}

 val complete=listOf("Alpha","B","Coulage","4","8","2026-12-24","Pluie","Est")
 @Test fun legacy(){val r=migrate(valid,0);assertEquals(valid,r.take(5));assertEquals(r,migrate(r,0))}
 @Test fun missingDetails(){assertNull(review(complete.dropLast(1)+""))}
 @Test fun invalid(){assertNull(review(complete.toMutableList().apply{set(5,"2026-02-30")}))}
 @Test fun history(){
  val a=revision(emptyList(),complete,null,"T1")
  assertTrue(runCatching{revision(a,complete,null,"T2")}.isFailure)
  val b=revision(a,complete.dropLast(1)+"Correction",a.first()[labels.size],"T3")
  assertEquals(2,b.size);assertEquals(1,current(b).size);assertEquals(a.first(),b.last())
 }

 val v=listOf("A1","m²","100","35,5")
 val origin=revision(emptyList(),listOf("Alpha","B","Coulage","4","8","2026-12-24","Pluie","Est"),null,"T1").first()
 @Test fun calculation(){assertTrue(preview(origin,v)!!.contains("35.50 %"))}
 @Test fun rejected(){assertNull(preview(origin,v.dropLast(1)+"101"));assertNull(preview(origin,v.drop(1)))}
 @Test fun duplicateVersion(){
  val rows=listOf(origin)
  val first=attach(rows,origin,v,emptyList())
  assertTrue(runCatching{attach(rows,origin,v,first)}.isFailure)
  val changed=origin.toMutableList().apply{set(labels.size+1,"2")}
  assertTrue(runCatching{attach(listOf(changed,origin),origin,v,first)}.isFailure)
  assertEquals(2,attach(listOf(changed,origin),changed,v,first).size)
 }

 @Test fun extraDraft(){
  val v=listOf("Ciment","Sac","5","4000","25000","Dalle")
  assertTrue(nextPreview(origin,v)!!.contains("20000 XAF"))
  assertNull(nextPreview(origin,v.toMutableList().apply{set(2,"0")}))
  val history=nextAttach(listOf(origin),origin,v,emptyList())
  assertTrue(runCatching{nextAttach(listOf(origin),origin,v,history)}.isFailure)
 }

 @Test fun searching(){
  val query=MutableList(filterNames.size){""}
  query[0]="Alpha"
  assertTrue(matches(origin,query))
  assertTrue(report(listOf(origin)).isNotBlank())
  query[0]="absent-987"
  assertFalse(matches(origin,query))
  
 }

 @Test fun strictAck(){
  val entry=pending(listOf(origin)).single()
  assertEquals(entry,pending(listOf(origin)).single())
  val ack=Ack("user","site",entry.doc,entry.id,1,"2026-12-25T00:00:00Z")
  assertTrue(entry.accepts(ack,"user","site"))
  listOf(ack.copy(actor="other"),ack.copy(site="other"),ack.copy(revision=2),ack.copy(event="other"),ack.copy(doc="other"),ack.copy(receivedAt="")).forEach{assertFalse(entry.accepts(it,"user","site"))}
 }
 @Test fun revisionGap(){
  val later=origin.toMutableList().apply{set(labels.size+1,"3")}
  val q=pending(listOf(later,origin))
  assertTrue(q.first().ready);assertFalse(q.last().ready);assertNotEquals(q.first().id,q.last().id)
 }

 @Test fun boundedRetry(){
  for(code in listOf(403,409,503)){
   var attempts=0
   val failure=runCatching{retryTransient<Unit>({}){attempts++;throw RemoteFailure(code)}}.exceptionOrNull()
   assertTrue(failure is RemoteFailure)
   assertEquals(if(code==503)3 else 1,attempts)
  }
 }
}