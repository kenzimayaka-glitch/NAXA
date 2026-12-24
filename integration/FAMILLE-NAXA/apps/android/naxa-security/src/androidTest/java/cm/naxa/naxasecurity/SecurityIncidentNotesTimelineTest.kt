package cm.naxa.naxasecurity

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SecurityIncidentNotesTimelineTest {
    @get:Rule val compose = createComposeRule()

    @Test fun realComposeOrdersScopedNotesAndReplacesThemOnSelectionChange() {
        var selected by mutableStateOf("fixture-a")
        val notes = listOf(
            SecurityIncidentNote("fixture-a", "Dernière note de la fixture A", "2026-12-21T11:15:00Z"),
            SecurityIncidentNote("fixture-b", "Note de la fixture B", "2026-12-21T09:30:00Z"),
            SecurityIncidentNote("fixture-a", "Première note de la fixture A", "2026-12-21T12:30:00+02:00"),
        )
        compose.setContent { MaterialTheme { Column { SecurityIncidentNotesTimeline(selected, notes) } } }
        compose.onNodeWithText("Historique des notes chargées").assertExists()
        compose.onNodeWithText("21/12/2026 à 11:30 WAT").assertExists()
        val first = compose.onNodeWithText("Première note de la fixture A").fetchSemanticsNode().boundsInRoot
        val last = compose.onNodeWithText("Dernière note de la fixture A").fetchSemanticsNode().boundsInRoot
        assertTrue("La note la plus ancienne doit être affichée en premier", first.bottom <= last.top)
        compose.onNodeWithText("Note de la fixture B").assertDoesNotExist()

        compose.runOnIdle { selected = "fixture-b" }
        compose.onNodeWithText("Note de la fixture B").assertExists()
        compose.onNodeWithText("Première note de la fixture A").assertDoesNotExist()
        compose.onNodeWithText("Dernière note de la fixture A").assertDoesNotExist()
    }

    @Test fun distinguishesEmptyTimelineFromUndatedNote() {
        var selected by mutableStateOf("fixture-empty")
        val notes = listOf(SecurityIncidentNote("fixture-unknown", "Note sans date", ""))
        compose.setContent { MaterialTheme { Column { SecurityIncidentNotesTimeline(selected, notes) } } }
        compose.onNodeWithText("Aucune note chargée pour cet incident.").assertExists()
        compose.runOnIdle { selected = "fixture-unknown" }
        compose.onNodeWithText("Aucune note chargée pour cet incident.").assertDoesNotExist()
        compose.onNodeWithText("Date non renseignée").assertExists()
        compose.onNodeWithText("Note sans date").assertExists()
    }

    @Test fun onlyProjectsNotesForIncidentsVisibleInTheRequestedSite() = runBlocking {
        val site = SecurityNativeSite("site-a", "org-a", "Fixture site")
        fun row(id: String, siteId: String = "site-a", org: String = "org-a") =
            JSONObject().put("id", id).put("organization_id", org).put("site_id", siteId)
        fun note(id: String, case: String, siteId: String = "site-a", org: String = "org-a") =
            row(id, siteId, org).put("incident_id", case)
        val calls = mutableListOf<String>()
        val result = securityReadIncidentSnapshot(site) { resource ->
            calls += resource
            when (resource) {
                "sec_incidents" -> listOf(
                    row("incident-a").put("state", "closed"),
                    row("incident-b", siteId = "site-b"),
                    row("incident-c", org = "org-b"),
                )
                "sec_incident_notes" -> listOf(
                    note("fixture-good", "incident-a"),
                    note("fixture-orphan", "not-visible"),
                    note("fixture-cross-site", "incident-a", siteId = "site-b"),
                    note("fixture-cross-org", "incident-a", org = "org-b"),
                )
                else -> error("Unexpected resource: $resource")
            }
        }
        assertEquals(listOf("sec_incidents", "sec_incident_notes"), calls)
        assertEquals(listOf("incident-a"), result.incidents.map { it.optString("id") })
        assertEquals("closed", result.incidents.single().optString("state"))
        assertEquals(listOf("fixture-good"), result.notes.map { it.optString("id") })
    }

    @Test fun refusalCannotReturnAFirstReadAsACompleteSnapshot() = runBlocking {
        val site = SecurityNativeSite("site-a", "org-a", "Fixture site")
        val denied = IllegalStateException("Fixture second read denied")
        val visible = JSONObject().put("id", "incident-a")
            .put("organization_id", "org-a").put("site_id", "site-a")
        val result = runCatching {
            securityReadIncidentSnapshot(site) { resource ->
                if (resource == "sec_incidents") listOf(visible) else throw denied
            }
        }
        assertTrue(result.exceptionOrNull() === denied)

        // After a refused refresh, read both sources again, with the server's current state.
        val rereads = mutableListOf<String>()
        val current = securityReadIncidentSnapshot(site) { resource ->
            rereads += resource
            when (resource) {
                "sec_incidents" -> listOf(JSONObject(visible.toString()).put("state", "closed"))
                "sec_incident_notes" -> listOf(JSONObject(visible.toString())
                    .put("id", "fixture-note-relue").put("incident_id", "incident-a"))
                else -> error("Unexpected resource: $resource")
            }
        }
        assertEquals(listOf("sec_incidents", "sec_incident_notes"), rereads)
        assertEquals("closed", current.incidents.single().optString("state"))
        assertEquals("fixture-note-relue", current.notes.single().optString("id"))
    }

    @Test fun draftsDoNotFollowSelectionAndOnlyTheConfirmedDraftIsRemoved() {
        val store = SecurityIncidentDrafts()
        store.update("fixture-a") { it.copy(note = "note A", target = "responsable A", evidence = "preuve A") }
        assertEquals(SecurityIncidentDraft(), store["fixture-b"])
        store.update("fixture-b") { it.copy(note = "note B") }
        assertEquals(SecurityIncidentDraft("note A", "responsable A", "preuve A"), store["fixture-a"])
        assertEquals(SecurityIncidentDraft("note B"), store["fixture-b"])
        store.remove("fixture-a")
        assertEquals(SecurityIncidentDraft(), store["fixture-a"])
        assertEquals(SecurityIncidentDraft("note B"), store["fixture-b"])
        store.retain(emptySet())
        assertEquals(SecurityIncidentDraft(), store["fixture-b"])
        assertEquals(SecurityIncidentDraft(), SecurityIncidentDrafts()["fixture-a"])
    }

    @Test fun selectingAnotherSiteRequiresTheCurrentUnexpiredSession() {
        val workspace = SecurityNativeState()
        val primary = SecurityNativeSite("site-a", "org-a", "Fixture A")
        val delegated = SecurityNativeSite("site-b", "org-a", "Fixture B")
        val outside = SecurityNativeSite("site-b", "org-b", "Fixture other organisation")
        workspace.select(primary, now = 10)
        assertEquals(null, workspace.site)
        assertEquals(0, workspace.generation)

        workspace.session = SecurityNativeSession("fixture-not-a-server-token", "fixture", 100, listOf(primary, delegated))
        workspace.select(primary, now = 10)
        assertEquals(primary, workspace.site)
        workspace.select(outside, now = 10)
        assertEquals(primary, workspace.site)
        assertEquals(1, workspace.generation)

        workspace.select(delegated, now = 99)
        assertEquals(delegated, workspace.site)
        assertEquals(2, workspace.generation)
        workspace.select(primary, now = 100)
        assertEquals(delegated, workspace.site)
        assertEquals(2, workspace.generation)

        workspace.reset()
        workspace.select(primary, now = 10)
        assertEquals(null, workspace.site)
        assertEquals(3, workspace.generation)
        workspace.session = SecurityNativeSession("fixture-reconnected", "fixture-other-account", 200, listOf(outside))
        workspace.select(primary, now = 101)
        assertEquals(null, workspace.site)
        workspace.select(outside, now = 101)
        assertEquals(outside, workspace.site)
        assertEquals(4, workspace.generation)
    }
}
