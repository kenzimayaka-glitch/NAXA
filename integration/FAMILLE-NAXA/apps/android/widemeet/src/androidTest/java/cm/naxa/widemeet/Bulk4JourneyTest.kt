package cm.naxa.widemeet

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class Bulk4JourneyTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    @Test fun centerActionIsDistinctAndKeepsItsTarget(){
        val center=rule.onNodeWithTag("wm-tab-2")
        center.assertIsDisplayed().assertIsNotSelected().assertHasClickAction()
        center.assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        val icon=rule.onNodeWithTag("wm-chat-icon",useUnmergedTree=true)
        icon.assertIsDisplayed().assertWidthIsEqualTo(32.dp).assertHeightIsEqualTo(32.dp)
        val before=center.getUnclippedBoundsInRoot()
        center.performClick()
        rule.waitForIdle()
        center.assertIsSelected()
        icon.assertIsDisplayed()
        assertEquals(before,center.getUnclippedBoundsInRoot())
        rule.onNode(hasText("Chat") and hasClickAction()).assertIsSelected()
        rule.onNodeWithTag("wm-tab-0").performClick()
        center.assertIsNotSelected()
        icon.assertIsDisplayed()
    }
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
