package cm.naxa.cotiz

import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PublicSystemBackNavigationTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    @Test fun systemBackClosesRegistrationWithoutLeavingSignIn(){
        compose.onNodeWithText("Créer un compte").performScrollTo().assertIsEnabled().performClick()
        compose.onNodeWithText("Inscription gratuite").performScrollTo().assertIsDisplayed()
        val automation=InstrumentationRegistry.getInstrumentation().uiAutomation
        compose.waitUntil(15_000) { compose.activity.hasWindowFocus() }
        check(automation.rootInActiveWindow?.packageName?.toString() == compose.activity.packageName) {
            "Unexpected active package: " + automation.rootInActiveWindow?.packageName
        }
        ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand("input keyevent KEYCODE_BACK")).use{ it.readBytes() }
        // The shell returns before Android delivers the back transition to Compose.
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Inscription gratuite").fetchSemanticsNodes().isEmpty()
        }
        compose.waitForIdle()
        compose.onNodeWithText("Inscription gratuite").assertDoesNotExist()
        compose.onNodeWithText("Connexion").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Créer un compte").performScrollTo().assertIsEnabled().performClick()
        compose.onNodeWithText("Inscription gratuite").performScrollTo().assertIsDisplayed()
    }
}
