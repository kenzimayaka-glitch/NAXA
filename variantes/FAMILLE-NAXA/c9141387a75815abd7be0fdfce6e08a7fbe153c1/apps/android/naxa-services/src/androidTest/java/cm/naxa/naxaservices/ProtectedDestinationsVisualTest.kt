package cm.naxa.naxaservices

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.UiAutomation
import android.content.res.Configuration
import android.graphics.Bitmap
import android.net.ConnectivityManager
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cm.naxa.naxaservices.auth.AuthAccount
import cm.naxa.naxaservices.auth.AuthApi
import cm.naxa.naxaservices.auth.AuthSession
import cm.naxa.naxaservices.auth.AuthSite
import cm.naxa.naxaservices.data.LocalQueueOwner
import cm.naxa.naxaservices.data.NaxaServicesLocalRepository
import cm.naxa.naxaservices.data.NsServicesDatabase
import java.util.Locale
import java.util.UUID
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Proves initial rendering of actual Compose destinations, not authentication or hosted service results. */
@RunWith(AndroidJUnit4::class)
class ProtectedDestinationsVisualTest {
    @get:Rule val screen = createAndroidComposeRule<MainActivity>()

    private data class RouteProof(
        val route: AppRoute,
        val fr: String = "",
        val en: String = fr,
        val titleId: Int = 0,
        val provenance: String,
        val translationOpen: Boolean = false
    )

    private val routes = listOf(
        RouteProof(AppRoute.CUSTOMER_PROMOTIONS, "Parrainage client et roue", "Customer referrals and wheel", provenance = "unconfigured_service"),
        RouteProof(AppRoute.NOTIFICATIONS, "Notifications sur cet appareil", "Notifications on this device", provenance = "unconfigured_service"),
        RouteProof(AppRoute.TEAM, titleId = R.string.team_access_admin_title, provenance = "unconfigured_service"),
        RouteProof(AppRoute.ORGANIZATION, "Organisation et modèle d’exploitation", "Organization and operating model", provenance = "two_synthetic_sites_no_remote_data"),
        RouteProof(AppRoute.NETWORK, "Pilotage du réseau", "Network overview", provenance = "two_synthetic_sites_no_remote_data"),
        RouteProof(AppRoute.SITES, "Points de vente autonomes", "Independent locations", provenance = "two_synthetic_sites_no_remote_data"),
        RouteProof(AppRoute.WORKSTATIONS, "Emplacements et postes de travail", "Locations and workstations", provenance = "two_synthetic_sites_no_remote_data"),
        RouteProof(AppRoute.SECURITY, titleId = R.string.recovery_queue_title, provenance = "unconfigured_service"),
        RouteProof(AppRoute.SETTINGS, "Paramètres et synchronisation", "Settings and synchronization", provenance = "local_preferences_no_remote_data"),
        RouteProof(AppRoute.HELP, "Assistance et briefings", "Support and briefings", provenance = "local_empty_room"),
        RouteProof(AppRoute.PROFILE, "Profil", "Profile", provenance = "synthetic_account_without_photo"),
        RouteProof(AppRoute.BILLING, "Facturation, crédits et remboursements", "Invoicing, credit and refunds", provenance = "local_empty_room"),
        RouteProof(AppRoute.SUBSCRIPTIONS, "Abonnement NAXA SERVICES", "NAXA SERVICES subscription", provenance = "unconfigured_service"),
        RouteProof(AppRoute.TAXES, "Taxes et impôts", "Taxes", provenance = "local_empty_room"),
        RouteProof(AppRoute.TEAM_PERFORMANCE, "Présences, horaires et rémunérations variables", "Attendance, working hours and variable pay", provenance = "local_empty_room"),
        RouteProof(AppRoute.AI_INSIGHTS, "Activité et prévisions", "Activity and forecasts", provenance = "local_empty_room"),
        RouteProof(AppRoute.LIVECHAT, "Livechat et assistance", "Livechat and support", provenance = "local_empty_room")
    )

    private data class Scenario(val proof: RouteProof, val lang: String, val dark: Boolean)

    @Test fun captureSeventeenConfiguredDestinationsWithSyntheticSession() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val args = InstrumentationRegistry.getArguments()
        assumeTrue(args.getString("nsProtectedVisualCapture") == "true")
        val scaleLabel = args.getString("nsProtectedScale") ?: "1.0"
        require(scaleLabel in setOf("1.0", "1.5"))
        val scale = scaleLabel.toFloat()
        check(BuildConfig.AUTH_FUNCTION_URL.isBlank() && BuildConfig.SUPABASE_ANON_KEY.isBlank() &&
            BuildConfig.REFERRALS_FUNCTION_URL.isBlank() && BuildConfig.ACCOUNTING_FUNCTION_URL.isBlank()) {
            "Protected visual fixture requires an APK built without network endpoints or credentials."
        }
        val activity = screen.activity
        val connectivity = activity.getSystemService(ConnectivityManager::class.java)
        check(connectivity?.activeNetwork == null) { "Protected visual fixture requires an emulator without active network." }
        check(routes.map { it.route }.toSet().size == 17)

