package cm.naxa.naxaservices

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.UiAutomation
import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Visual fixture for the real onboarding composables. It never creates an Auth session or
 * calls remote services; callbacks are test counters, not persisted onboarding acceptance.
 */
@RunWith(AndroidJUnit4::class)
class OnboardingVisualQualificationTest {
    @get:Rule val app = createAndroidComposeRule<MainActivity>()

    private data class Variant(val locale: String, val light: Boolean, val font: Float) {
        val en get() = locale == "en"
        val suffix get() = "$locale-${if (light) "light" else "dark"}-${(font * 100).toInt()}"
        fun text(fr: String, en: String) = if (this.en) en else fr
    }

    private val variants = listOf("fr", "en").flatMap { locale ->
        listOf(true, false).flatMap { light -> listOf(1f, 1.5f).map { Variant(locale, light, it) } }
    }

    @Test fun passwordRotationInitialAndDeniedSubmission() {
        var submitted: Pair<String, String>? = null
        matrix({ _ -> ChangePasswordScreen(false, null) { current, replacement ->
            check(submitted == null) { "The form submitted twice" }
            submitted = current to replacement
        } }) { v ->
            app.runOnIdle { submitted = null }
            val resources = app.activity.createConfigurationContext(configuration(v)).resources
            app.onNodeWithText(resources.getString(R.string.change_password_title))
                .performScrollTo().assertIsDisplayed()
            capture("change-password", v)
            val submit = app.onNodeWithTag("ns-password-submit")
            submit.performScrollTo().assertIsDisplayed().assertIsNotEnabled()
            fun enter(tag: String, value: String) = app.onNodeWithTag(tag)
                .performScrollTo().performTextReplacement(value)
            // These literals are disconnected test inputs, never accepted or sent by an auth service.
            val old = "FixtureOld8"
            val new = "FixtureNew9"
            enter("ns-password-current", old)
            enter("ns-password-new", old)
            enter("ns-password-confirm", old)
            submit.performScrollTo().assertIsNotEnabled()
            enter("ns-password-new", new)
            submit.performScrollTo().assertIsNotEnabled()
            app.runOnIdle { assertEquals(null, submitted) }
            enter("ns-password-confirm", new)
            // Once input is complete, dismiss a real keyboard before committing.
            // Compose's enabled semantic node does not prove the system overlay cleared the tap.
            val window = app.activity.window
            app.runOnIdle {
                window.currentFocus?.clearFocus()
                androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
                    .hide(androidx.core.view.WindowInsetsCompat.Type.ime())
            }
            app.waitUntil(timeoutMillis = 5_000) {
                androidx.core.view.ViewCompat.getRootWindowInsets(window.decorView)
                    ?.isVisible(androidx.core.view.WindowInsetsCompat.Type.ime()) == false
            }
            submit.performScrollTo().assertIsDisplayed().assertIsEnabled().performClick()
            app.runOnIdle { assertEquals(v.suffix, old to new, submitted) }
        }
    }

    @Test fun activitySetupPromoterAndStaffWaiting() {
        val staff = mutableStateOf(false)
        var chosen: String? = null
        var signedOut = 0
        matrix({ v ->
            ActivitySelectionScreen(v.locale, "pressing", !staff.value, false, null, { signedOut++ }, { chosen = it })
        }) { v ->
            app.runOnIdle { staff.value = false; chosen = null; signedOut = 0 }
            app.onNodeWithText(v.text("Choisir votre activité", "Choose your business activity"))
                .performScrollTo().assertIsDisplayed()
            capture("activity-setup-promoter", v)
            action(v.text("Confirmer mon activité", "Confirm activity"))
                .performScrollTo().assertIsDisplayed().assertIsEnabled().performClick()
            app.runOnIdle { assertEquals("pressing", chosen); staff.value = true }
            app.onNodeWithText(v.text("En attente du Promoteur", "Waiting for the organization owner"))
                .performScrollTo().assertIsDisplayed()
            capture("activity-setup-staff", v)
            action(v.text("Confirmer mon activité", "Confirm activity")).assertDoesNotExist()
            action(v.text("Se déconnecter", "Sign out")).performScrollTo().assertIsEnabled().performClick()
            app.runOnIdle { assertEquals(1, signedOut) }
        }
    }

    @Test fun legalAcceptancePendingAndDocumentsAvailable() {
        matrix({ v ->
            LegalAcceptanceScreen(v.locale, false, false, { _, _ -> error("Unexpected legal acceptance") }, false, null)
        }) { v ->
            app.onNodeWithText(v.text("Avant de commencer", "Before you start")).assertIsDisplayed()
            capture("legal-acceptance", v)
            lazyAction(v.text("Continuer", "Continue")).assertIsDisplayed().assertIsNotEnabled()
            lazyAction(v.text("Lire les conditions complètes", "Read full terms")).performClick()
            action(v.text("J’ai lu les conditions", "I have read the terms")).assertIsDisplayed().assertIsEnabled()
            capture("legal-terms-dialog", v)
            action(v.text("Fermer", "Close")).performClick()
            lazyAction(v.text("Lire la politique complète", "Read full privacy policy")).performClick()
            action(v.text("J’ai lu la politique", "I have read the policy")).assertIsDisplayed().assertIsEnabled()
            capture("legal-privacy-dialog", v)
            action(v.text("Fermer", "Close")).performClick()
            lazyAction(v.text("Continuer", "Continue")).assertIsNotEnabled()
        }
    }

