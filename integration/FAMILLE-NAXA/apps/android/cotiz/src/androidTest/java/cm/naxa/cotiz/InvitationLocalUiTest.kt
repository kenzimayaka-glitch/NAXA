package cm.naxa.cotiz

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InvitationLocalUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun unverifiedInvitationNeverOffersAcceptance() {
        val calls = mutableListOf<String>()
        compose.setContent {
            MaterialTheme { Column {
                InvitationLinks(null, null, false, { action, _, done ->
                    calls.add(action)
                    done(JSONObject().put("state", "verification_required"))
                }, {})
            } }
        }
        compose.onNodeWithText("Lien ou code reçu").performTextInput("a".repeat(64))
        compose.onNodeWithText("Consulter l’invitation").performClick()
        compose.onNodeWithText("Vérification COTIZ requise avant adhésion.").assertIsDisplayed()
        compose.onNodeWithText("Accepter cette invitation").assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf("invite_link_resolve"), calls) }
    }

    @Test fun availableInvitationRequiresConsentAndResetsAfterAcceptance() {
        val calls = mutableListOf<String>()
        var refreshes = 0
        compose.setContent {
            MaterialTheme { Column {
                InvitationLinks(null, null, false, { action, data, done ->
                    calls.add(action)
                    if (action == "invite_link_resolve") {
                        done(JSONObject().put("state", "available").put("group_name", "Groupe de recette").put("version", 7)
                            .put("rules","Règlement du groupe").put("expires_at",java.time.Instant.now().plusSeconds(600).toString()))
                    } else {
                        assertEquals("invite_link_accept", action)
                        assertEquals(7, data.getInt("version"))
                        assertEquals(true, data.getBoolean("accept_rules"))
                        done(JSONObject().put("state","acknowledged").put("id","00000000-0000-4000-8000-000000000001"))
                    }
                }, { refreshes++ })
            } }
        }
        compose.onNodeWithText("Lien ou code reçu").performTextInput("a".repeat(64))
        compose.onNodeWithText("Consulter l’invitation").performClick()
        compose.onNodeWithText("Accepter cette invitation").assertIsNotEnabled()
        compose.onNode(hasClickAction() and isToggleable()).performClick()
        compose.onNodeWithText("Accepter cette invitation").assertIsEnabled().performClick()
        compose.onNodeWithText("Adhésion enregistrée").assertIsDisplayed()
        compose.onNodeWithText("Accepter cette invitation").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(listOf("invite_link_resolve", "invite_link_accept"), calls)
            assertEquals(1, refreshes)
        }
    }
    @Test fun oldInvitationCannotApproveANewCode() {
        var reply: ((Any) -> Unit)? = null
        compose.setContent {
            MaterialTheme { Column {
                InvitationLinks(null, null, false, { _, _, done -> reply = done }, {})
            } }
        }
        val input = compose.onNodeWithText("Lien ou code reçu")
        input.performTextInput("a".repeat(64))
        compose.onNodeWithText("Consulter l’invitation").performClick()
        input.performTextReplacement("b".repeat(64))
        compose.runOnIdle {
            checkNotNull(reply).invoke(JSONObject().put("state","available").put("version",3)
                .put("group_name","Ancienne invitation").put("rules","Ancien règlement")
                .put("expires_at", java.time.Instant.now().plusSeconds(600).toString()))
        }
        compose.onNodeWithText("Ancienne invitation").assertDoesNotExist()
        compose.onNodeWithText("Accepter cette invitation").assertDoesNotExist()
    }

    @Test fun rejectExpiredUnconfirmedOrIncompleteMembership() {
        val r = JSONObject().put("state","available").put("version",3).put("group_name","Groupe")
            .put("expires_at","2020-01-01T00:00:00Z").put("rules","Règlement")
        assertEquals(false, CotizInvite.available(r))
        r.put("expires_at",java.time.Instant.now().plusSeconds(600).toString()).put("rules"," ")
        assertEquals(false, CotizInvite.available(r))
        assertEquals(false, CotizInvite.receipt(JSONObject()))
        assertEquals(false, CotizInvite.receipt(JSONObject().put("state","acknowledged")))
    }
}
