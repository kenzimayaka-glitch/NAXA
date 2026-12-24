package cm.naxa.naxaservices

import android.content.res.Configuration
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.WorkManager
import cm.naxa.naxaservices.auth.AuthAccount
import cm.naxa.naxaservices.auth.AuthApi
import cm.naxa.naxaservices.auth.AuthSession
import cm.naxa.naxaservices.auth.AuthSite
import cm.naxa.naxaservices.data.LocalQueueOwner
import cm.naxa.naxaservices.data.NaxaServicesLocalRepository
import cm.naxa.naxaservices.data.NsServicesDatabase
import java.util.Locale
import java.util.UUID
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Actual Compose workspace and Profile action, with an isolated in-memory database. */
@RunWith(AndroidJUnit4::class)
class RecurringChargesNavigationTest {
    @get:Rule val screen = createAndroidComposeRule<MainActivity>()
    private val organizationId = "charges-test-" + UUID.randomUUID()
    private lateinit var db: NsServicesDatabase

    @Before fun createDatabase() {
        db = Room.inMemoryDatabaseBuilder(screen.activity, NsServicesDatabase::class.java).build()
    }

    @After fun closeDatabase() {
        val activity = screen.activity
        screen.runOnUiThread { activity.setContent {} }
        screen.waitForIdle()
        WorkManager.getInstance(activity)
            .cancelUniqueWork("naxa-services-charge-reminders-" + organizationId)
        db.close()
    }

    @Test fun promoterOpensChargesFromTheProfile() {
        show("promoter", AppRoute.PROFILE, offline = false)
        val action = hasText("Charges et échéances de paiement")
        screen.onNode(hasScrollAction() and hasAnyDescendant(hasText("Profil")))
            .performScrollToNode(action)
        screen.onNode(action).assertIsDisplayed().performClick()
        screen.onNodeWithText("Charges, échéances et trésorerie").assertIsDisplayed()
    }

    @Test fun promoterBackFromChargesReturnsToProfileWithoutOpeningAnotherDestination() {
        show("promoter", AppRoute.PROFILE, offline = false)
        val action = hasText("Charges et échéances de paiement")
        screen.onNode(hasScrollAction() and hasAnyDescendant(hasText("Profil")))
            .performScrollToNode(action)
        screen.onNode(action).assertIsDisplayed().performClick()
        screen.onNodeWithText("Charges, échéances et trésorerie").assertIsDisplayed()
        saveNavigationFrame("charges")
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand("input keyevent KEYCODE_BACK")
            .let { android.os.ParcelFileDescriptor.AutoCloseInputStream(it).use { stream -> stream.readBytes() } }
        screen.waitUntil(10_000) { screen.onAllNodes(action).fetchSemanticsNodes().size == 1 }
        screen.onNodeWithText("Charges, échéances et trésorerie").assertDoesNotExist()
        screen.onNode(hasScrollAction() and hasAnyDescendant(hasText("Profil")))
            .performScrollToNode(action)
        screen.onNode(action).assertIsDisplayed()
        saveNavigationFrame("profile-return")
    }

    private fun saveNavigationFrame(name: String) {
        val bitmap = screen.onRoot().captureToImage().asAndroidBitmap()
        try {
            screen.activity.openFileOutput("bulk2-$name.png", 0).use {
                check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it))
            }
        } finally {
            bitmap.recycle()
        }
    }

    @Test fun networkManagerCannotOpenTheChargesDestination() {
        show("network_manager", AppRoute.CHARGES, offline = true)
        screen.onNodeWithText("Charges, échéances et trésorerie").assertDoesNotExist()
        screen.onNodeWithText("Accès non autorisé").assertIsDisplayed()
    }

    private fun show(role: String, initialRoute: AppRoute, offline: Boolean) {
        val activity = screen.activity
        val site = AuthSite("charges-site", "A", "Atelier test", "", "")
        val account = AuthAccount(
            "charges-member", "Membre test", role, organizationId, "Atelier test",
            "single_site_multi_workstation", "fr", listOf(site.id), listOf(site), "pressing"
        )
        val session = AuthSession("", "", 3600, false, account, "charges-test-device")
        val repository = NaxaServicesLocalRepository(db, LocalQueueOwner(organizationId, account.memberId, session.deviceId))
        val api = AuthApi(activity)
        val preferences = NaxaServicesPreferences(activity)
        val config = Configuration(activity.resources.configuration).apply { setLocale(Locale.FRENCH) }
        val context = workspaceContext(activity, config)
        screen.runOnUiThread {
            activity.setContent {
                var route by remember { mutableStateOf(initialRoute) }
                CompositionLocalProvider(LocalConfiguration provides config, LocalContext provides context) {
                    NaxaServicesTheme(light = true) {
                        ErpScreen(
                            offline, route, api, session, repository, account.displayName, role, true,
                            {}, { route = it }, {}, null, {}, preferences, "fr", {}, {}, account.activityProfile,
                            {}, false, 0, {}, {}
                        )
                    }
                }
            }
        }
    }
}
