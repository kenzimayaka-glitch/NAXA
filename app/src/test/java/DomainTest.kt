package cm.naxa.btp

import org.junit.Test
import org.junit.Assert.*
class DomainTest {
 val valid=listOf("Alpha","B","Coulage","4","8")
 @Test fun nominal(){assertEquals("32 h-personnes",summary(valid))}
 @Test fun missing(){valid.indices.forEach{i->assertNull(summary(valid.toMutableList().apply{set(i," ")}))}}
 @Test fun amount(){listOf("0","-1","x").forEach{bad->assertNull(summary(valid.dropLast(1)+bad))}}
 @Test fun rule(){assertNull(summary(valid.toMutableList().apply{set(4,"25")}))}
}