package cm.naxa.btp

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class PermitDeskTest {
    @get:Rule val compose = createComposeRule()
    private val today = LocalDate.of(2026, 12, 12)
    private val history = mutableListOf<List<String>>()
    private fun event(type: String, id: String, key: String, field: String,
        details: String = "Document", owner: String = "A", date: String = "2026-11-01") =
        listOf(type, id, date, key, owner, field, details)
    private fun record(row: List<String>) {
        assertTrue(row[0], permitAllowed(history, row, today))
        history.add(row)
    }
    private fun block(row: List<String>) = assertFalse(row[0], permitAllowed(history, row, today))

    @Test fun permitAndPolicyChecks() {
        block(event("PERMIT", "P", "Issuer", "2026-02-29"))
        block(event("PERMIT", "P", "Issuer", "2026-10-30"))
        block(event("PERMIT", "P", "Issuer", "2026-11-03", ""))
        record(event("PERMIT", "P", "Issuer", "2026-11-03"))
        block(event("PERMIT", "P2", "Issuer", "2026-11-03"))
        block(event("CHECK", "C", "P", "Reference", date = "2026-11-04"))
        record(event("CHECK", "C", "P", "Reference", date = "2026-11-03"))
        record(event("POLICY", "I", "Insurer", "2027-11-02"))
        block(event("CHECK", "C", "I", "Review"))
        record(event("RETURN", "R", "I", "Evidence", "Correction required"))
        block(event("CHECK", "C2", "I", "Evidence"))
        record(event("CHECK", "C2", "I", "Follow-up"))
        block(event("CHECK", "C3", "I", "Future", date = "2026-12-13"))
    }

    @Test fun tenderToContract() {
        record(event("TENDER", "T", "Scope", "2026-11-10"))
        val award = event("AWARD", "A", "T", "Decision", date = "2026-11-11")
        block(award)
        block(event("ATTACH", "D", "T", "2026-11-09"))
        block(event("ATTACH", "D", "T", "2026-12-20", date = "2026-11-11"))
        record(event("ATTACH", "D", "T", "2026-12-20"))
        block(award)
        record(event("RETURN", "R", "D", "Review"))
        block(award)
        record(event("CHECK", "V", "D", "Review2"))
        block(event("AWARD", "A", "T", "Decision"))
        record(award)
        block(event("LOST", "N", "T", "Notice", date = "2026-11-12"))
        block(event("RETURN", "R2", "D", "Review3"))
        block(event("CONTRACT", "C", "T", "Contract", date = "2026-11-12"))
        record(event("CONTRACT", "C", "A", "Contract", date = "2026-11-12"))
        block(event("CONTRACT", "C2", "A", "Other", date = "2026-11-12"))
    }

    @Test fun unsuccessfulTender() {
        record(event("TENDER", "T", "Scope", "2026-11-10"))
        record(event("LOST", "N", "T", "Notice", date = "2026-11-12"))
        block(event("CONTRACT", "C", "N", "Contract", date = "2026-11-13"))
    }

    @Test fun revisionScopedResponses() {
        record(event("PLAN", "P1", "DRAW", "A"))
        block(event("PLAN", "DUP", "DRAW", "a"))
        block(event("ASK", "Q", "P1", "2026-11-05", owner = "B"))
        record(event("ASK", "Q", "P1", "2026-11-05"))
        record(event("PLAN", "P2", "DRAW", "B", owner = "B", date = "2026-11-03"))
        block(event("ASK", "OLD", "P1", "2026-11-07", "Old revision"))
        record(event("ASK", "NEW", "P2", "2026-11-07", owner = "B", date = "2026-11-04"))
        block(event("ANSWER", "ANS", "Q", "File", owner = "B", date = "2026-11-08"))
        record(event("ANSWER", "ANS", "Q", "File", "Late response", date = "2026-11-08"))
        block(event("ANSWER", "ANS2", "Q", "File2", date = "2026-11-09"))
        record(event("ANSWER", "ANS3", "NEW", "File3", owner = "B", date = "2026-11-09"))
        assertEquals("P1", history.single { it[1] == "Q" }[3])
        assertEquals("P2", history.single { it[1] == "NEW" }[3])
    }

    @Test fun invalidHistoryStopsEntry() {
        history.add(listOf("PLAN"))
        block(event("PERMIT", "P", "Issuer", "2027-11-02"))
    }

    @Test fun enterAndReadPermit() {
        val rows = mutableStateListOf<List<String>>()
        compose.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    PermitDesk(false, rows) { rows.add(it) }
                }
            }
        }
        val values = listOf("P1", "2020-01-01", "Bureau", "Titulaire", "2021-01-01", "Document")
        values.forEachIndexed { i, input ->
            compose.onNodeWithTag("permit." + i).performScrollTo().performTextInput(input)
        }
        compose.onNodeWithTag("permit.save").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf("PERMIT") + values, rows.single()) }
        compose.onNodeWithText("P1 · Permis délivré · 2020-01-01").performScrollTo().assertIsDisplayed()
    }
}

