package cm.naxa.naxaservices

import android.content.res.Configuration
import android.net.ConnectivityManager
import androidx.activity.BackEventCompat
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Dispatches AndroidX back events through the production workspace callbacks.
 * This is not an OS-edge gesture, a rendered transition check or a TalkBack run.
 */
@RunWith(AndroidJUnit4::class)
class WorkspaceNavigationAccessibilityTest {
    @get:Rule val screen = createAndroidComposeRule<MainActivity>()

    @Test fun workspaceTabsAndNamedActionsPreserveStackOnCancelledBack() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("nsWorkspaceNavigationProof") == "true")
        val activity = screen.activity
        check(BuildConfig.AUTH_FUNCTION_URL.isBlank() && BuildConfig.SUPABASE_ANON_KEY.isBlank())
        check(activity.getSystemService(ConnectivityManager::class.java)?.activeNetwork == null)
        val db = Room.inMemoryDatabaseBuilder(activity, NsServicesDatabase::class.java).build()
        val site = AuthSite("nav-site", "A", "Atelier Akwa", "", "")
        val account = AuthAccount("nav-member", "Compte de recette", "promoter", "nav-org",
            "Atelier de recette", "single_site_multi_workstation", "fr", listOf(site.id), listOf(site), "pressing")
        val session = AuthSession("", "", 3600, false, account, "nav-test-device")
        val repository = NaxaServicesLocalRepository(db, LocalQueueOwner(account.organizationId, account.memberId, session.deviceId))
        val config = Configuration(activity.resources.configuration).apply { setLocale(Locale.FRENCH) }
        val scale = checkNotNull(InstrumentationRegistry.getArguments().getString("nsWorkspaceFontScale"))
        assertTrue("System font scale not applied", kotlin.math.abs(config.fontScale - scale.toFloat()) < .03f)
        val context = workspaceContext(activity, config)
        val api = AuthApi(activity)
        val prefs = NaxaServicesPreferences(activity)
        val current = mutableStateOf(AppRoute.DASHBOARD)
        val visits = mutableListOf<AppRoute>()
        val dispatcher = activity.onBackPressedDispatcher
        val taggedTabs = SemanticsMatcher("workspace tab") {
            it.config.contains(SemanticsProperties.TestTag) && it.config[SemanticsProperties.TestTag].startsWith("ns-nav-")
        }

        try {
            screen.runOnUiThread {
                activity.setContent {
                    CompositionLocalProvider(LocalConfiguration provides config, LocalContext provides context) {
                        NaxaServicesTheme(light = true) {
                            Box(Modifier.safeDrawingPadding()) {
                                ErpScreen(false, current.value, api, session, repository, account.displayName, account.roleCode, true,
                                    {}, { visits += it; current.value = it }, {}, null, {}, prefs, "fr", {}, {},
                                    account.activityProfile, {}, false, 0, {}, {})
                            }
                        }
                    }
                }
            }
            val home = screen.onNodeWithTag("ns-nav-DASHBOARD")
            val drawer = screen.onNodeWithTag("ns-header-drawer")
            val menu = screen.onNodeWithTag("ns-header-actions")
            drawer.assertIsDisplayed().assertHasClickAction().assertContentDescriptionEquals("Ouvrir le menu")
            menu.assertIsDisplayed().assertHasClickAction().assertContentDescriptionEquals("Actions de l’écran")

            val tabs = screen.onAllNodes(taggedTabs)
            tabs.assertCountEquals(5)
            home.assertIsSelected()
            val branchTag = tabs.fetchSemanticsNodes()
                .map { it.config[SemanticsProperties.TestTag] }
                .first { it != "ns-nav-DASHBOARD" }
            val branchTab = screen.onNodeWithTag(branchTag)
            for (i in 0 until 5) {
                tabs[i].assertIsDisplayed().assertHasClickAction()
                assertMinimumTouchSize(tabs[i])
            }
            assertMinimumTouchSize(drawer)
            assertMinimumTouchSize(menu)

            branchTab.performClick()
            branchTab.assertIsSelected()
            val branchRoot = screen.runOnIdle { current.value }
            assertTrue(branchRoot != AppRoute.DASHBOARD && branchRoot != AppRoute.PROFILE)
            menu.performClick()
            screen.onNode(hasText("Profil") and hasClickAction() and hasAnyAncestor(isPopup())).performClick()
            assertRoute(current, AppRoute.PROFILE)

            home.performClick()
            assertRoute(current, AppRoute.DASHBOARD)
            branchTab.performClick()
            assertRoute(current, AppRoute.PROFILE)
            branchTab.assertIsSelected()

            val before = screen.runOnIdle { visits.toList() }
            startBack()
            screen.runOnIdle { dispatcher.dispatchOnBackCancelled() }
            assertRoute(current, AppRoute.PROFILE)
            branchTab.assertIsSelected()
            assertEquals("Cancelling did not navigate", before, screen.runOnIdle { visits.toList() })

            startBack()
            screen.runOnIdle { dispatcher.onBackPressed() }
            assertRoute(current, branchRoot)
            branchTab.assertIsSelected()
            assertEquals("Back must pop exactly once", before + branchRoot, screen.runOnIdle { visits.toList() })
            activity.openFileOutput("workspace-navigation-proof.txt", 0).bufferedWriter().use {
                it.write("semantics_and_dispatcher_callbacks_verified scale=$scale\n")
            }
        } finally {
            screen.runOnUiThread { activity.setContent {} }
            screen.waitForIdle()
            db.close()
        }
    }

    private fun startBack() {
        val dispatcher = screen.activity.onBackPressedDispatcher
        screen.runOnIdle { dispatcher.dispatchOnBackStarted(BackEventCompat(8f, 320f, 0f, BackEventCompat.EDGE_LEFT)) }
        screen.runOnIdle { dispatcher.dispatchOnBackProgressed(BackEventCompat(150f, 320f, .45f, BackEventCompat.EDGE_LEFT)) }
    }

    private fun assertRoute(current: androidx.compose.runtime.State<AppRoute>, route: AppRoute) {
        screen.waitForIdle()
        assertEquals(route, screen.runOnIdle { current.value })
    }

    private fun assertMinimumTouchSize(node: SemanticsNodeInteraction) {
        val bounds = node.fetchSemanticsNode().boundsInRoot
        val density = screen.activity.resources.displayMetrics.density
        assertTrue("Visible interaction is smaller than 48 dp: ${bounds.width} x ${bounds.height} at density $density",
            bounds.width >= 48 * density - 1 && bounds.height >= 48 * density - 1)
    }
}
