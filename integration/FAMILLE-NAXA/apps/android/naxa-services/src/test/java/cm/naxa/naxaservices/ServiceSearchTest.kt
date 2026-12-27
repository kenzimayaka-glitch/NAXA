package cm.naxa.naxaservices

import org.junit.Assert.*
import org.junit.Test

class ServiceSearchTest {
    @Test fun caseAccentsAndOrder() {
        assertTrue(matchesModule("equipe   roles","Équipe","Rôles et horaires"))
        assertTrue(matchesModule(" HORAIRES équipe ","Équipe","Rôles et horaires"))
        assertFalse(matchesModule("équipe caisse","Équipe","Rôles et horaires"))
    }
    @Test fun blankQueryRestoresAuthorizedOptions() {
        assertTrue(matchesModule("  ","Agenda",""))
        assertFalse(matchesModule("stock","Agenda","Planning"))
    }
    @Test fun countFutureSlotsUntilCameroonMidnight() {
        val noon = requireNotNull(AppointmentTime.parse("2028-02-29 12:00"))
        val end = AppointmentTime.endOfDayInclusive(noon)
        assertEquals("2028-02-29 23:59", AppointmentTime.format(end))
        assertEquals("2028-03-01 00:00", AppointmentTime.format(end + 1L))
        assertTrue(requireNotNull(AppointmentTime.parse("2028-02-29 18:30")) in noon..end)
        assertNull(AppointmentTime.parse("2027-02-29 12:00"))
    }
    @Test fun pastedAmountsAreNeverSilentlyChanged() {
        assertEquals(0L, cashAmount("0"))
        assertEquals(15000L, cashAmount("15000"))
        listOf("", "-500", "1,50", "1.50", "10 FCFA", "9223372036854775808").forEach {
            assertNull(cashAmount(it))
        }
    }
}
