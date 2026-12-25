package cm.naxa.cotiz

import org.junit.Assert.*
import org.junit.Test

class PinInputTest {
    @Test fun preservesLeadingZerosAndAllowsDeletion() {
        assertEquals("0012", acceptPinEdit("", "0012"))
        assertEquals("", acceptPinEdit("0012", ""))
    }
    @Test fun invalidPasteLeavesPreviousInputIntact() {
        listOf("12a3", "１２３４", "12 34", "1234\n", "0".repeat(13)).forEach {
            assertEquals("12", acceptPinEdit("12", it))
            assertFalse(canEnrollPin(it, 4))
        }
    }
    @Test fun respectsConfiguredMinimumAndUpperBound() {
        for (minimum in 4..12) {
            assertFalse(canEnrollPin("0".repeat(minimum-1), minimum))
            assertTrue(canEnrollPin("0".repeat(minimum), minimum))
            assertTrue(canEnrollPin("0".repeat(12), minimum))
        }
    }
    @Test fun invalidConfigurationBlocksEnrollment() {
        for (minimum in listOf(0, 3, 13)) assertFalse(canEnrollPin("123456", minimum))
    }
}
