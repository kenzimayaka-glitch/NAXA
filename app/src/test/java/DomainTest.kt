package cm.naxa.collect

import org.junit.Test
import org.junit.Assert.*
class DomainTest {
 val valid=listOf("Nord","C1","A1","V1","500")
 @Test fun nominal(){assertEquals("500 XAF · non encaissé",summary(valid))}
 @Test fun missing(){valid.indices.forEach{i->assertNull(summary(valid.toMutableList().apply{set(i," ")}))}}
 @Test fun amount(){listOf("0","-1","x").forEach{bad->assertNull(summary(valid.dropLast(1)+bad))}}
 @Test fun rule(){assertNull(summary(valid.toMutableList().apply{set(4,"1.2")}))}

 val complete=listOf("Nord","C1","A1","V1","500","Présent","Passage prévu")
 @Test fun legacy(){val r=migrate(valid,0);assertEquals(valid,r.take(5));assertEquals(r,migrate(r,0))}
 @Test fun missingDetails(){assertNull(review(complete.dropLast(1)+""))}
 @Test fun invalid(){assertNull(review(complete.toMutableList().apply{set(5,"Absent")}))}
 @Test fun history(){
  val a=revision(emptyList(),complete,null,"T1")
  assertTrue(runCatching{revision(a,complete,null,"T2")}.isFailure)
  val b=revision(a,complete.dropLast(1)+"Correction",a.first()[labels.size],"T3")
  assertEquals(2,b.size);assertEquals(1,current(b).size);assertEquals(a.first(),b.last())
 }
}