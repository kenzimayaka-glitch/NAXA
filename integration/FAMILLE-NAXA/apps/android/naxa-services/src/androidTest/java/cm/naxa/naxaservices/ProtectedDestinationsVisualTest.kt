package cm.naxa.naxaservices

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.UiAutomation
import android.content.res.Configuration
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.os.SystemClock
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

    @Test fun visualDeltaWithLocalSites() {
        val delta = listOf(AppRoute.DASHBOARD, AppRoute.AGENDA, AppRoute.PRESSING, AppRoute.WORK_ORDERS,
            AppRoute.CASH, AppRoute.SERVICES, AppRoute.CUSTOMERS, AppRoute.STOCK, AppRoute.REPORTS,
            AppRoute.MENU, AppRoute.APPEARANCE, AppRoute.PURCHASES, AppRoute.OBJECTIVES,
            AppRoute.LOCAL_ACCOUNT, AppRoute.LOCAL_SITES)
        check(delta.size == 15 && routes.none { it.route in delta })
        capture(delta.map {
            RouteProof(it, provenance = when(it) {
                AppRoute.WORK_ORDERS -> "garage_in_memory"
                AppRoute.LOCAL_ACCOUNT, AppRoute.LOCAL_SITES -> "offline_two_sites"
                else -> "pressing_in_memory"
            })
        }, true)
    }

    @Test fun roleEntryAndRefusal() {
        val pairs = listOf(
            Triple("promoter", AppRoute.CHARGES, AppRoute.WORK_ORDERS),
            Triple("network_manager", AppRoute.NETWORK, AppRoute.CHARGES),
            Triple("site_manager", AppRoute.TEAM, AppRoute.ORGANIZATION),
            Triple("cashier", AppRoute.CASH, AppRoute.TEAM),
            Triple("receptionist", AppRoute.AGENDA, AppRoute.BILLING),
            Triple("hair_stylist", AppRoute.SERVICES, AppRoute.TAXES),
            Triple("pressing_operator", AppRoute.PRESSING, AppRoute.REPORTS),
            Triple("stock_manager", AppRoute.PURCHASES, AppRoute.CASH),
            Triple("accountant", AppRoute.TAXES, AppRoute.STOCK),
            Triple("workstation_manager", AppRoute.HELP, AppRoute.SUBSCRIPTIONS)
        )
        for ((role, allowed, denied) in pairs) {
            val profile = if (role == "hair_stylist") "coiffure" else "pressing"
            check(canAccessConfiguredRoute(allowed, role, profile)) { role }
            check(!canAccessConfiguredRoute(denied, role, profile)) { role }
            check(!canAccessConfiguredRoute(AppRoute.CUSTOMER_PROMOTIONS, role, profile) || role == "promoter")
        }
    }

    @Test fun captureSeventeenConfiguredDestinationsWithSyntheticSession() = capture(routes, false)

    private fun capture(routes: List<RouteProof>, delta: Boolean) {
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
        check(routes.map { it.route }.toSet().size == (if (delta) 15 else 17))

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
        val automation = instrumentation.uiAutomation
        val serviceInfo = automation.serviceInfo
        val oldFlags = serviceInfo.flags
        try {
            serviceInfo.flags = oldFlags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
            automation.serviceInfo = serviceInfo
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
                        val member = account.copy(defaultLocale = current.lang, activityProfile = if (current.proof.route == AppRoute.WORK_ORDERS) "garage" else "pressing")
                        val density = LocalDensity.current.density
                        CompositionLocalProvider(
                            LocalConfiguration provides config,
                            LocalContext provides context,
                            LocalDensity provides Density(density, scale)
                        ) {
                            NaxaServicesTheme(light = !current.dark) {
                                Box(Modifier.safeDrawingPadding()) {
                                    ErpScreen(
                                        current.proof.route in setOf(AppRoute.LOCAL_ACCOUNT, AppRoute.LOCAL_SITES), current.proof.route, api, session.copy(account = member), repository,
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
                    check(canAccessConfiguredRoute(proof.route, account.roleCode, if (proof.route == AppRoute.WORK_ORDERS) "garage" else account.activityProfile))
                    screen.runOnUiThread { state.value = Scenario(proof, lang, dark) }
                    screen.waitForIdle()
                    if (delta) {
                        screen.onNodeWithText("Access denied").assertDoesNotExist()
                        screen.onNodeWithText("Accès non autorisé").assertDoesNotExist()
                        screen.onNodeWithTag("ns-active-organization")
                            .assertIsDisplayed().assertTextEquals(account.organizationName)
                        val texts = screen.onAllNodes(SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.Text), useUnmergedTree = true)
                        check(texts.fetchSemanticsNodes().size >= 3)
                    } else {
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
                    }
                    screen.onNodeWithTag("ns-header-drawer").assertIsDisplayed()
                    screen.onNodeWithTag("ns-header-actions").assertIsDisplayed()
                    captureUnobscured(automation, activity, image)
                    rows += "$prefix,first_render_only,$image"
                } catch (failure: AssertionError) {
                    rows += "$prefix,assertion_failed,"
                    failed += "$image: ${failure.message}"
                }
                saveManifest()
            }
            check(rows.size == 1 + scenarios.size)
            check(failed.isEmpty()) { failed.joinToString("\n") }
        } finally {
            serviceInfo.flags = oldFlags
            automation.serviceInfo = serviceInfo
            screen.runOnUiThread { activity.setContent {} }
            screen.waitForIdle()
            db.close()
        }
    }

    private data class CaptureFocus(
        val focused: List<Pair<Int, String?>>,
        val active: String?,
        val windows: List<String>,
    ) {
        fun ownedBy(expected: String): Boolean =
            active == expected && focused.isNotEmpty() && focused.all { it.second == expected }

        fun foreignTo(expected: String): Boolean =
            (active != null && active != expected) || focused.any { it.second != null && it.second != expected }
    }

    private fun captureFocus(automation: UiAutomation): CaptureFocus {
        val windows = automation.windows
        return CaptureFocus(
            windows.filter { it.isFocused }.map { it.id to it.root?.packageName?.toString() },
            automation.rootInActiveWindow?.packageName?.toString(),
            windows.map { "${it.type}:${it.title}" },
        )
    }

    private fun captureUnobscured(automation: UiAutomation, activity: MainActivity, image: String) {
        val expected = activity.packageName
        val deadline = SystemClock.uptimeMillis() + 5000L
        // Compose semantics can be ready before SurfaceFlinger presents the new tree.
        val earliestCapture = SystemClock.uptimeMillis() + 500L
        var previousPixels: List<Int>? = null
        var stablePixelFrames = 0
        var previous: CaptureFocus? = null
        var last: CaptureFocus
        do {
            val before = captureFocus(automation)
            last = before
            // A foreign window is not a transient missing snapshot. Never dismiss or wait it out.
            if (before.foreignTo(expected)) break
            if (SystemClock.uptimeMillis() >= earliestCapture && before.ownedBy(expected) && before.focused == previous?.focused) {
                val shot = checkNotNull(automation.takeScreenshot())
                try {
                    val after = captureFocus(automation)
                    last = after
                    if (after.foreignTo(expected)) break
                    if (after.ownedBy(expected) && after.focused == before.focused) {
                        val pixels = (9..89 step 3).flatMap { y ->
                            (5..95 step 3).map { x -> shot.getPixel(shot.width * x / 100, shot.height * y / 100) }
                        }
                        stablePixelFrames = if (pixels == previousPixels) stablePixelFrames + 1 else 1
                        previousPixels = pixels
                        if (stablePixelFrames >= 3) {
                            activity.openFileOutput(image, 0).use { check(shot.compress(Bitmap.CompressFormat.PNG, 100, it)) }
                            return
                        }
                        previous = after
                        SystemClock.sleep(100L)
                        continue
                    }
                } finally {
                    shot.recycle()
                }
                previous = null
                previousPixels = null
                stablePixelFrames = 0
            } else {
                previous = before.takeIf { it.ownedBy(expected) }
            }
            SystemClock.sleep(80L)
        } while (SystemClock.uptimeMillis() < deadline)
        throw AssertionError(
            "PROTECTED_CAPTURE_REJECTED $image focused=${last.focused} active=${last.active} windows=${last.windows}"
        )
    }
}
