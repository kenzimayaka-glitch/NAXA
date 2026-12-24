package cm.naxa.naxaservices

import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.Locale
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Real MainActivity navigation, without submitting any account or recovery request. */
@RunWith(AndroidJUnit4::class)
class PublicAccessVisualQualificationTest {
    @get:Rule val app = createAndroidComposeRule<MainActivity>()

    @Test fun publicLoginAndRecoveryFrenchEnglishLightDark() {
        val prefs = NaxaServicesPreferences(app.activity)
        val originalLocale = prefs.locale()
        val originalMode = prefs.themeMode()
        val originalTorch = prefs.flashlightEnabled()
        try {
            for (language in listOf("fr", "en")) {
                for (light in listOf(true, false)) {
                    app.onNodeWithTag("ns-route-LOGIN", useUnmergedTree = true).assertExists()
                    if (prefs.locale() != language) {
                        app.onNodeWithTag("locale-" + language).performScrollTo().performClick()
                        app.waitForIdle()
                    }
                    // No long decorative flash in the frame; restore the user's setting afterwards.
                    if (prefs.isLightNow() != light) {
                        prefs.saveTheme(prefs.themeMode(), prefs.nightStart(), prefs.nightEnd(), false)
                        app.onNodeWithTag("login-theme-toggle").performScrollTo().performClick()
                        app.waitForIdle()
                    }
                    val configuration = Configuration(app.activity.resources.configuration).apply {
                        setLocale(Locale.forLanguageTag(language))
                    }
                    val resources = app.activity.createConfigurationContext(configuration).resources
                    val suffix = language + if (light) "-light" else "-dark"
                    app.onNodeWithText(resources.getString(R.string.login_title)).performScrollTo().assertIsDisplayed()
                    snapshot("login-" + suffix)
                    val forgot = app.onNode(hasText(resources.getString(R.string.forgot_password)) and hasClickAction())
                    forgot.performScrollTo().assertIsDisplayed().assertIsEnabled().performClick()

                    app.onNodeWithTag("ns-route-RECOVERY", useUnmergedTree = true).assertExists()
                    val title = app.onNodeWithText(resources.getString(R.string.recovery_title))
                    title.performScrollTo().assertIsDisplayed()
                    val submit = app.onNode(hasText(resources.getString(R.string.send_recovery)) and hasClickAction())
                    submit.performScrollTo().assertIsDisplayed().assertIsNotEnabled()
                    title.performScrollTo()
                    snapshot("recovery-" + suffix)
                    val identifier = app.onNode(hasText(resources.getString(R.string.login_identifier)) and hasSetTextAction())
                    identifier.performScrollTo().performTextReplacement("NS-000000")
                    submit.performScrollTo().assertIsEnabled()
                    // An enabled form is not evidence of delivery. Never click submit.
                    val back = app.onNodeWithTag("recovery-back-to-login")
                    back.assertTextEquals(resources.getString(R.string.back_to_login))
                        .assertIsDisplayed().assertIsEnabled().performClick()
                    try {
                        app.waitUntil(timeoutMillis = 5_000) {
                            app.onAllNodesWithTag("ns-route-LOGIN", useUnmergedTree = true)
                                .fetchSemanticsNodes().size == 1
                        }
                    } catch (error: androidx.compose.ui.test.ComposeTimeoutException) {
                        snapshot("recovery-return-failure-" + suffix)
                        throw error
                    }
                    app.onNodeWithTag("ns-route-RECOVERY", useUnmergedTree = true).assertDoesNotExist()
                    app.onNodeWithTag("login-submit").performScrollTo().assertIsNotEnabled()
                }
            }
        } finally {
            prefs.saveLocale(originalLocale)
            prefs.saveTheme(originalMode, prefs.nightStart(), prefs.nightEnd(), originalTorch)
        }
    }

    private fun snapshot(name: String) {
        app.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        if (InstrumentationRegistry.getArguments().getString("nsPublicVisualCapture") != "true") return
        val bitmap = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        try {
            File(instrumentation.targetContext.filesDir, "public-visual-" + name + ".png").outputStream().use {
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        } finally {
            bitmap.recycle()
        }
    }
}
