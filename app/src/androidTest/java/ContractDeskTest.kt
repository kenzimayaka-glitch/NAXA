package cm.naxa.btp

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class ContractDeskTest {
    @get:Rule val ui = createComposeRule()
    private val first = "terms C 2024-01-01 L A 2024-05-01 10 10000 2024-06-15 GC T1"
    private val next = "terms C 2024-01-03 L A 2024-05-01 15 10500 2024-06-30 GD T2"
    private val report = "progress W 2024-01-02 C Writer 4535 S1"
    private fun TradeLedger.take(s:String) = applyRow(s.split(' '))
    private fun TradeLedger.failRow(s:String) { assertTrue(runCatching { take(s) }.isFailure) }

    @Test fun revisionAndInvoice() {
        with(TradeLedger()) {
            take(first)
            take(report)
            take(next)
            failRow("progress B 2024-01-05 C Worker 6000 S2")
            take("progress B 2024-01-05 C Worker 1000 S2")
            assertEquals(454L,work.getValue("W").held)
            assertEquals(150L,work.getValue("B").held)
            failRow("invoice W 2024-01-05 4535 FA")
            failRow("review W 2024-01-05 WRITER R1")
            take("review W 2024-01-06 reviewer R1")
            failRow("invoice W 2024-01-06 4000 FA")
            failRow("invoice W 2024-01-06 4535 r1")
            take("invoice W 2024-01-06 4535 FA")
        }
    }

    @Test fun disputeBlocksReleaseAndBalance() {
        with(TradeLedger()) {
            take(first)
            take(report)
            take("review W 2024-01-05 reviewer R1")
            take("invoice W 2024-01-06 4535 FA")
            failRow("release W 2024-06-14 agent GC EV")
            take("dispute D 2024-06-15 C Delay E1")
            failRow("release W 2024-06-15 agent GC EV")
            failRow("balance C 2024-06-15 4535 RE")
            take("resolve D 2024-06-15 Justified E2")
            failRow("release W 2024-06-15 agent GD EV")
            take("release W 2024-06-16 agent GC EV")
            failRow("balance C 2024-06-17 4000 RE")
            take("balance C 2024-06-17 4535 RE")
            failRow("dispute D2 2024-07-01 C Other E3")
        }
    }

    @Test fun displayContract() {
        ui.setContent { Column(Modifier.verticalScroll(rememberScrollState())) {
            ContractDesk(true,listOf(first.split(' '),report.split(' '),next.split(' ')),{ error("unexpected") })
        } }
        ui.onNodeWithText("W · V1 · 4535 · held 454",substring=true).assertExists()
        ui.onNodeWithTag("trade-invoice").performScrollTo().performClick()
        ui.onNodeWithTag("tradeAdd").assertIsNotEnabled()
    }
}
