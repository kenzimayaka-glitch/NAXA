package cm.naxa.widemeet

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import android.os.ParcelFileDescriptor
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PublicSystemBackNavigationTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    private fun systemBack(){
        // Reacquire the resumed Activity after scenario.recreate(), on the UI thread.
        val device = InstrumentationRegistry.getInstrumentation().uiAutomation
        compose.waitUntil(15_000) {
            var focused = false
            compose.activityRule.scenario.onActivity { active ->
                focused = active.hasWindowFocus() && !active.isFinishing && !active.isDestroyed
            }
            focused && device.rootInActiveWindow?.packageName?.toString() ==
                InstrumentationRegistry.getInstrumentation().targetContext.packageName
        }
        ParcelFileDescriptor.AutoCloseInputStream(InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand("input keyevent KEYCODE_BACK")).use{ it.readBytes() }
        compose.waitForIdle()
    }
    @Test fun systemBackPopsPublicDetailToOriginThenTabToHome(){
        compose.onNodeWithTag("wm-tab-1").performClick()
        compose.onNodeWithTag("wm-menu").performClick()
        compose.onNodeWithTag("wm-menu-item-10").performScrollTo().performClick()
        compose.onNodeWithTag("wm-help-route-back").assertIsDisplayed()
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        compose.onNodeWithTag("wm-help-route-back").assertIsDisplayed()
        systemBack()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("wm-help-route-back").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithTag("wm-help-route-back").assertDoesNotExist()
        compose.onNodeWithTag("wm-tab-1").assertIsSelected()
        compose.onNodeWithTag("wm-tab-1").assertIsDisplayed()
        compose.onNodeWithTag("wm-menu").performClick()
        compose.onNodeWithTag("wm-menu-item-10").performScrollTo().performClick()
        compose.onNodeWithTag("wm-help-route-back").assertIsDisplayed().performClick()
        compose.onNodeWithTag("wm-help-route-back").assertDoesNotExist()
        compose.onNodeWithTag("wm-tab-1").assertIsSelected().assertIsDisplayed()
        systemBack()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("wm-login").fetchSemanticsNodes().size == 1 }
        compose.onNodeWithTag("wm-login").performScrollTo().assertIsDisplayed()
    }
    @Test fun helpReturnsWithItsOwnTabAndReselectPopsIt() {
        compose.onNodeWithTag("wm-tab-1").performClick()
        compose.onNodeWithTag("wm-menu").performClick()
        compose.onNodeWithTag("wm-menu-item-10").performScrollTo().performClick()
        compose.onNodeWithTag("wm-help-route-back").assertIsDisplayed()
        compose.onNodeWithTag("wm-tab-2").performClick()
        compose.onNodeWithTag("wm-help-route-back").assertDoesNotExist()
        compose.onNodeWithTag("wm-tab-1").performClick()
        compose.onNodeWithTag("wm-help-route-back").assertIsDisplayed()
        compose.onNodeWithTag("wm-tab-1").performClick()
        compose.onNodeWithTag("wm-help-route-back").assertDoesNotExist()
        compose.onNodeWithTag("wm-tab-1").assertIsSelected()
    }
}
