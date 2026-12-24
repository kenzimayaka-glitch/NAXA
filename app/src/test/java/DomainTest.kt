package cm.naxa.finance

import org.junit.Test
import org.junit.Assert.*
class DomainTest {
 val valid=listOf("FAC1","601","401","500","500")
 @Test fun nominal(){assertEquals("500 XAF · équilibré, non comptabilisé",summary(valid))}
 @Test fun missing(){valid.indices.forEach{i->assertNull(summary(valid.toMutableList().apply{set(i," ")}))}}
 @Test fun amount(){listOf("0","-1","x").forEach{bad->assertNull(summary(valid.dropLast(1)+bad))}}
 @Test fun rule(){assertNull(summary(valid.toMutableList().apply{set(2,get(1))}))}
}