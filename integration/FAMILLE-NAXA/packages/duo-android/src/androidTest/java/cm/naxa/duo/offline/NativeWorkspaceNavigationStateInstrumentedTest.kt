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
    private val englishHotel get() = context.packageName == "cm.naxa.naxahotel" && context.resources.configuration.locales[0].language == "en"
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

    @Test fun estimateSurvivesRecreationAndRejectsReversedDates() {
        if (context.packageName != "cm.naxa.naxahotel") return
        launch().use { scenario ->
            rule.onNodeWithTag("stay-open").performScrollTo().performClick()
            rule.onNodeWithTag("stay-start").performScrollTo().performTextInput("2028-02-28")
            rule.onNodeWithTag("stay-end").performScrollTo().performTextInput("2028-02-27")
            rule.onNodeWithTag("stay-price").performScrollTo().performTextInput("35000")
            rule.onNodeWithTag("stay-result").assertTextEquals(
                if (englishHotel) "Departure must follow arrival." else "Le départ doit suivre l’arrivée.")
            rule.onNodeWithTag("stay-end").performScrollTo().performTextReplacement("2028-03-01")
            val expected = (if (englishHotel) "Nights: " else "Nuitées : ") + "2 · 70 000 FCFA"
            rule.onNodeWithTag("stay-result").assertTextEquals(expected)
            scenario.recreate()
            rule.onNodeWithTag("stay-result").performScrollTo().assertTextEquals(expected)
            rule.onNodeWithTag("stay-reset").performScrollTo().performClick()
            rule.onNodeWithText(expected).assertDoesNotExist()
        }
    }

    @Test fun multipleRoomsCannotOverflowOrCreateABooking() {
        if (context.packageName != "cm.naxa.naxahotel") return
        launch().use { scenario ->
            rule.onNodeWithTag("stay-open").performScrollTo().performClick()
            fun set(tag: String, value: String) {
                rule.onNodeWithTag("stay-" + tag).performScrollTo().performTextReplacement(value)
            }
            set("start", "2028-12-31")
            set("end", "2029-01-03")
            set("price", "35000")
            set("rooms", "0")
            rule.onNodeWithTag("stay-result").assertTextEquals(
                if (englishHotel) "Enter a positive room count." else "Nombre de chambres invalide.")
            set("rooms", "2")
            val expected = if (englishHotel) "Nights: 3 · Rooms: 2 · 210 000 FCFA"
                else "Nuitées : 3 · Chambres : 2 · 210 000 FCFA"
            rule.onNodeWithTag("stay-result").assertTextEquals(expected)
            scenario.recreate()
            rule.onNodeWithTag("stay-result").performScrollTo().assertTextEquals(expected)
            set("rooms", "9223372036854775807")
            rule.onNodeWithTag("stay-result").assertTextEquals(if (englishHotel)
                "Check the rate and room count." else "Vérifiez le tarif et le nombre de chambres.")
            rule.onNodeWithTag("stay-reset").performScrollTo().performClick()
            rule.onNodeWithTag("stay-rooms").assertTextContains("1")
        }
    }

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
        fun title(key:String):String = context.getString(context.resources.getIdentifier(key,"string",context.packageName))
        val campus = context.packageName == "cm.naxa.campus237"
        val professional = if(campus) title("campus_professional_title") else if (englishHotel) "Open professional workspace" else "Ouvrir l’espace professionnel"
        val books = if(campus) title("campus_books_title") else ""
        launch().use { scenario ->
            rule.waitUntil(5_000) { context.resources.configuration.fontScale >= 1.49f }
            rule.onNodeWithText(professional).performScrollTo().assertIsDisplayed()
            if (context.packageName == "cm.naxa.naxahotel") {
                check(context.applicationInfo.loadLabel(context.packageManager).toString() == "SUITE by Naxa")
                rule.onNodeWithText("SUITE by Naxa").assertExists()
                rule.onNodeWithText("NAXA HOTEL").assertDoesNotExist()
            }
            capture("home")
            rule.onNodeWithText(professional).performScrollTo().performClick()
            rule.onNodeWithText(if (englishHotel) "Session unavailable. Sign in through the authorised service." else "Session indisponible. Connectez-vous via le service autorisé.").assertExists()
            scenario.recreate()
            rule.onNodeWithText(if (englishHotel) "Session unavailable. Sign in through the authorised service." else "Session indisponible. Connectez-vous via le service autorisé.").assertExists()
            rule.onNodeWithText(if (englishHotel) "Confirm online" else "Valider en ligne").assertDoesNotExist()
            rule.onNodeWithText(if (englishHotel) "Session unavailable. Sign in through the authorised service." else "Session indisponible. Connectez-vous via le service autorisé.").assertIsDisplayed()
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
            rule.onNodeWithText(if (englishHotel) "Back to demo" else "Retour à la démonstration").performScrollTo().performClick()
            rule.onNodeWithText(professional).assertExists()

            if (context.packageName == "cm.naxa.campus237") {
                rule.onNodeWithText(books).performScrollTo().performClick()
                rule.onNode(hasText("Session vérifiée indisponible. Aucun échange possible.") or hasText("Verified session unavailable. No exchange possible.")).assertExists()
                scenario.recreate()
                rule.onNode(hasText("Session vérifiée indisponible. Aucun échange possible.") or hasText("Verified session unavailable. No exchange possible.")).assertIsDisplayed()
                capture("campus-book-restored")
                waitForTargetWindow()
                InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                rule.waitUntil(5_000) { rule.onAllNodesWithText(books).fetchSemanticsNodes().size == 1 }
                rule.onNodeWithText(books).assertExists()
                rule.onNodeWithText(books).performScrollTo().performClick()
                rule.onNode(hasText("Fermer") or hasText("Close")).performScrollTo().performClick()
                rule.onNodeWithText(books).assertExists()
            }
        }
    }
}
