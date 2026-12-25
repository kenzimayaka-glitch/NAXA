package cm.naxa.naxa360

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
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
    private val context get() = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
    private fun localized(id: Int) = context.getString(id)
    private fun score(french: String, english: String) =
        if (context.resources.configuration.locales[0].language == "en") english else french
    @get:Rule val compose = createComposeRule()

    @Test fun onlySameScopeIndicatorsAreSelectable() {
        fun request(type: CockpitReadState.Type, unit: String) =
            CockpitPreviewRead.Request("fixture-a", type, "fixture-actor", mapOf("unitId" to unit), "2026-12-21T08:00:00.000Z")
        val port = CockpitPreviewRead.Port { req ->
            val value = if (req.type == CockpitReadState.Type.SCORE) mapOf("scoreBps" to "17")
                else mapOf("amountMinor" to "6500", "currency" to "XAF")
            CockpitPreviewRead.Reply(req, 200, mapOf("status" to "PREVIEW", "policyId" to "fixture-policy",
                "policyVersion" to 1, "calculation" to (value + ("status" to "OK"))))
        }
        val binding = CockpitBinding("fixture-a", request(CockpitReadState.Type.SCORE,"A"), port, listOf(
            request(CockpitReadState.Type.COMMISSION,"A"), request(CockpitReadState.Type.TARGET,"B")))
        compose.setContent { MaterialTheme { BoundCockpit(binding) } }
        val previous = score("0,17 %","0.17%")
        compose.waitUntil(10000) { compose.onAllNodesWithText(previous).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("cockpit-privacy").performClick()
        compose.onAllNodesWithText(previous).assertCountEquals(0)
        compose.onNodeWithTag("choose-indicator").performClick()
        compose.onNodeWithTag("indicator-TARGET").assertDoesNotExist()
        compose.onNodeWithTag("indicator-COMMISSION").performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithTag("cockpit-privacy").fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodesWithText("6500 · XAF").assertCountEquals(0)
        compose.onNodeWithTag("cockpit-privacy").performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithText("6500 · XAF").fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodesWithText(previous).assertCountEquals(0)
    }

    @Test fun boundReadCanHideAndRevokeWithoutLeakingPreviousValue() {
        val request = CockpitPreviewRead.Request("fixture-a", CockpitReadState.Type.SCORE, "fixture-actor",
            mapOf("unitId" to "fixture-unit"), "2026-12-21T08:00:00.000Z")
        val port = CockpitPreviewRead.Port { req ->
            CockpitPreviewRead.Reply(req, 200, mapOf("status" to "PREVIEW", "policyId" to "fixture-policy",
                "policyVersion" to 1, "calculation" to mapOf("status" to "OK", "scoreBps" to "17")))
        }
        val binding = mutableStateOf<CockpitBinding?>(CockpitBinding("fixture-a", request, port))
        val value = score("0,17 %","0.17%")
        compose.setContent { MaterialTheme { BoundCockpit(binding.value) } }
        compose.waitUntil(10000) { compose.onAllNodesWithText(value).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("cockpit-privacy").performClick()
        compose.onAllNodesWithText(value).assertCountEquals(0)
        compose.onNodeWithTag("cockpit-privacy").performClick()
        compose.onNodeWithText(value).assertIsDisplayed()
        compose.runOnIdle { binding.value = null }
        compose.onNodeWithText(localized(R.string.not_configured)).assertIsDisplayed()
        compose.onNodeWithTag("cockpit-privacy").assertDoesNotExist()
        compose.onAllNodesWithText(value).assertCountEquals(0)
    }

    @Test fun approvedFixtureThenRevocationRemovesTheApprovedState() {
        val request = CockpitPreviewRead.Request("fixture-a", CockpitReadState.Type.SCORE, "fixture-actor", mapOf("unitId" to "fixture-unit"), "2026-12-21T08:00:00.000Z")
        val allowed = CockpitPreviewRead.Port { req ->
            CockpitPreviewRead.Reply(req, 200, mapOf("status" to "PREVIEW", "policyId" to "fixture-policy", "policyVersion" to 1,
                "calculation" to mapOf("status" to "OK", "scoreBps" to "17")))
        }
        val state = mutableStateOf(CockpitPreviewRead.load(allowed, "fixture-a", request))
        compose.setContent { MaterialTheme { ReadScreen(state.value) } }
        compose.onNodeWithText(localized(R.string.verified_scope)).assertIsDisplayed()
        compose.onNodeWithText(score("0,17 %", "0.17%")).assertIsDisplayed()
        compose.runOnIdle { state.value = CockpitPreviewRead.load(allowed, "fixture-b", request) }
        compose.onNodeWithText(localized(R.string.access_denied)).assertIsDisplayed()
        compose.onAllNodesWithText(score("0,17 %", "0.17%")).assertCountEquals(0)
        compose.runOnIdle { state.value = CockpitPreviewRead.load(null, null, null) }
        compose.onNodeWithText(localized(R.string.not_configured)).assertIsDisplayed()
        compose.onAllNodesWithText(score("0,17 %", "0.17%")).assertCountEquals(0)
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
        compose.onNodeWithText(localized(R.string.service_unavailable)).assertIsDisplayed()
        compose.onNodeWithTag("cockpit-read-status").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        )
        compose.onAllNodesWithText(score("0,90 %", "0.90%")).assertCountEquals(0)
        compose.onNodeWithTag("cockpit-read-retry").assertIsDisplayed().performClick()
        compose.onNodeWithText(score("0,90 %", "0.90%")).assertIsDisplayed()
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
        compose.onNodeWithText(localized(R.string.service_unavailable)).assertIsDisplayed()
        compose.onAllNodesWithText(score("0,90 %", "0.90%")).assertCountEquals(0)
        compose.onNodeWithTag("cockpit-read-retry").assertIsDisplayed().performClick()
        compose.onNodeWithText(localized(R.string.access_denied)).assertIsDisplayed()
        compose.onNodeWithTag("cockpit-read-retry").assertDoesNotExist()
        compose.onAllNodesWithText(score("0,90 %", "0.90%")).assertCountEquals(0)
        compose.runOnIdle { check(calls == 2) }
    }
}
