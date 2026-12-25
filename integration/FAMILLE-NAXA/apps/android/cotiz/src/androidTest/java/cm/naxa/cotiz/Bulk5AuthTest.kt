package cm.naxa.cotiz

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class Bulk5AuthTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    @Test fun serviceGatesAndRecovery() {
        val submit=rule.onNodeWithTag("cotiz-submit")
        val recover=rule.onNodeWithTag("cotiz-recover")
        submit.assertIsNotEnabled()
        recover.assertIsNotEnabled()
        rule.onNodeWithTag("cotiz-login-phone").performScrollTo().performTextInput("000000000")
        rule.onNodeWithTag("cotiz-login-password").performScrollTo().performTextInput("fixture-123456")
        if(BuildConfig.COTIZ_B1_ENDPOINT.isBlank()){
            rule.onNodeWithTag("cotiz-service-unavailable").assertExists()
            submit.assertIsNotEnabled()
            recover.assertIsNotEnabled()
        } else {
            recover.assertIsEnabled()
            submit.assertIsEnabled()
        }
        rule.onNodeWithTag("cotiz-register-switch").performScrollTo().performClick()
        submit.assertIsNotEnabled()
        rule.onNodeWithTag("cotiz-visibility").assertDoesNotExist()
    }
}
