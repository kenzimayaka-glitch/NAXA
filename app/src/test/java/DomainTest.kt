package cm.naxa.collect

import org.junit.Test
import org.junit.Assert.*
class DomainTest {
 val valid=listOf("Nord","C1","A1","V1","500")
 @Test fun nominal(){assertEquals("500 XAF · non encaissé",summary(valid))}
 @Test fun missing(){valid.indices.forEach{i->assertNull(summary(valid.toMutableList().apply{set(i," ")}))}}
 @Test fun amount(){listOf("0","-1","x").forEach{bad->assertNull(summary(valid.dropLast(1)+bad))}}
 @Test fun rule(){assertNull(summary(valid.toMutableList().apply{set(4,"1.2")}))}
}