package cm.naxa.widemeet

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class Bulk4JourneyTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    @Test fun journey() {
        rule.onNodeWithTag("wm-menu").performClick()
        val search=rule.onNodeWithTag("wm-find")
        search.performTextInput("faq")
        rule.onNodeWithTag("wm-menu-item-10").assertExists()
        rule.onNodeWithTag("wm-menu-item-7").assertDoesNotExist()
        search.performTextReplacement("no-such-option-43")
        rule.onNodeWithTag("wm-empty").assertExists()
        rule.onNodeWithTag("wm-clear").performClick()
        rule.onNodeWithTag("wm-empty").assertDoesNotExist()
        rule.onNodeWithTag("wm-menu-item-10").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("wm-menu-item-7").assertDoesNotExist()
    }
}
