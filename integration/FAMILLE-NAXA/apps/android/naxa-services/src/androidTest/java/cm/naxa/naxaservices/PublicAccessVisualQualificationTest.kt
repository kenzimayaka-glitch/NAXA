package cm.naxa.naxaservices

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.os.SystemClock
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.Locale
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/** Real MainActivity navigation, without submitting any account or recovery request. */
@RunWith(AndroidJUnit4::class)
class PublicAccessVisualQualificationTest {
    private val app = createAndroidComposeRule<MainActivity>()
    private val fixture = object : ExternalResource() {
        private lateinit var preferences: NaxaServicesPreferences
        private lateinit var originalLocale: String
        private lateinit var originalMode: String
        private var originalStart = 0
        private var originalEnd = 0
        private var originalTorch = false

        override fun before() {
            preferences = NaxaServicesPreferences(InstrumentationRegistry.getInstrumentation().targetContext)
            originalLocale = preferences.locale()
            originalMode = preferences.themeMode()
            originalStart = preferences.nightStart()
            originalEnd = preferences.nightEnd()
            originalTorch = preferences.flashlightEnabled()
            preferences.saveLocale("fr")
            // Set before the activity's first composition. The visual baseline is not a torch-effect test.
            preferences.saveTheme("light", originalStart, originalEnd, false)
        }

        override fun after() {
            preferences.saveLocale(originalLocale)
            preferences.saveTheme(originalMode, originalStart, originalEnd, originalTorch)
        }
    }

    @get:Rule val rules: RuleChain = RuleChain.outerRule(fixture).around(app)

    @Test fun publicLoginAndRecoveryFrenchEnglishLightDark() {
        val prefs = NaxaServicesPreferences(app.activity)
        check(!prefs.flashlightEnabled())
        for (language in listOf("fr", "en")) {
            for (light in listOf(true, false)) {
                app.onNodeWithTag("ns-route-LOGIN", useUnmergedTree = true).assertExists()
                if (prefs.locale() != language) {
                    app.onNodeWithTag("locale-" + language).performScrollTo().performClick()
                    app.waitForIdle()
                }
                if (prefs.isLightNow() != light) {
                    app.onNodeWithTag("login-theme-toggle").performScrollTo().performClick()
                    app.waitForIdle()
                }
                val configuration = Configuration(app.activity.resources.configuration).apply {
                    setLocale(Locale.forLanguageTag(language))
                }
                val resources = app.activity.createConfigurationContext(configuration).resources
                val suffix = language + if (light) "-light" else "-dark"
                app.onNodeWithText(resources.getString(R.string.login_title)).performScrollTo().assertIsDisplayed()
                app.onNodeWithTag("login-theme-toggle").assertTextEquals(
                    resources.getString(if (light) R.string.dark_mode else R.string.light_mode)
                )
                app.onNodeWithTag("night-torch-animation", useUnmergedTree = true).assertDoesNotExist()
                snapshot("login-" + suffix, light)
                val forgot = app.onNode(hasText(resources.getString(R.string.forgot_password)) and hasClickAction())
                forgot.performScrollTo().assertIsDisplayed().assertIsEnabled().performClick()

                app.onNodeWithTag("ns-route-RECOVERY", useUnmergedTree = true).assertExists()
                val title = app.onNodeWithText(resources.getString(R.string.recovery_title))
                title.performScrollTo().assertIsDisplayed()
                val submit = app.onNode(hasText(resources.getString(R.string.send_recovery)) and hasClickAction())
                submit.performScrollTo().assertIsDisplayed().assertIsNotEnabled()
                title.performScrollTo()
                snapshot("recovery-" + suffix, light)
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
    }

    private fun snapshot(name: String, light: Boolean? = null) {
        app.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        if (InstrumentationRegistry.getArguments().getString("nsPublicVisualCapture") != "true") return
        if (light == null) {
            val bitmap = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
            try { saveFrame(name, bitmap) } finally { bitmap.recycle() }
            return
        }

        // Semantics idleness does not guarantee that Android's window/compositor has painted.
        // Compare the app area only (not moving status/nav bar elements) and require its expected paper color.
        var previous: List<Int>? = null
        var stable = 0
        val settlingSamples = 60
        repeat(settlingSamples) { sample ->
            SystemClock.sleep(120)
            val bitmap = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
            try {
                fun pixel(x: Int, y: Int) = bitmap.getPixel(bitmap.width * x / 100, bitmap.height * y / 100)
                val frame = (8..92 step 3).flatMap { y -> (3..97 step 3).map { x -> pixel(x, y) } }
                val paperMatches = listOf(3, 97).all { x ->
                    (15..85 step 10).all { y ->
                        val color = pixel(x, y)
                        val rgb = listOf(Color.red(color), Color.green(color), Color.blue(color))
                        if (light) rgb.all { it >= 235 } else rgb.all { it <= 40 }
                    }
                }
                stable = if (paperMatches && frame == previous) stable + 1 else 0
                if (stable >= 3) {
                    saveFrame(name, bitmap)
                    return
                }
                if (sample == settlingSamples - 1) saveFrame("unstable-" + name, bitmap)
                previous = if (paperMatches) frame else null
            } finally { bitmap.recycle() }
        }
        error("No stable painted frame with the expected theme for " + name)
    }

    private fun saveFrame(name: String, bitmap: Bitmap) {
        val target = InstrumentationRegistry.getInstrumentation().targetContext
        File(target.filesDir, "public-visual-" + name + ".png").outputStream().use {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }
}
