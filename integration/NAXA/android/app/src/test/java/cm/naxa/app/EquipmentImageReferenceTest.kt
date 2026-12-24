package cm.naxa.app

import org.junit.Assert.*
import org.junit.Test

class EquipmentImageReferenceTest {
    @Test fun absentImageStaysOptional() {
        assertNull(EquipmentImageReference.parse(" ", "", ""))
    }

    @Test fun acceptsAndPreservesCompleteHttpsProvenance() {
        val image = EquipmentImageReference.parse(" https://example.invalid/machine.png ", "https://example.invalid/catalogue", " CC BY 4.0 ")
        assertEquals("https://example.invalid/machine.png", image?.url)
        assertEquals("https://example.invalid/catalogue", image?.source)
        assertEquals("CC BY 4.0", image?.license)
    }

    @Test fun rejectsIncompleteInsecureAndCredentialBearingReferences() {
        for ((url, source, license) in listOf(
            Triple("https://example.invalid/a", "", "CC BY"),
            Triple("http://example.invalid/a", "https://example.invalid", "CC BY"),
            Triple("https://test@example.invalid/a", "https://example.invalid", "CC BY"),
            Triple("https://example.invalid/a", "https://example.invalid", "xx")
        )) assertTrue(runCatching { EquipmentImageReference.parse(url, source, license) }.isFailure)
    }
}
