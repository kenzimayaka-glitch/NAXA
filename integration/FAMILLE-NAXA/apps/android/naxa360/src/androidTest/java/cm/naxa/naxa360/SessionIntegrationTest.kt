package cm.naxa.naxa360

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SessionIntegrationTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val app get() = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as SessionApplication
    private val token = "android-isolated-fixture"
    private val local = "http://127.0.0.1:17863"
    private val visibleText get() = if (app.resources.configuration.locales[0].language == "en") "80.00%" else "80,00 %"

    private fun connect(site: String, access: String = token) = ui.runOnIdle {
        app.connect(access, System.currentTimeMillis()+120000, "farm", listOf(CockpitPreviewRead.Request("farm",CockpitReadState.Type.TARGET,"agent",mapOf("unitId" to site),"2026-12-24T00:00:00.000Z")), origin=local)
    }

    @After fun clean() { ui.runOnIdle { app.disconnect() } }

    @Test fun realLauncherReadsFromRunnerAndRevocationClearsScreen() {
        connect("north")
        ui.waitUntil(15000) { ui.onAllNodesWithText(visibleText).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText(visibleText).assertIsDisplayed()
        ui.onNodeWithTag("cockpit-privacy").performClick()
        ui.waitForIdle()
        ui.activityRule.scenario.recreate()
        ui.waitUntil(15000) { ui.onAllNodesWithTag("cockpit-privacy").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText(visibleText).assertDoesNotExist()
        connect("south")
        ui.waitUntil(15000) { app.cockpit.value == null }
        ui.onNodeWithText(visibleText).assertDoesNotExist()
    }

    @Test fun unauthenticatedReadClearsSessionAndExpiredGrantCannotReconnect() {
        connect("north", "invalid")
        ui.waitUntil(15000) { app.cockpit.value == null }
        ui.onNodeWithText(visibleText).assertDoesNotExist()
        ui.runOnIdle {
            val site="north"
            val rejected=runCatching { app.connect(token, 1L, "farm", listOf(CockpitPreviewRead.Request("farm",CockpitReadState.Type.TARGET,"agent",mapOf("unitId" to site),"2026-12-24T00:00:00.000Z")), origin=local) }
            Assert.assertTrue(rejected.exceptionOrNull() is IllegalArgumentException)
            Assert.assertNull(app.cockpit.value)
        }
    }
}