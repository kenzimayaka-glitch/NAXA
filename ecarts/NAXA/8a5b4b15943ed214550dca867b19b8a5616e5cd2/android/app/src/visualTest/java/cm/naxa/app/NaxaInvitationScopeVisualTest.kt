package cm.naxa.app

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@LooperMode(LooperMode.Mode.PAUSED)
class NaxaInvitationScopeVisualTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val actor = "f21d9ad2-9c94-48ed-96bf-27cdb7891788"
    private val siteA = "1b6fc384-845a-4c58-8dbe-3d85019bc281"
    private val siteB = "2fc71952-75e9-4cb4-a9df-ac02d6b7f647"
    private val centerA = NativeInvitationScope("medical_exams", siteA, "staff")
    private val director = NaxaProfile(actor, "directeur", true,
        activeWorkspace = "medical_exams", activeCenterId = siteA)

    private fun assertNoStaffInvitation(profile: NaxaProfile, formerScope: NativeInvitationScope) {
        // No account or token is installed. This exercises only synchronous native eligibility.
        val store = SecureTokenStore(compose.activity)
        assertNull(store.read())
        val ops = NativeOperations(AuthRepository(store), profile)
        compose.setContent {
            MaterialTheme {
                Column {
                    Text("Espace de recette")
                    NativeInvitationsPanel(ops, formerScope)
                }
            }
        }
        compose.onNodeWithText("Espace de recette").assertIsDisplayed()
        compose.onNodeWithText("Invitations de l’équipe").assertDoesNotExist()
        compose.onNodeWithText("Actualiser les invitations").assertDoesNotExist()
        compose.onNodeWithText("Vérifier l’invitation").assertDoesNotExist()
        compose.onNodeWithText("Préparer WhatsApp").assertDoesNotExist()
    }

    @Test fun departureFromCenterHidesThePreviousCentersInvitationControls() {
        assertEquals(centerA, nativeStaffInvitationScope(director))
        val switched = director.copy(activeCenterId = siteB)
        assertEquals(NativeInvitationScope("medical_exams", siteB, "staff"),
            nativeStaffInvitationScope(switched))
        assertNoStaffInvitation(switched, centerA)
    }

    @Test fun activeStaffRoleTakesPrecedenceOverTheStoredDirectorRole() {
        val demoted = director.copy(activeRole = "technicien_laboratoire")
        assertNull(nativeStaffInvitationScope(demoted))
        assertNoStaffInvitation(demoted, centerA)
    }

    @Test fun unverifiedProfileCannotRetainTheStaffInvitationPanel() {
        val unverified = director.copy(ageVerified = false)
        assertNull(nativeStaffInvitationScope(unverified))
        assertNoStaffInvitation(unverified, centerA)
    }
}
