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
}
