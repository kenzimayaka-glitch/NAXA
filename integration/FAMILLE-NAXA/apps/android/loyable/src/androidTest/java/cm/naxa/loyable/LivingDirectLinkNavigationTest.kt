package cm.naxa.loyable

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Delivery into the real native entry, with disposable offline state and no submitted form. */
@RunWith(AndroidJUnit4::class)
class LivingDirectLinkNavigationTest {
    @get:Rule val screen = createEmptyComposeRule()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test fun validReferralReturnsFromRecoveryToLoginWithoutOpeningProtectedWorkspace() {
        val forgot = hasText("Mot de passe oublié ?") or hasText("Forgot password?")
        val recovery = hasText("Récupérer mon accès") or hasText("Recover access")
        start("-a android.intent.action.MAIN -c android.intent.category.LAUNCHER")
        screen.waitUntil(15_000) { screen.onAllNodes(forgot).fetchSemanticsNodes().any() }
        val original = resumedEntry()
        screen.onNode(forgot).assertIsDisplayed().performClick()
        screen.onNode(recovery).assertIsDisplayed()
        capture("recovery")
        // Explicit delivery tests app dispatch, not system association with the domain.
        val entry = ReferralEntry.link("LYR-ABCDEF123456ABCDEF123456")
        // Match normal warm delivery: enter from the already resumed Android task,
        // rather than asking the shell to choose an Activity task for a second launch.
        screen.runOnIdle {
            original.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(entry))
                .setClass(original, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP))
        }
        screen.waitUntil(10_000) { screen.onAllNodes(forgot).fetchSemanticsNodes().size == 1 }
        assertSame("The valid link must be delivered to the existing native Activity", original, resumedEntry())
        screen.onNode(recovery).assertDoesNotExist()
        screen.onNodeWithTag("living-login-id").assertIsDisplayed()
        screen.onNodeWithTag("living-authenticated-scroll").assertDoesNotExist()
        screen.onNodeWithTag("living-drawer-open").assertDoesNotExist()
        capture("login-after-link")
        screen.onNode(forgot).assertIsDisplayed().performClick()
        screen.onNode(recovery).assertIsDisplayed()
        instrumentation.targetContext.openFileOutput("bulk2-link-result.txt", 0).bufferedWriter().use {
            it.write("LOYABLE_BULK2_DIRECT_LINK_ASSERTIONS_PASS\n")
        }
    }

    private fun start(args: String) {
        val fd = instrumentation.uiAutomation.executeShellCommand(
            "am start -W -n cm.naxa.loyable/.MainActivity $args"
        )
        val output = android.os.ParcelFileDescriptor.AutoCloseInputStream(fd)
            .bufferedReader().use { it.readText() }
        check(output.lineSequence().any { it.trim() == "Status: ok" } ||
            output.contains("intent has been delivered to currently running top-most instance")) { output }
    }

    private fun resumedEntry(): MainActivity = screen.runOnIdle {
        ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
            .filterIsInstance<MainActivity>().single()
    }

    private fun capture(name: String) {
        val image = screen.onRoot().captureToImage().asAndroidBitmap()
        try {
            instrumentation.targetContext.openFileOutput("bulk2-$name.png", 0).use {
                check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        } finally {
            image.recycle()
        }
    }
}