    @Test fun discoveryFourStepsAndLocalCompletion() {
        var completed = 0
        matrix({ v -> DiscoveryScreen(v.locale) { completed++ } }) { v ->
            app.runOnIdle { completed = 0 }
            val titles = listOf(
                v.text("Votre activité, votre gestion", "Your business, your workspace"),
                v.text("Opérations et stocks", "Operations and inventory"),
                v.text("Pilotage au quotidien", "Daily management"),
                v.text("Votre organisation reste protégée", "Your organization stays protected"),
            )
            titles.forEachIndexed { index, title ->
                app.onNodeWithText(title).performScrollTo().assertIsDisplayed()
                capture("discovery-${index + 1}", v)
                action(if (index == 3) v.text("Commencer", "Start") else v.text("Suivant", "Next"))
                    .performScrollTo().assertIsDisplayed().assertIsEnabled().performClick()
            }
            app.runOnIdle { assertEquals(1, completed) }
        }
    }

    private fun action(label: String) = app.onNode(hasText(label) and hasClickAction())

    private fun lazyAction(label: String): SemanticsNodeInteraction {
        val matcher = hasText(label) and hasClickAction()
        app.onNode(hasScrollAction()).performScrollToNode(matcher)
        return app.onNode(matcher)
    }

    private fun configuration(v: Variant) = Configuration(app.activity.resources.configuration).apply {
        setLocale(Locale.forLanguageTag(v.locale))
        fontScale = v.font
    }

    private fun matrix(screen: @Composable (Variant) -> Unit, assertVariant: (Variant) -> Unit) {
        val current = mutableStateOf(variants.first())
        val activity = app.activity
        app.runOnUiThread {
            activity.setContent {
                val variant = current.value
                key(variant) {
                    val config = configuration(variant)
                    val context = workspaceContext(activity, config)
                    CompositionLocalProvider(
                        LocalConfiguration provides config,
                        LocalContext provides context,
                        LocalDensity provides Density(activity.resources.displayMetrics.density, variant.font),
                    ) {
                        NaxaServicesTheme(light = variant.light) {
                            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                                Box(Modifier.fillMaxSize().safeDrawingPadding()) { screen(variant) }
                            }
                        }
                    }
                }
            }
        }
        for (variant in variants) {
            app.runOnIdle { current.value = variant }
            app.waitForIdle()
            assertVariant(variant)
        }
    }

    private fun capture(state: String, variant: Variant) {
        app.waitForIdle()
        if (InstrumentationRegistry.getArguments().getString("nsOnboardingVisualCapture") != "true") return
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val automation = instrumentation.uiAutomation
        val info = automation.serviceInfo
        val originalFlags = info.flags
        val fileName = "onboarding-visual-$state-${variant.suffix}.png"
        try {
            info.flags = originalFlags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
            automation.serviceInfo = info
            // UiAutomation updates interactive windows asynchronously after the flags change.
            // Discard any candidate lacking positive app-ownership evidence either side of capture.
            val deadline = SystemClock.elapsedRealtime() + 2_000L
            do {
                if (unobscuredAppWindowReady(automation, fileName)) {
                    val bitmap = checkNotNull(automation.takeScreenshot())
                    try {
                        if (unobscuredAppWindowReady(automation, fileName)) {
                            File(instrumentation.targetContext.filesDir, fileName)
                                .outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
                            return
                        }
                    } finally {
                        bitmap.recycle()
                    }
                }
                SystemClock.sleep(100)
            } while (SystemClock.elapsedRealtime() < deadline)
            error("ONBOARDING_CAPTURE_REJECTED $fileName UiAutomation did not provide app focus before and after the frame")
        } finally {
            info.flags = originalFlags
            automation.serviceInfo = info
        }
    }

    /**
     * Compose semantics can still assert while a device ANR overlays the actual pixels.
     * Accept the app activity or a genuine app-owned dialog, but never a different focused window.
     * Crash/ANR events from the app are independently failed by the host-side visual gate.
     */
    private fun unobscuredAppWindowReady(automation: UiAutomation, fileName: String): Boolean {
        val expected = app.activity.packageName
        val windows = automation.windows
        val focused = windows.filter { it.isFocused }
        val focusedPackages = focused.map { it.root?.packageName?.toString() }
        val activePackage = automation.rootInActiveWindow?.packageName?.toString()
        check(focusedPackages.filterNotNull().all { it == expected } && (activePackage == null || activePackage == expected)) {
            "ONBOARDING_CAPTURE_REJECTED $fileName focused=$focusedPackages active=$activePackage " +
                "windows=${windows.map { "${it.type}:${it.title}" }}"
        }
        return focusedPackages.isNotEmpty() && focusedPackages.all { it == expected } && activePackage == expected
    }
}

