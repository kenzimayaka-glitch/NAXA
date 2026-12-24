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

    private fun capture(name: String) {
        check(name in setOf("home", "professional-restored", "campus-book-restored"))
        rule.waitForIdle()
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        rule.waitUntil(5_000) { automation.rootInActiveWindow?.packageName?.toString() == context.packageName }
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
        val campus = context.packageName == "cm.naxa.campus237"
        fun campusLabel(key:String,fallback:String):String {
            if(!campus)return fallback
            val id=context.resources.getIdentifier(key,"string",context.packageName)
            return if(id==0)fallback else context.getString(id)
        }
        val professionalLabel=campusLabel("campus_professional_title","Ouvrir l’espace professionnel")
        val booksLabel=campusLabel("campus_books_title","Bourse aux manuels scolaires")
        launch().use { scenario ->
            rule.waitUntil(5_000) { context.resources.configuration.fontScale >= 1.49f }
            rule.onNodeWithText(professionalLabel).performScrollTo().assertIsDisplayed()
            if (context.packageName == "cm.naxa.campus237") {
                check(context.applicationInfo.loadLabel(context.packageManager).toString() == "NAXA Edu")
                rule.onNodeWithText("NAXA Edu").assertExists()
                rule.onNodeWithText("Campus237").assertDoesNotExist()
            }
            capture("home")
            rule.onNodeWithText(professionalLabel).performScrollTo().performClick()
            rule.onNodeWithText("Session indisponible. Connectez-vous via le service autorisé.").assertExists()
            scenario.recreate()
            rule.onNodeWithText("Session indisponible. Connectez-vous via le service autorisé.").assertExists()
            rule.onNodeWithText("Valider en ligne").assertDoesNotExist()
            rule.onNodeWithText("Session indisponible. Connectez-vous via le service autorisé.").assertIsDisplayed()
            capture("professional-restored")
            InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            rule.onNodeWithText(professionalLabel).assertExists()

            rule.onNodeWithText(professionalLabel).performScrollTo().performClick()
            rule.onNodeWithText(if (context.packageName == "cm.naxa.campus237") "Fermer" else "Retour à la démonstration").performScrollTo().performClick()
            rule.onNodeWithText(professionalLabel).assertExists()

            if (context.packageName == "cm.naxa.campus237") {
                rule.onNodeWithText(booksLabel).performScrollTo().performClick()
                rule.onNodeWithText("Session vérifiée indisponible. Aucun échange possible.").assertExists()
                scenario.recreate()
                rule.onNodeWithText("Session vérifiée indisponible. Aucun échange possible.").assertIsDisplayed()
                capture("campus-book-restored")
                InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                rule.onNodeWithText(booksLabel).assertExists()
                rule.onNodeWithText(booksLabel).performScrollTo().performClick()
                rule.onNodeWithText("Fermer").performScrollTo().performClick()
                rule.onNodeWithText(booksLabel).assertExists()
            }
        }
    }
}
