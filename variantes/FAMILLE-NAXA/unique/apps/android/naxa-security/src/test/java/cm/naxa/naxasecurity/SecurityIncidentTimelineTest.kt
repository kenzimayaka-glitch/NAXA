package cm.naxa.naxasecurity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityIncidentTimelineTest {
    @Test fun ordersActualNotesAcrossOffsetsAndIsolatesIncident() {
        val notes = listOf(
            SecurityIncidentNote("incident-a", "Clôture enregistrée", "2026-12-21T12:15:00+01:00"),
            SecurityIncidentNote("incident-a", "Revue en cours", "2026-12-21T10:45:00Z"),
            SecurityIncidentNote("incident-b", "Ne pas montrer", "2026-12-21T10:00:00Z"),
            SecurityIncidentNote("incident-a", "Signalement reçu", "2026-12-21T12:30:00+02:00"),
        )
        val history = securityIncidentTimeline("incident-a", notes)
        assertEquals(listOf("Signalement reçu", "Revue en cours", "Clôture enregistrée"), history.map { it.text })
        assertEquals("21/12/2026 à 11:30 WAT", history.first().recordedAtLabel())
        assertTrue(securityIncidentTimeline("", notes).isEmpty())
    }

    @Test fun keepsUndatedNotesWithoutInventingATimeAndFiltersBlankNotes() {
        val notes = listOf(
            SecurityIncidentNote("incident-a", "Ancienne note", "invalid"),
            SecurityIncidentNote("incident-a", "", "2026-12-21T10:00:00Z"),
            SecurityIncidentNote("incident-a", "Note datée", "2026-12-21T11:15:00Z"),
        )
        val history = securityIncidentTimeline("incident-a", notes)
        assertEquals(listOf("Note datée", "Ancienne note"), history.map { it.text })
        assertEquals("Date non renseignée", history.last().recordedAtLabel())
    }

    @Test fun unknownStateDoesNotClaimProgressOrClosure() {
        assertEquals("En attente d’informations", securityIncidentStateLabel("waiting_information"))
        assertEquals("Clôturé", securityIncidentStateLabel("closed"))
        assertEquals("État non reconnu", securityIncidentStateLabel("unexpected"))
    }
}
