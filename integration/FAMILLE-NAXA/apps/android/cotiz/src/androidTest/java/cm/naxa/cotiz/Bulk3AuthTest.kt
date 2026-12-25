package cm.naxa.cotiz

import android.view.WindowManager
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class Bulk3AuthTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun protectsCredentialsAfterRecreation() {
        rule.activityRule.scenario.recreate()
        rule.activityRule.scenario.onActivity {
            assertTrue(it.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
        }
        rule.onNodeWithTag("cotiz-login-password").assert(hasSetTextAction())
    }

    @Test fun registrationBackRestoresSignIn() {
        val register = hasText("Créer un compte") or hasText("Create account")
        rule.onNode(register).performScrollTo().performClick()
        rule.onNode(hasText("Déjà inscrit") or hasText("Already registered")).assertExists()
        rule.runOnIdle { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.onNode(register).assertExists()
        rule.onNodeWithTag("cotiz-login-phone").assertExists()
    }
}
