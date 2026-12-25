package cm.naxa.naxahotel
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReceiptRecoveryTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    private fun id(n:Int)="00000000-0000-4000-8000-"+n.toString().padStart(12,'0')
    private fun login(access:String="android-isolated-fixture"){
        ui.runOnIdle { ReservationSession.useRoom(id(1),id(2),id(3),access,System.currentTimeMillis()+120000,"http://127.0.0.1:17863") }
    }
    private fun click(tag:String){ ui.onNodeWithTag(tag).performScrollTo().performClick() }
    private fun see(tag:String){ ui.waitUntil(15000){ui.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()} }
    @After fun close() { ReservationSession.signOut() }
    @Test fun receiptIsScopedAndReadOnlyAfterSignIn() {
        val args=InstrumentationRegistry.getArguments()
        val phase=args.getString("deskPhase")
        var reference=args.getString("expectedReceipt")
        if(phase==null || phase=="write") {
            login()
            ui.onNodeWithTag("arrival").performTextInput("2027-04-04")
            ui.onNodeWithTag("departure").performTextInput("2027-04-06")
            click("availability-action")
            see("quoted")
            reference=ui.runOnIdle { requireNotNull(ReservationSession.desk.value?.lastQuote?.value).id }
            click("availability-action")
            see("verify-receipt")
            ui.onNodeWithTag("committed").assertDoesNotExist()
            android.util.Log.i("SUITE_RECOVERY","before pid="+android.os.Process.myPid()+" ref="+reference)
            if(phase=="write")return
            ui.runOnIdle{ReservationSession.signOut()}
        }
        require(phase==null||phase=="read")
        val expected=requireNotNull(reference)
        Assert.assertNull(ReservationSession.desk.value)
        ui.onNodeWithTag("committed").assertDoesNotExist()
        login("android-other-desk")
        click("read-receipts")
        see("no-receipts")
        ui.onNodeWithText(expected,substring=true).assertDoesNotExist()
        login()
        click("read-receipts")
        see("receipt-"+expected)
        click("receipt-"+expected)
        ui.onNodeWithTag("committed").assertTextContains(expected,substring=true)
        ui.onNodeWithTag("arrival").assertIsNotEnabled().assertTextContains("2027-04-04")
        ui.onNodeWithTag("departure").assertTextContains("2027-04-06")
        ui.onNodeWithText("30000 FCFA",substring=true).assertExists()
        ui.onNodeWithTag("availability-action").assertDoesNotExist()
        android.util.Log.i("SUITE_RECOVERY","after pid="+android.os.Process.myPid())
    }
}
