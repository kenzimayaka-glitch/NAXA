package cm.naxa.naxasecurity

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.view.KeyEvent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class SecurityNativeCatalogueNavigationTest {
    @get:Rule val rule = createEmptyComposeRule()

    private fun waitForTargetWindow() {
        val inst = InstrumentationRegistry.getInstrumentation()
        val target = inst.targetContext.packageName
        val automation = inst.uiAutomation
        val timeout = android.os.SystemClock.elapsedRealtime() + 15_000L
        while (automation.rootInActiveWindow?.packageName?.toString() != target) {
            if (android.os.SystemClock.elapsedRealtime() >= timeout) {
                error("Foreground package: " + automation.rootInActiveWindow?.packageName)
            }
            Thread.sleep(150)
        }
    }
    private fun capture(name: String) {
        rule.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        waitForTargetWindow()
        val bitmap = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        try {
            File(instrumentation.targetContext.filesDir, "$name.png").outputStream().use {
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        } finally {
            bitmap.recycle()
        }
    }

    @Test fun nativeCatalogueRestoresFilterAndDetailWithoutSession() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        check(context.applicationInfo.loadLabel(context.packageManager).toString() == "VIGIL by Naxa")
        val launch = checkNotNull(context.packageManager.getLaunchIntentForPackage(context.packageName))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ActivityScenario.launch<Activity>(launch).use { activity ->
            rule.onNodeWithText("VIGIL by Naxa").assertExists()
            rule.onNodeWithText("NAXA SECURITY").assertDoesNotExist()
            rule.onNode(hasText("Profil") and hasClickAction()).performClick()
            rule.onNode(hasSetTextAction() and hasText("Rechercher un écran")).performTextInput("B1.15")
            rule.onNodeWithText("Paramètres · B1.15").assertIsDisplayed()
            capture("security-catalogue-filtered")
            rule.onNode(hasText("Paramètres · B1.15") and hasClickAction()).assertIsEnabled().performClick()
            rule.onNodeWithText("B1.15 · B1").assertIsDisplayed()
            activity.recreate()
            rule.onNodeWithText("B1.15 · B1").assertIsDisplayed()
            capture("security-catalogue-detail")
            waitForTargetWindow()
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            rule.waitUntil(5_000) {
                rule.onAllNodesWithText("B1.15 · B1").fetchSemanticsNodes().isEmpty() &&
                    rule.onNodeWithText("Paramètres · B1.15").isDisplayed()
            }
            rule.onNodeWithText("Paramètres · B1.15").assertIsDisplayed()
            rule.onNode(hasText("Accueil") and hasClickAction()).performClick()
            rule.onNodeWithText("Paramètres · B1.15").assertDoesNotExist()
            rule.onNode(hasText("Profil") and hasClickAction()).performClick()
            rule.onNodeWithText("Paramètres · B1.15").assertIsDisplayed()
            rule.onNodeWithText("25 écrans").assertDoesNotExist()
        }
    }
}
