package cm.naxa.logistics

import org.junit.Test
import org.junit.Assert.*
class DomainTest {
 val valid=listOf("Douala","Yaoundé","Matin","Fret","10")
 @Test fun nominal(){assertEquals("Douala → Yaoundé · 10 kg",summary(valid))}
 @Test fun missing(){valid.indices.forEach{i->assertNull(summary(valid.toMutableList().apply{set(i," ")}))}}
 @Test fun amount(){listOf("0","-1","x").forEach{bad->assertNull(summary(valid.dropLast(1)+bad))}}
 @Test fun rule(){assertNull(summary(valid.toMutableList().apply{set(1,get(0))}))}

 val complete=listOf("Douala","Yaoundé","Matin","Fret","10","Quai 2","Dépôt 3","Textile")
 @Test fun legacy(){val r=migrate(valid,0);assertEquals(valid,r.take(5));assertEquals(r,migrate(r,0))}
 @Test fun missingDetails(){assertNull(review(complete.dropLast(1)+""))}
 @Test fun invalid(){assertNull(review(complete.toMutableList().apply{set(6,get(5))}))}
 @Test fun history(){
  val a=revision(emptyList(),complete,null,"T1")
  assertTrue(runCatching{revision(a,complete,null,"T2")}.isFailure)
  val b=revision(a,complete.dropLast(1)+"Correction",a.first()[labels.size],"T3")
  assertEquals(2,b.size);assertEquals(1,current(b).size);assertEquals(a.first(),b.last())
 }
}