        val org = "fixture-protected-" + UUID.randomUUID()
        val sites = listOf(
            AuthSite("fixture-site-a", "A", "Atelier Akwa", "", ""),
            AuthSite("fixture-site-b", "B", "Atelier Bonabéri", "", "")
        )
        val account = AuthAccount("fixture-member", "Responsable de recette", "promoter", org,
            "Atelier de recette", "multi_site_network", "fr", sites.map { it.id }, sites, "pressing")
        val session = AuthSession("", "", 3600, false, account, "fixture-protected-device")
        val db = Room.inMemoryDatabaseBuilder(activity, NsServicesDatabase::class.java).build()
        val repository = NaxaServicesLocalRepository(db, LocalQueueOwner(org, account.memberId, session.deviceId))
        val api = AuthApi(activity)
        val prefs = NaxaServicesPreferences(activity)
        val scenarios = routes.flatMap { route ->
            listOf("fr", "en").flatMap { lang -> listOf(false, true).map { Scenario(route, lang, it) } }
        }
        val state = mutableStateOf(scenarios.first())
        val rows = mutableListOf("route,locale,theme,font_scale,role,source,english_text_gap,proof,artifact")
        val failed = mutableListOf<String>()
        val manifest = "protected-coverage-$scaleLabel.csv"
        fun saveManifest() {
            activity.openFileOutput(manifest, 0).bufferedWriter().use { it.write(rows.joinToString("\n", postfix = "\n")) }
        }
        try {
            screen.runOnUiThread {
                activity.setContent {
                    val current = state.value
                    key(current) {
                        val config = remember(current) {
                            Configuration(activity.resources.configuration).apply {
                                setLocale(Locale.forLanguageTag(current.lang))
                                fontScale = scale
                            }
                        }
                        val context = remember(config) { workspaceContext(activity, config) }
                        val member = account.copy(defaultLocale = current.lang)
                        val density = LocalDensity.current.density
                        CompositionLocalProvider(
                            LocalConfiguration provides config,
                            LocalContext provides context,
                            LocalDensity provides Density(density, scale)
                        ) {
                            NaxaServicesTheme(light = !current.dark) {
                                Box(Modifier.safeDrawingPadding()) {
                                    ErpScreen(
                                        false, current.proof.route, api, session.copy(account = member), repository,
                                        member.displayName, member.roleCode, !current.dark,
                                        {}, {}, {}, null, {}, prefs, current.lang, {}, {}, member.activityProfile,
                                        {}, false, 0, {}, {}
                                    )
                                }
                            }
                        }
                    }
                }
            }
            for ((proof, lang, dark) in scenarios) {
                val theme = if (dark) "dark" else "light"
                val image = "protected-${proof.route.name}-$lang-$theme-$scaleLabel.png"
                val prefix = "${proof.route.name},$lang,$theme,$scaleLabel,promoter,${proof.provenance},${proof.translationOpen && lang == "en"}"
                try {
                    check(canAccessConfiguredRoute(proof.route, account.roleCode, account.activityProfile))
                    screen.runOnUiThread { state.value = Scenario(proof, lang, dark) }
                    screen.waitForIdle()
                    val label = if (proof.titleId != 0) {
                        val config = Configuration(activity.resources.configuration).apply { setLocale(Locale.forLanguageTag(lang)) }
                        activity.createConfigurationContext(config).getString(proof.titleId)
                    } else if (lang == "en") proof.en else proof.fr
                    val title = if (proof.route == AppRoute.CUSTOMER_PROMOTIONS) {
                        // The drawer remains composed off-screen and repeats the localized label.
                        screen.onNodeWithTag("ns-customer-promotions-title").assertTextEquals(label)
                    } else {
                        screen.onNodeWithText(label)
                    }
                    title.assertIsDisplayed()
                    screen.onNodeWithTag("ns-header-drawer").assertIsDisplayed()
                    screen.onNodeWithTag("ns-header-actions").assertIsDisplayed()
                    captureUnobscured(instrumentation.uiAutomation, activity, image)
                    rows += "$prefix,first_render_only,$image"
                } catch (failure: AssertionError) {
                    rows += "$prefix,assertion_failed,"
                    failed += "$image: ${failure.message}"
                }
                saveManifest()
            }
            check(rows.size == 69)
            check(failed.isEmpty()) { failed.joinToString("\n") }
        } finally {
            screen.runOnUiThread { activity.setContent {} }
            screen.waitForIdle()
            db.close()
        }
    }
    private fun captureUnobscured(automation: UiAutomation, activity: MainActivity, image: String) {
        val info = automation.serviceInfo
        val oldFlags = info.flags
        try {
            info.flags = oldFlags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
            automation.serviceInfo = info
            requireAppWindow(automation, activity.packageName, image)
            val shot = checkNotNull(automation.takeScreenshot())
            try {
                requireAppWindow(automation, activity.packageName, image)
                activity.openFileOutput(image, 0).use { check(shot.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            } finally {
                shot.recycle()
            }
        } finally {
            info.flags = oldFlags
            automation.serviceInfo = info
        }
    }

    private fun requireAppWindow(automation: UiAutomation, expected: String, image: String) {
        val windows = automation.windows
        val focused = windows.filter { it.isFocused }.map { it.root?.packageName?.toString() }
        val active = automation.rootInActiveWindow?.packageName?.toString()
        if (focused.isEmpty() || focused.any { it != expected } || active != expected) {
            throw AssertionError(
                "PROTECTED_CAPTURE_REJECTED $image focused=$focused active=$active " +
                    "windows=${windows.map { "${it.type}:${it.title}" }}"
            )
        }
    }
}
