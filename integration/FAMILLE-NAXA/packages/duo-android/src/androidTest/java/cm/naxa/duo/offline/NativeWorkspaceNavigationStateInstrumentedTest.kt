package cm.naxa.duo.offline

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import android.view.KeyEvent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test

class NativeWorkspaceNavigationStateInstrumentedTest {
    @get:Rule val rule = createEmptyComposeRule()
    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun launch(): ActivityScenario<Activity> {
        val intent = checkNotNull(context.packageManager.getLaunchIntentForPackage(context.packageName))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return ActivityScenario.launch(intent)
    }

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
        check(name in setOf("home", "professional-restored", "campus-book-restored"))
        rule.waitForIdle()
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        waitForTargetWindow()
        val bitmap = checkNotNull(automation.takeScreenshot())
        try {
            // connectedDebugAndroidTest uninstalls the target after the test.
            // Export only fixture screenshots to the emulator shell's temporary area.
            val destination = "/data/local/tmp/duo-nav-${context.packageName}-$name.png"
            val descriptors = automation.executeShellCommandRw("dd of=$destination")
            ParcelFileDescriptor.AutoCloseInputStream(descriptors[0]).use { stdout ->
                ParcelFileDescriptor.AutoCloseOutputStream(descriptors[1]).use { stdin ->
                    check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stdin))
                }
                check(stdout.read() == -1)
            }
        } finally {
            bitmap.recycle()
        }
    }

    private fun fontSetting(command: String): String =
        ParcelFileDescriptor.AutoCloseInputStream(
            InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
        ).bufferedReader().use { it.readText().trim() }

    @Test fun launcherRestoresDestinationWithoutInventingSession() {
        val oldScale = fontSetting("settings get system font_scale")
        fontSetting("settings put system font_scale 1.5")
        try {
            LauncherAndReturnAtLargeFont()
        } finally {
            if (oldScale.toFloatOrNull() != null) fontSetting("settings put system font_scale $oldScale")
            else fontSetting("settings delete system font_scale")
        }
    }

    private fun LauncherAndReturnAtLargeFont() {
        launch().use { scenario ->
            rule.waitUntil(5_000) { context.resources.configuration.fontScale >= 1.49f }
            val englishCampus = context.packageName == "cm.naxa.campus237" &&
                context.resources.configuration.locales[0].language != "fr"
            val professional = if (englishCampus) "Open professional workspace" else "Ouvrir l’espace professionnel"
            val books = if (englishCampus) "Textbook exchange" else "Bourse aux manuels scolaires"
            rule.onNodeWithText(professional).performScrollTo().assertIsDisplayed()
            if (context.packageName == "cm.naxa.naxahotel") {
                check(context.applicationInfo.loadLabel(context.packageManager).toString() == "SUITE by Naxa")
                rule.onNodeWithText("SUITE by Naxa").assertExists()
                rule.onNodeWithText("NAXA HOTEL").assertDoesNotExist()
            }
            capture("home")
            rule.onNodeWithText(professional).performScrollTo().performClick()
            rule.onNodeWithText("Session indisponible. Connectez-vous via le service autorisé.").assertExists()
            scenario.recreate()
            rule.onNodeWithText("Session indisponible. Connectez-vous via le service autorisé.").assertExists()
            rule.onNodeWithText("Valider en ligne").assertDoesNotExist()
            rule.onNodeWithText("Session indisponible. Connectez-vous via le service autorisé.").assertIsDisplayed()
            if (context.packageName == "cm.naxa.naxahotel") {
                rule.onNodeWithText("SUITE by Naxa").assertExists()
                rule.onNodeWithText("NAXA HOTEL").assertDoesNotExist()
            }
            capture("professional-restored")
            waitForTargetWindow()
            InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            rule.waitUntil(5_000) { rule.onAllNodesWithText(professional).fetchSemanticsNodes().size == 1 }
            rule.onNodeWithText(professional).assertExists()

            rule.onNodeWithText(professional).performScrollTo().performClick()
            rule.onNodeWithText("Retour à la démonstration").performScrollTo().performClick()
            rule.onNodeWithText(professional).assertExists()

            if (context.packageName == "cm.naxa.campus237") {
                rule.onNodeWithText(books).performScrollTo().performClick()
                rule.onNodeWithText("Session vérifiée indisponible. Aucun échange possible.").assertExists()
                scenario.recreate()
                rule.onNodeWithText("Session vérifiée indisponible. Aucun échange possible.").assertIsDisplayed()
                capture("campus-book-restored")
                waitForTargetWindow()
            InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                rule.waitUntil(5_000) { rule.onAllNodesWithText(books).fetchSemanticsNodes().size == 1 }
                rule.onNodeWithText(books).assertExists()
                rule.onNodeWithText(books).performScrollTo().performClick()
                rule.onNodeWithText("Retour").performScrollTo().performClick()
                rule.onNodeWithText(books).assertExists()
            }
        }
    }
}
