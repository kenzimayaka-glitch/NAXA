package cm.naxa.btp

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class ChangeDeskTest {
    @get:Rule val compose = createComposeRule()

    private val dates = "A=2028-02-28, B=2028-12-31"
    private val estimate = listOf("COST", "V-1", "1", "1000", "250", "1", dates)
    private val hash = "f".repeat(64)
    private val proposal = listOf("ADD", "V-1", "2", "M-2 art. 6", "AC-8", hash, hash)

    @Test fun timelineAndBaseline() {
        assertEquals(listOf("A · 2028-02-28 → 2028-02-29", "B · 2028-12-31 → 2029-01-01"),
            projectedMilestones(dates, 1))
        assertNull(projectedMilestones("A=2027-02-29", 1))
        assertNull(projectedMilestones("A=2027-01-01,a=2028-01-01", -1))
        assertNull(changeIssue(listOf(estimate), proposal))
        assertNull(changeIssue(listOf(estimate, proposal), listOf("COST", "V-1", "3", "1000", "-250", "-1", dates)))
        assertEquals(ChangeIssue.BASE, changeIssue(listOf(estimate), listOf("COST", "V-1", "2", "2000", "50", "1", dates)))
        assertEquals(ChangeIssue.NUMBER, changeIssue(emptyList(), estimate.take(4) + listOf("-1001", "1", dates)))
        assertEquals(ChangeIssue.SAME, changeIssue(listOf(estimate), estimate.take(2) + "2" + estimate.drop(3)))
        assertEquals(ChangeIssue.CONFLICT, changeIssue(listOf(estimate), estimate))
        assertEquals(ChangeIssue.INVALID, changeIssue(listOf(estimate, estimate)))
    }

    @Test fun proofAndReasonRequired() {
        assertEquals(ChangeIssue.PROOF, changeIssue(listOf(estimate), proposal.dropLast(1) + "d".repeat(64)))
        assertEquals(ChangeIssue.IMPACT, changeIssue(emptyList(), proposal.take(2) + "1" + proposal.drop(3)))
        val claim = listOf("CLAIM", "D-3", "1", "Lot A", "PJ-2", "Reprendre", "Mesure hors tolérance", hash)
        assertNull(changeIssue(listOf(estimate), claim))
        assertEquals(ChangeIssue.FIELD, changeIssue(emptyList(), claim.dropLast(2) + listOf("", hash)))
        assertEquals(ChangeIssue.PROOF, changeIssue(emptyList(), claim.dropLast(1) + "bogus"))
        assertEquals(ChangeIssue.INVALID, changeIssue(emptyList(), listOf("APPROVE", "D-3", "1")))
    }

    @Test fun reviewSaveAndReread() {
        val rows = mutableStateOf<List<List<String>>>(emptyList())
        val english = mutableStateOf(false)
        compose.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ChangeDesk(english.value, rows.value) { rows.value = rows.value + listOf(it) }
                }
            }
        }
        fun node(tag: String) = compose.onNodeWithTag("change-$tag").performScrollTo()
        node("ref").performTextInput("V-1")
        estimate.drop(3).forEachIndexed { i, part -> node("field-$i").performTextInput(part) }
        node("review").performClick()
        compose.runOnIdle { assertTrue(rows.value.isEmpty()) }
        node("save").performClick()
        compose.runOnIdle {
            assertEquals(listOf(estimate), rows.value)
            english.value = true
        }
        compose.waitForIdle()
        fun display(text: String) {
            val match = compose.onNodeWithText(text)
            match.assertExists()
            match.performScrollTo()
            compose.waitForIdle()
            match.assertIsDisplayed()
        }
        display("Forecast · v1 · 1250 XAF")
        display("A · 2028-02-28 → 2028-02-29")
        node("review").performClick()
        display("This version is already saved.")
        compose.runOnIdle { assertEquals(1, rows.value.size) }
    }
}
