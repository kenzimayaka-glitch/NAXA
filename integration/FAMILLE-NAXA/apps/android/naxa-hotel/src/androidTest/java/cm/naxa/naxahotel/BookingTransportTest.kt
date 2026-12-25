package cm.naxa.naxahotel
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BookingTransportTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    private fun id(n:Int)="00000000-0000-4000-8000-"+n.toString().padStart(12,'0')
    @After fun close() { ReservationSession.signOut() }
    @Test fun twoNightsRequireAvailabilityAndExplicitServerCommit(){
        ui.runOnIdle { ReservationSession.useRoom(id(1),id(2),id(3),"android-isolated-fixture",System.currentTimeMillis()+120000,"http://127.0.0.1:17863") }
        ui.onNodeWithTag("arrival").performTextInput("2027-02-05")
        ui.onNodeWithTag("departure").performTextInput("2027-02-07")
        ui.onNodeWithTag("availability-action").performScrollTo().performClick()
        ui.waitUntil(15000){ui.onAllNodesWithTag("quoted").fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithText("30000 FCFA",substring=true).assertExists()
        ui.onNodeWithTag("committed").assertDoesNotExist()
        ui.onNodeWithTag("availability-action").performScrollTo().performClick()
        ui.waitUntil(15000){ui.onAllNodesWithTag("committed").fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithTag("availability-action").assertDoesNotExist()
    }

    @Test fun lostReceiptSurvivesRecreationWithOneRequestId() {
        ui.runOnIdle { ReservationSession.useRoom(id(1),id(2),id(3),"android-isolated-fixture",System.currentTimeMillis()+120000,"http://127.0.0.1:17863") }
        ui.onNodeWithTag("arrival").performTextInput("2027-03-04")
        ui.onNodeWithTag("departure").performTextInput("2027-03-06")
        ui.onNodeWithTag("availability-action").performScrollTo().performClick()
        ui.waitUntil(15000) { ui.onAllNodesWithTag("quoted").fetchSemanticsNodes().isNotEmpty() }
        val reference=ui.runOnIdle { requireNotNull(ReservationSession.desk.value?.lastQuote?.value).id }
        ui.onNodeWithTag("availability-action").performScrollTo().performClick()
        ui.waitUntil(15000) { ui.onAllNodesWithTag("verify-receipt").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("committed").assertDoesNotExist()
        ui.activityRule.scenario.recreate()
        ui.onNodeWithTag("arrival").assertIsNotEnabled()
        ui.onNodeWithText(reference,substring=true).assertExists()
        ui.onNodeWithTag("availability-action").performScrollTo().performClick()
        ui.waitUntil(15000) { ui.onAllNodesWithTag("committed").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText(reference,substring=true).assertExists()
        ui.onNodeWithTag("verify-receipt").assertDoesNotExist()
        ui.activityRule.scenario.recreate()
        ui.onNodeWithTag("committed").assertExists()
        ui.onNodeWithText(reference,substring=true).assertExists()
    }
}
