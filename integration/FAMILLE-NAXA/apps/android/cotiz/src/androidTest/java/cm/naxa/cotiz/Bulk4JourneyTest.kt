package cm.naxa.cotiz

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class Bulk4JourneyTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    @Test fun journey() {
        val password = rule.onNodeWithTag("cotiz-login-password")
        password.performScrollTo().performTextInput("fixture4")
        rule.onNodeWithTag("cotiz-visibility").performClick()
        password.assertTextContains("fixture4")
        rule.onNodeWithTag("cotiz-register-switch").performScrollTo().performClick()
        rule.onNodeWithTag("cotiz-visibility").assertDoesNotExist()
        rule.onNodeWithTag("cotiz-login-password").assert(hasSetTextAction())
        rule.onNodeWithTag("cotiz-register-switch").performScrollTo().performClick()
        rule.onNodeWithTag("cotiz-visibility").assertDoesNotExist()
    }
}
