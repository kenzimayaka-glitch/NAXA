package cm.naxa.tv
import org.junit.Test
import org.junit.Assert.*
class CatalogTest {
 val a=Programme("Douala","tv","https://example.org/live",100)
 @Test fun expiry(){assertTrue(listOf(a).available(0,"",100).isEmpty())}
 @Test fun search(){assertEquals(listOf(a),listOf(a).available(2," DOU ",99))}
 @Test fun radio(){assertTrue(listOf(a).available(3,"",99).isEmpty())}
 @Test fun transport(){assertTrue(listOf(a.copy(url="http://example.org")).available(0,"",1).isEmpty())}
 @Test fun unknown(){assertTrue(listOf(a.copy(kind="unknown")).available(0,"",1).isEmpty())}
}