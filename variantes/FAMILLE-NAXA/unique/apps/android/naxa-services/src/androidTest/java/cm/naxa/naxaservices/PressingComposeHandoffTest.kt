package cm.naxa.naxaservices

import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import android.content.res.Configuration
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.room.Room
import kotlinx.coroutines.flow.first
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cm.naxa.naxaservices.auth.*
import cm.naxa.naxaservices.data.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** No accounts, external writes, or customer records. Uses the actual offline workspace. */
@RunWith(AndroidJUnit4::class)
class PressingComposeHandoffTest {
    @get:Rule val screen=createAndroidComposeRule<MainActivity>()
    @Test fun completePressingHandoffThroughVisibleActions() {
        val activity=screen.activity
        val db=Room.inMemoryDatabaseBuilder(activity,NsServicesDatabase::class.java).build()
        val site=AuthSite("site","A","Akwa","","")
        val account=AuthAccount("member","Atelier","promoter","org","Atelier","single_site_multi_workstation",
            "fr",listOf(site.id),listOf(site),"pressing")
        val session=AuthSession("","",3600,false,account,"local")
        val repo=NaxaServicesLocalRepository(db,LocalQueueOwner("org","member","local"))
        val api=AuthApi(activity)
        val prefs=NaxaServicesPreferences(activity)
        val night=mutableStateOf(false)
        val language=mutableStateOf("fr")
        try {
            screen.runOnUiThread {
                activity.setContent {
                    var route by remember { mutableStateOf(AppRoute.DASHBOARD) }
                    val light = !night.value
                    val lang=language.value
                    val config=remember(lang) { Configuration(activity.resources.configuration).apply {
                        setLocale(java.util.Locale.forLanguageTag(lang))
                    } }
                    val context=remember(config) { workspaceContext(activity,config) }
                    CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides context) {
                    NaxaServicesTheme(light) {
                        Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))) {
                            ErpScreen(true,route,api,session.copy(account=account.copy(defaultLocale=lang)),repo,account.displayName,account.roleCode,light,
                                {night.value=light},{route=it},{},null,{},prefs,lang,{},{},account.activityProfile,
                                {},false,0,{},{})
                        }
                    }
                    }
                }
            }
            val ticket = kotlinx.coroutines.runBlocking {
                repo.createPressingOrder("org", "site", null, "Client fictif pressing", "", "Deux chemises", 2000L, 0L,
                    System.currentTimeMillis() + 3600000L, "member")
            }
            screen.onNodeWithTag("ns-nav-PRESSING").performClick()
            fun status() = kotlinx.coroutines.runBlocking {
                repo.dao.findPressingOrder(ticket.id, "org", "site")?.status
            }
            for ((action, expectedStatus) in listOf(
                "Lancer le traitement" to "in_progress",
                "Marquer le linge prêt" to "ready",
                "Confirmer le retrait" to "picked_up"
            )) {
                val button = screen.onNodeWithText(action)
                screen.waitUntil(10_000) { screen.onAllNodesWithText(action).fetchSemanticsNodes().isNotEmpty() }
                val reason = screen.onNode(hasSetTextAction() and hasText("Motif obligatoire pour l'étape suivante"))
                button.performScrollTo().assertIsNotEnabled()
                reason.performScrollTo().performTextInput("Motif de recette")
                button.performScrollTo().assertIsEnabled().performClick()
                screen.waitUntil(10_000) { status() == expectedStatus }
            }
            screen.waitUntil(10_000) { screen.onAllNodesWithText("Historique du ticket").fetchSemanticsNodes().isNotEmpty() }
            screen.onNodeWithText("Historique du ticket").performScrollTo().assertIsDisplayed()
            screen.onNodeWithText("Confirmer le retrait").assertDoesNotExist()
            kotlinx.coroutines.runBlocking {
                check(repo.dao.observePressingStatusEvents(ticket.id, "org", "site").first().size == 3)
                check(repo.dao.findPressingOrder(ticket.id, "org", "other") == null)
            }
        } finally {
            screen.runOnUiThread { activity.setContent {} }
            db.close()
        }
    }
}
