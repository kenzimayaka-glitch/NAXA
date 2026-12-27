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

class StatementDeskTest {
    @get:Rule val ui = createComposeRule()
    private val prior = "S1,2028-01-31,C1,1000,0,100,400"
    private val current = "S2,2028-02-29,C1,300,-20,10,200"
    private val other = "S3,2028-02-29,C2,900,0,0,0"
    private val period = listOf("C1", "2028-02-01", "2028-02-29", "560")
    private fun csv(vararg rows: String) = statementImport(
        ("\uFEFF" + statementHeader + "\r\n" + rows.joinToString("\r\n") + "\r\n").toByteArray())
    private val batch = csv(prior, current, other)

    @Test fun strictCsvAndByteIntegrity() {
        assertNull(statementIssue(emptyList(), batch))
        assertNotNull(statementIssue(listOf(batch), batch))
        assertNotNull(statementIssue(listOf(batch), csv(other, current)))
        assertNotNull(statementIssue(emptyList(), batch.take(2) + batch[2].replace("1000", "1001")))
        assertTrue(runCatching { statementImport(byteArrayOf(0xc3.toByte(), 0x28)) }.isFailure)
        assertTrue(runCatching { statementImport(ByteArray(65537)) }.isFailure)
        assertTrue(runCatching { csv(prior, prior) }.isFailure)
        assertTrue(runCatching { csv(*(1..251).map { prior.replace("S1,", "X$it,") }.toTypedArray()) }.isFailure)
        for (bad in listOf(prior.replace("1000", "-1"), prior.replace("1000", "1.0"),
                prior.replace("S1", "=FORMULA"), prior.replace("01-31", "02-31"), "$prior,extra"))
            assertTrue(runCatching { csv(bad) }.isFailure)
    }

    @Test fun cumulativeAndLinkedJustification() {
        val journal = listOf(batch)
        val result = statementResult(journal, period)
        assertEquals("500", result.opening.toString())
        assertEquals("570", result.closing.toString())
        assertEquals("10", result.difference.toString())
        assertEquals(1, result.count)
        val record = listOf("MATCH") + period + result.fingerprint + listOf("RET", "PJ1", "d".repeat(64))
        assertNull(statementIssue(journal, record))
        assertNotNull(statementIssue(journal, record.dropLast(3) + listOf("-", "-", "-")))
        assertNotNull(statementIssue(journal, record.dropLast(1) + "bad"))
        assertNotNull(statementIssue(journal + listOf(record), record))
        val late = csv("S4,2028-02-28,C1,0,0,0,10")
        assertNotNull(statementIssue(journal + listOf(late), record))
        assertNull(statementIssue(journal + listOf(record), late))
        val revised = statementResult(journal + listOf(late), period)
        assertEquals("0", revised.difference.toString())
        assertNotEquals(result.fingerprint, revised.fingerprint)
    }

    @Test fun readAndRecordWithoutAutomaticPayment() {
        val rows = mutableStateOf(listOf(batch))
        ui.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    StatementDesk(true, rows.value) { rows.value = rows.value + listOf(it) }
                }
            }
        }
        fun node(key: String) = ui.onNodeWithTag("statement-$key").performScrollTo()
        period.forEachIndexed { i, value -> node(i.toString()).performTextInput(value) }
        node("calculate").performClick()
        ui.onNodeWithText("Difference · 10 XAF").performScrollTo().assertIsDisplayed()
        node("save").assertIsNotEnabled()
        node("3").performTextReplacement("570")
        node("calculate").performClick()
        node("save").performClick()
        ui.runOnIdle {
            assertEquals(2, rows.value.size)
            assertEquals("MATCH", rows.value.last().first())
        }
        ui.onNodeWithText("Imports and reviews").performScrollTo().performClick()
        ui.onNodeWithText("Difference · 0 XAF").performScrollTo().assertIsDisplayed()
    }
}
