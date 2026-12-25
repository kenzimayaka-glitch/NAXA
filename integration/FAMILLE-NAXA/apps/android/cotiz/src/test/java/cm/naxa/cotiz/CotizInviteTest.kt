package cm.naxa.cotiz

import org.junit.Test
import org.junit.Assert.assertEquals

class CotizInviteTest {
    @Test fun exactInvitationPageOrBareCode() {
        val p = "https://example.invalid/cotiz"
        val t = "a".repeat(64)
        assertEquals(t, CotizInvite.token(t, ""))
        assertEquals(t, CotizInvite.token("$p#invite=$t", p))
        for (u in listOf("https://other.invalid/cotiz", "$p/other", "$p?lang=fr", "https://user@example.invalid/cotiz"))
            assertEquals("", CotizInvite.token("$u#invite=$t", p))
        assertEquals("", CotizInvite.token("$p#invite=$t", ""))
        assertEquals("", CotizInvite.token("$p#invite=$t&x", p))
    }
}
