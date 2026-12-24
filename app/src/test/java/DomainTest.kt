package cm.naxa.logistics

import org.junit.Test
import org.junit.Assert.*
class DomainTest {
 val valid=listOf("Douala","Yaoundé","Matin","Fret","10")
 @Test fun nominal(){assertEquals("Douala → Yaoundé · 10 kg",summary(valid))}
 @Test fun missing(){valid.indices.forEach{i->assertNull(summary(valid.toMutableList().apply{set(i," ")}))}}
 @Test fun amount(){listOf("0","-1","x").forEach{bad->assertNull(summary(valid.dropLast(1)+bad))}}
 @Test fun rule(){assertNull(summary(valid.toMutableList().apply{set(1,get(0))}))}
}