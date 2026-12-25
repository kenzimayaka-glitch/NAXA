package cm.naxa.bootik

import org.junit.Assert.*
import org.junit.Test

class DocumentTimelineTest {
    private val issue="2026-12-25T12:00:00+01:00"
    @Test fun signedAtSameInstantOrLater() {
        assertTrue(bootikSignatureTimeline(issue,"2026-12-25T11:00:00Z","Réception"))
        assertTrue(bootikSignatureTimeline(issue,"2026-12-25T12:00:00.123456+00:00","Achats"))
    }
    @Test fun staleOrInventedSignatureCannotBePrintedAsSigned() {
        for(value in listOf(null,"2026-12-25T10:59:59Z","2026-02-30T11:00:00Z",1234,"2026-12-25T12:00:00")) {
            assertFalse(bootikSignatureTimeline(issue,value,"Livraison"))
        }
        assertFalse(bootikSignatureTimeline(issue,issue,"  "))
        assertFalse(bootikSignatureTimeline(null,issue,"Livraison"))
    }
}
