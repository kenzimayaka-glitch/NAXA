package cm.naxa.naxa360

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReadScreenFixtureTest {
    @get:Rule val compose = createComposeRule()

    @Test fun approvedFixtureThenRevocationRemovesTheApprovedState() {
        val request = CockpitPreviewRead.Request("fixture-a", CockpitReadState.Type.SCORE, "fixture-actor", mapOf("unitId" to "fixture-unit"), "2026-12-21T08:00:00.000Z")
        val allowed = CockpitPreviewRead.Port { req ->
            CockpitPreviewRead.Reply(req, 200, mapOf("status" to "PREVIEW", "policyId" to "fixture-policy", "policyVersion" to 1,
                "calculation" to mapOf("status" to "OK", "scoreBps" to "17")))
        }
        val state = mutableStateOf(CockpitPreviewRead.load(allowed, "fixture-a", request))
        compose.setContent { MaterialTheme { ReadScreen(state.value) } }
        compose.onNodeWithText("Périmètre vérifié.").assertIsDisplayed()
        compose.onNodeWithText("0,17 %").assertIsDisplayed()
        compose.runOnIdle { state.value = CockpitPreviewRead.load(allowed, "fixture-b", request) }
        compose.onNodeWithText("Vous ne pouvez pas consulter cet espace.").assertIsDisplayed()
        compose.onAllNodesWithText("0,17 %").assertCountEquals(0)
        compose.runOnIdle { state.value = CockpitPreviewRead.load(null, null, null) }
        compose.onNodeWithText("Le service de données n’est pas raccordé à cette version Android. Aucun indicateur n’est affiché.").assertIsDisplayed()
        compose.onAllNodesWithText("0,17 %").assertCountEquals(0)
        compose.onNodeWithTag("cockpit-read-retry").assertDoesNotExist()
    }
    @Test fun unavailablePreviewAnnouncesStatusAndRetryReloadsTheSameScope() {
        val request = CockpitPreviewRead.Request("fixture-a", CockpitReadState.Type.SCORE, "fixture-actor",
            mapOf("unitId" to "fixture-unit"), "2026-12-21T08:00:00.000Z")
        var calls = 0
        val fixture = CockpitPreviewRead.Port { req ->
            check(req === request)
            if (++calls == 1) throw java.io.IOException("fixture service unavailable")
            CockpitPreviewRead.Reply(req, 200, mapOf("status" to "PREVIEW", "policyId" to "fixture-policy",
                "policyVersion" to 1, "calculation" to mapOf("status" to "OK", "scoreBps" to "90")))
        }
        val state = mutableStateOf(CockpitPreviewRead.load(fixture, "fixture-a", request))
        compose.setContent { MaterialTheme { ReadScreen(state.value) {
            state.value = CockpitPreviewRead.load(fixture, "fixture-a", request)
        } } }
        compose.onNodeWithText("Le service est momentanément indisponible.").assertIsDisplayed()
        compose.onNodeWithTag("cockpit-read-status").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        )
        compose.onAllNodesWithText("0,90 %").assertCountEquals(0)
        compose.onNodeWithTag("cockpit-read-retry").assertIsDisplayed().performClick()
        compose.onNodeWithText("0,90 %").assertIsDisplayed()
        compose.onNodeWithTag("cockpit-read-retry").assertDoesNotExist()
        compose.runOnIdle { check(calls == 2) }
    }

    @Test fun staleUnitPreviewIsNotShownAndAuthoritativeRefusalIsNotRetryable() {
        val request = CockpitPreviewRead.Request("fixture-a", CockpitReadState.Type.SCORE, "fixture-actor",
            mapOf("unitId" to "current-unit"), "2026-12-21T08:00:00.000Z")
        val stale = CockpitPreviewRead.Request("fixture-a", CockpitReadState.Type.SCORE, "fixture-actor",
            mapOf("unitId" to "previous-unit"), "2026-12-21T08:00:00.000Z")
        var calls = 0
        val fixture = CockpitPreviewRead.Port { req ->
            check(req === request)
            if (++calls == 1) CockpitPreviewRead.Reply(stale, 200, mapOf("status" to "PREVIEW",
                "policyId" to "fixture-policy", "policyVersion" to 1,
                "calculation" to mapOf("status" to "OK", "scoreBps" to "90")))
            else CockpitPreviewRead.Reply(req, 403, emptyMap<String, String>())
        }
        val state = mutableStateOf(CockpitPreviewRead.load(fixture, "fixture-a", request))
        compose.setContent { MaterialTheme { ReadScreen(state.value) {
            state.value = CockpitPreviewRead.load(fixture, "fixture-a", request)
        } } }
        compose.onNodeWithText("Le service est momentanément indisponible.").assertIsDisplayed()
        compose.onAllNodesWithText("0,90 %").assertCountEquals(0)
        compose.onNodeWithTag("cockpit-read-retry").assertIsDisplayed().performClick()
        compose.onNodeWithText("Vous ne pouvez pas consulter cet espace.").assertIsDisplayed()
        compose.onNodeWithTag("cockpit-read-retry").assertDoesNotExist()
        compose.onAllNodesWithText("0,90 %").assertCountEquals(0)
        compose.runOnIdle { check(calls == 2) }
    }
}
