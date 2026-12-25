package cm.naxa.rh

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
    private val visibleText get() = "Agent QA"

    private fun connect(site: String, access: String = token) = ui.runOnIdle {
        app.connect(access, System.currentTimeMillis()+120000, DirectoryScope("farm","reader",site), true, origin=local)
    }

    @After fun clean() { ui.runOnIdle { app.disconnect() } }

    @Test fun realLauncherReadsFromRunnerAndRevocationClearsScreen() {
        connect("north")
        ui.waitUntil(15000) { ui.onAllNodesWithText(visibleText).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText(visibleText).assertIsDisplayed()
        ui.onNodeWithTag("directory-refresh").performClick()
        ui.waitUntil(15000) { ui.onAllNodesWithText(visibleText).fetchSemanticsNodes().isNotEmpty() }
        connect("south")
        ui.waitUntil(15000) { app.directorySession.value == null }
        ui.onNodeWithText(visibleText).assertDoesNotExist()
    }

    @Test fun unauthenticatedReadClearsSessionAndExpiredGrantCannotReconnect() {
        connect("north", "invalid")
        ui.waitUntil(15000) { app.directorySession.value == null }
        ui.onNodeWithText(visibleText).assertDoesNotExist()
        ui.runOnIdle {
            val site="north"
            val rejected=runCatching { app.connect(token, 1L, DirectoryScope("farm","reader",site), true, origin=local) }
            Assert.assertTrue(rejected.exceptionOrNull() is IllegalArgumentException)
            Assert.assertNull(app.directorySession.value)
        }
    }
}