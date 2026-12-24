package cm.naxa.naxaservices

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LegalDocumentTest {
    @Test fun missingOrEmptyTextCannotBeAcknowledged() {
        assertNull(readableLegalDocument { throw java.io.FileNotFoundException() })
        assertNull(readableLegalDocument { "   \n  " })
        assertEquals("Document", readableLegalDocument { "Document" })
    }
}
