package cm.naxa.mynaxa

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReadScreenFixtureTest {
    @get:Rule val compose = createComposeRule()

    @Test fun approvedFixtureThenRevocationRemovesTheApprovedState() {
        val allowed = StaffWorkspaceRead.Port { StaffWorkspaceRead.Reply(StaffReadState.Verdict.VERIFIED, "workspace:fixture", 500L) }
        val state = mutableStateOf(StaffWorkspaceRead.load(allowed, "workspace:fixture") { 100L })
        compose.setContent { MaterialTheme { ReadScreen(state.value) } }
        compose.onNodeWithText("Périmètre vérifié.").assertIsDisplayed()
        compose.runOnIdle { state.value = StaffWorkspaceRead.load(allowed, "workspace:other") { 150L } }
        compose.onNodeWithText("Vous ne pouvez pas consulter cet espace.").assertIsDisplayed()
        compose.onAllNodesWithText("Périmètre vérifié.").assertCountEquals(0)
        compose.runOnIdle { state.value = StaffWorkspaceRead.load(null, null) { 160L } }
        compose.onNodeWithText("Sans vérification du compte par le service My NAXA, aucun profil, dossier ou résultat n’est affiché.").assertIsDisplayed()
        compose.onAllNodesWithText("Périmètre vérifié.").assertCountEquals(0)
    }
    @Test fun pendingAndRevokedReadsNeverRestoreAnOlderVerifiedBadge() {
        val controller = StaffScopeReadCoordinator()
        val allowed = StaffWorkspaceRead.Port { StaffWorkspaceRead.Reply(StaffReadState.Verdict.VERIFIED, "workspace:fixture", 500L) }
        val first = controller.begin("workspace:fixture")
        val state = mutableStateOf(controller.getState())
        compose.setContent { MaterialTheme { ReadScreen(state.value) } }
        compose.onNodeWithText("Vérification de vos accès…").assertIsDisplayed()
        val approved = StaffWorkspaceRead.load(allowed, "workspace:fixture") { 100L }
        compose.runOnIdle {
            check(controller.complete(first, approved))
            state.value = controller.getState()
        }
        compose.onNodeWithText("Périmètre vérifié.").assertIsDisplayed()
        compose.runOnIdle {
            val inFlight = controller.begin("workspace:fixture")
            controller.revoke()
            check(!controller.complete(inFlight, approved))
            state.value = controller.getState()
        }
        compose.onNodeWithText("Connectez-vous pour vérifier vos accès.").assertIsDisplayed()
        compose.onAllNodesWithText("Périmètre vérifié.").assertCountEquals(0)
    }

    @Test fun latestDeniedReadWinsEvenIfOlderSameScopeApprovalReturns() {
        val scope = "workspace:fixture"
        val coordinator = StaffScopeReadCoordinator()
        val stale = coordinator.begin(scope)
        val approved = StaffWorkspaceRead.Port { StaffWorkspaceRead.Reply(StaffReadState.Verdict.VERIFIED, scope, 500L) }
        val denied = StaffWorkspaceRead.Port { StaffWorkspaceRead.Reply(StaffReadState.Verdict.DENIED, null, 0L) }
        val state = mutableStateOf(coordinator.getState())
        compose.setContent { MaterialTheme { ReadScreen(state.value) } }
        compose.onNodeWithText("Vérification de vos accès…").assertIsDisplayed()
        compose.runOnIdle {
            val latest = coordinator.begin(scope)
            check(coordinator.complete(latest, StaffWorkspaceRead.load(denied, scope) { 150L }))
            check(!coordinator.complete(stale, StaffWorkspaceRead.load(approved, scope) { 170L }))
            state.value = coordinator.getState()
        }
        compose.onNodeWithText("Vous ne pouvez pas consulter cet espace.").assertIsDisplayed()
        compose.onAllNodesWithText("Périmètre vérifié.").assertCountEquals(0)
    }
}
