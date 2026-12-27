package cm.naxa.btp

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SupplyDeskTest {
    @get:Rule val compose = createComposeRule()
    private val order = listOf("ORDER", "O1", "X", "kg", "S", "10", "120", "")
    private val first = listOf("RECEIVE", "D1", "O1", "6", "4", "BL1", "Lot humide")
    private val last = listOf("RECEIVE", "D2", "O1", "4", "4", "BL2", "")
    private val back = listOf("RETURN", "R1", "D1", "S", "1", "2", "Lot humide", "BR")
    private val credit = listOf("CREDIT", "C1", "R1", "S", "2", "240")
    private val issue = listOf("ISSUE", "I1", "D1", "2,5", "Z1", "Z1", "300")
    private val need = listOf("NEED", "N1", "X", "8", "12")
    private val yes = listOf("YES", "N1", "A", "V1")
    private val linked = listOf("ORDER", "O2", "X", "kg", "S", "4", "120", "N1")

    private fun List<String>.change(i: Int, s: String) = toMutableList().also { it[i] = s }
    private fun rejects(vararg events: List<String>) {
        assertTrue(runCatching { replaySupply(events.toList()) }.exceptionOrNull() is IllegalArgumentException)
    }

    @Test fun supplyPartialDeliveryIsolatesAndRequiresEvidence() {
        val state = replaySupply(listOf(order, first))
        assertEquals(4, state.remaining.getValue("O1").intValueExact())
        assertEquals(4, state.usable.getValue("D1").intValueExact())
        assertEquals(2, state.held.getValue("D1").intValueExact())
        rejects(order, first, first)
        rejects(order, first.change(5, ""))
        rejects(order, first.change(6, ""))
        rejects(order, first.change(4, "7"))
        rejects(order, first, last.change(3, "5"))
        rejects(order, first.dropLast(1))
        rejects(order, first.change(3, "-1"))
    }

    @Test fun supplyReturnReducesStockOnceAndCreditIsIndependent() {
        val state = replaySupply(listOf(order, first, back, credit))
        assertEquals(3, state.usable.getValue("D1").intValueExact())
        assertEquals(0, state.held.getValue("D1").intValueExact())
        assertEquals(1, state.outstanding.getValue("R1").intValueExact())
        rejects(order, first, back.change(3, "S2"))
        rejects(order, first, back.change(5, "3"))
        rejects(order, first, back, credit.change(5, "241"))
        rejects(order, first, back, credit, credit.change(1, "C2"))
        rejects(order, first, credit)
    }

    @Test fun supplyCostMatchesSlipAndExcludesQuarantine() {
        val state = replaySupply(listOf(order, first, issue))
        assertEquals("1.5", state.usable.getValue("D1").toPlainString())
        assertEquals(300, state.costs.getValue("Z1").intValueExact())
        rejects(order, first, issue.change(5, "T2"))
        rejects(order, first, issue.change(6, "299"))
        rejects(order, first, issue.change(3, "5").change(6, "600"))
        rejects(order, first, issue, issue.change(1, "I2"))
    }

    @Test fun supplyThresholdRequiresDecisionAndConsumesOneProposal() {
        rejects(order, first, need)
        rejects(order, first, last, need.change(3, "7"))
        rejects(order, first, last, need, need.change(1, "N2"))
        rejects(order, first, last, need, linked)
        rejects(order, first, last, need, yes.change(0, "NO"), linked)
        rejects(order, first, last, need, yes, linked.change(7, ""))
        rejects(order, first, last, need, yes, linked.change(5, "5"))
        rejects(order, first, last, need, yes, linked, linked.change(1, "O3"))
        rejects(order, first, last, need, yes, linked, linked.change(1, "O3").change(7, ""))
        val state = replaySupply(listOf(order, first, last, need, yes, linked))
        assertEquals(4, state.proposals.getValue("N1").intValueExact())
        assertEquals(4, state.remaining.getValue("O2").intValueExact())
    }

    @Test fun supplyComposeRefusesBlankAndRereadsPartialDelivery() {
        val rows = mutableStateOf(listOf(order))
        val en = mutableStateOf(false)
        compose.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    SupplyDesk(en.value, rows.value) { rows.value = rows.value + listOf(it) }
                }
            }
        }
        compose.onNodeWithTag("supplyRECEIVE").performScrollTo().performClick()
        compose.onNodeWithTag("supplySave").performScrollTo().performClick()
        compose.onNodeWithTag("supplyError").assertExists()
        compose.runOnIdle { assertEquals(listOf(order), rows.value) }
        first.drop(1).forEachIndexed { i, text ->
            compose.onNodeWithTag("supplyField$i").performScrollTo().performTextInput(text)
        }
        compose.onNodeWithTag("supplySave").performScrollTo().performClick()
        compose.onNodeWithText("Disponible · 4   Quarantaine · 2").assertExists()
        compose.runOnIdle {
            assertEquals(listOf(order, first), rows.value)
            en.value = true
        }
        compose.onNodeWithText("Usable · 4   Quarantine · 2").assertExists()
    }
}
