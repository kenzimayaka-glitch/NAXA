package cm.naxa.naxaservices

import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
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
import cm.naxa.naxaservices.data.LocalRecurringCharge
import java.io.File
import kotlinx.coroutines.runBlocking
import cm.naxa.naxaservices.data.NaxaServicesLocalRepository
import cm.naxa.naxaservices.data.NsServicesDatabase
import java.util.Locale
import java.util.UUID
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Visual-only evidence from the real Charges workspace; seed only disposable Room records. */
@RunWith(AndroidJUnit4::class)
class RecurringChargesVisualQualificationTest {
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
        db.close()
    }

    @Test fun chargesFrenchEnglishLightDarkAtRequestedFontScale() {
        val args = InstrumentationRegistry.getArguments()
        val expected = args.getString("nsChargesFontScale")?.toFloat()
        if (expected != null) {
            val actual = screen.activity.resources.configuration.fontScale
            check(kotlin.math.abs(expected - actual) < 0.01f) { "Expected font scale $expected, got $actual" }
        }
        for (lang in listOf("fr", "en")) for (light in listOf(true, false)) {
            val suffix = lang + if (light) "-light" else "-dark"
            show(lang, light)
            screen.onNodeWithText(if (lang == "fr") "Profil" else "Profile").assertIsDisplayed()
            val open = if (lang == "fr") "Charges et échéances de paiement" else "Expenses and payment due dates"
            val title = if (lang == "fr") "Charges, échéances et trésorerie" else "Expenses, due dates and cash flow"
            screen.onNodeWithTag("ns-profile-list").assertIsDisplayed().performScrollToNode(hasText(open))
            screen.onNodeWithText(open).assertIsDisplayed().performClick()
            val list = screen.onNodeWithTag("ns-charges-list")
            list.assertIsDisplayed()
            // At 150%, above-the-fold content need not fit in one viewport.
            list.performScrollToNode(hasText(title))
            screen.onNodeWithText(title).assertIsDisplayed()
            snapshot("$suffix-summary")
            val frequency = if (lang == "fr") "Unique" else "One time"
            val formAction = if (lang == "fr") "Enregistrer la charge" else "Save expense"
            list.performScrollToNode(hasText(frequency))
            screen.onNodeWithText(frequency).assertIsDisplayed()
            snapshot("$suffix-frequency")
            list.performScrollToNode(hasText(formAction))
            screen.onNodeWithText(formAction).assertIsDisplayed().assertIsNotEnabled()
            val empty = if (lang == "fr") "Aucun règlement enregistré." else "No payments recorded."
            list.performScrollToNode(hasText(empty))
            screen.onNodeWithText(empty).assertIsDisplayed()
            snapshot("$suffix-empty-history")
            val now = System.currentTimeMillis()
            val id = "charge-" + suffix
            runBlocking {
                db.naxaServicesDao().insertRecurringCharge(
                    LocalRecurringCharge(id, organizationId, SITE_ID, "Électricité • fixture", "QA", 14500L,
                        "monthly", now - 86_400_000L, 3, true, MEMBER_ID, now, now)
                )
            }
            val seeded = "Électricité • fixture · QA"
            list.performScrollToNode(hasText(seeded))
            screen.onNodeWithText(seeded).assertIsDisplayed()
            list.performScrollToNode(hasText(if (lang == "fr") "En retard : " else "Overdue: ", substring = true))
            screen.onNodeWithText(if (lang == "fr") "En retard : " else "Overdue: ", substring = true)
                .assertIsDisplayed()
            snapshot("$suffix-seeded")
            // Restore empty state for the following theme/language; no payment action.
            runBlocking {
                val stored = checkNotNull(db.naxaServicesDao().findRecurringCharge(id, organizationId, SITE_ID))
                db.naxaServicesDao().updateRecurringCharge(stored.copy(active = false))
            }
        }
    }

    private fun show(lang: String, light: Boolean) {
        val activity = screen.activity
        val site = AuthSite(SITE_ID, "A", "Atelier de recette", "", "")
        val account = AuthAccount(
            MEMBER_ID, "Compte de recette", "promoter", organizationId, "Atelier de recette",
            "single_site_multi_workstation", lang, listOf(site.id), listOf(site), "pressing"
        )
        val session = AuthSession("", "", 3600, false, account, "charges-visual-device")
        val repository = NaxaServicesLocalRepository(db, LocalQueueOwner(organizationId, account.memberId, session.deviceId))
        val api = AuthApi(activity)
        val preferences = NaxaServicesPreferences(activity)
        val config = Configuration(activity.resources.configuration).apply { setLocale(Locale.forLanguageTag(lang)) }
        val context = workspaceContext(activity, config)
        screen.runOnUiThread {
            activity.setContent {
                androidx.compose.runtime.key(lang, light) {
                    var route by remember { mutableStateOf(AppRoute.PROFILE) }
                    CompositionLocalProvider(LocalConfiguration provides config, LocalContext provides context) {
                        NaxaServicesTheme(light = light) {
                            ErpScreen(
                                false, route, api, session, repository, account.displayName, "promoter", light,
                                {}, { route = it }, {}, null, {}, preferences, lang, {}, {}, account.activityProfile,
                                {}, false, 0, {}, {}
                            )
                        }
                    }
                }
            }
        }
        screen.waitForIdle()
    }

    private fun snapshot(name: String) {
        screen.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        if (InstrumentationRegistry.getArguments().getString("nsChargesVisualCapture") != "true") return
        val screenshot = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        try {
            File(instrumentation.targetContext.filesDir, "charges-visual-$name.png").outputStream().use {
                check(screenshot.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        } finally {
            screenshot.recycle()
        }
    }

    private companion object {
        const val SITE_ID = "charges-visual-site"
        const val MEMBER_ID = "charges-visual-member"
    }
}
