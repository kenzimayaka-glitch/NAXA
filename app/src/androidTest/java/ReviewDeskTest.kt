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

class ReviewDeskTest {
    @get:Rule val compose = createComposeRule()
    private val work = listOf("WORK", "W", "1", "A", "B", "S1", "M1", "", "Z", "m", "12", "10")
    private val refusal = listOf("REFUSE", "W", "1", "B", "M1", "Mesure", "R1")
    private val correction = listOf("WORK", "W", "2", "A", "B", "S2", "M2", "Reprise", "Z", "m", "12", "9")
    private val result = listOf("ACCEPT", "W", "2", "B", "M2", "Conforme", "R2", "8,5")
    private val quote = listOf("QUOTE", "Q", "1", "A", "B", "S3", "D1", "", "10000", "9000")
    private val review = listOf("ACCEPT", "Q", "1", "B", "D1", "Conforme", "R3", "")
    private val digest = "ad".repeat(32)
    private val pdf = listOf("PDF", "Q", "1", "P1.pdf", digest, "C", "V1")
    private val delivery = listOf("SHARE", "Q", "1", "P1.pdf", digest, "C", "Consent1", "L1")
    private val contract = listOf("CONTRACT", "Q", "1", "L1", "K", "1", "C", "K1")
    private val agreement = listOf("AGREEMENT", "Q", "1", "K", "1", "C", "Proof1", "D", "Approval1")

    private fun List<String>.field(i: Int, value: String) = toMutableList().also { it[i] = value }
    private fun refuses(vararg events: List<String>) {
        assertTrue(runCatching { replayReview(events.toList()) }.exceptionOrNull() is IllegalArgumentException)
    }

    @Test fun reviewProgressRequiresDistinctReviewerEvidenceAndCorrectedMeasurements() {
        refuses(work.field(4, "a"))
        refuses(work.field(11, "13"))
        refuses(work, refusal.field(3, "D"))
        refuses(work, refusal.field(5, ""))
        refuses(work, correction)
        refuses(work, refusal, correction.field(7, ""))
        refuses(work, refusal, correction.field(6, "M1"))
        refuses(work, refusal, correction.field(9, "kg"))
        refuses(work, refusal, correction, result.field(4, "M1"))
        refuses(work, refusal, correction, result.field(7, "10"))
        refuses(work, refusal, correction, result, result.field(6, "R4"))
        replayReview(listOf(work, refusal, correction, result))
    }

    @Test fun reviewQuoteRevisionSupersedesPriorEvidence() {
        val negative = review.dropLast(1).field(0, "REFUSE").field(5, "Tarif")
        val revised = quote.field(2, "2").field(5, "S4").field(6, "D2").field(7, "Tarif revu")
        val accepted = review.field(2, "2").field(4, "D2").field(6, "R4")
        refuses(quote, negative, pdf)
        refuses(quote, negative, revised, review)
        refuses(quote, negative, revised, accepted, pdf)
        refuses(quote, review, review)
        replayReview(listOf(quote, negative, revised, accepted, pdf.field(2, "2")))
    }

    @Test fun reviewPdfDeliveryNeedsExactReferenceDigestRecipientAndConsent() {
        refuses(quote, review, pdf.field(4, "abc"))
        refuses(quote, review, pdf, delivery.field(3, "P2.pdf"))
        refuses(quote, review, pdf, delivery.field(4, "db".repeat(32)))
        refuses(quote, review, pdf, delivery.field(5, "X"))
        refuses(quote, review, pdf, delivery.field(6, ""))
        refuses(quote, review, pdf, delivery, delivery)
        replayReview(listOf(quote, review, pdf, delivery))
    }

    @Test fun reviewContractRevisionAndDistinctControlAreMandatory() {
        val next = contract.field(5, "2").field(7, "K2")
        refuses(quote, review, pdf, contract)
        refuses(quote, review, pdf, delivery, contract, next, agreement)
        refuses(quote, review, pdf, delivery, contract, agreement.field(7, "A"))
        refuses(quote, review, pdf, delivery, contract, agreement.field(8, "V1"))
        refuses(quote, review, pdf, delivery, contract, agreement, agreement)
        replayReview(listOf(quote, review, pdf, delivery, contract, next, agreement.field(4, "2")))
    }

    @Test fun reviewComposeRecordsReasonAndRereadsRefusalInTwoLanguages() {
        val rows = mutableStateOf(listOf(work))
        val en = mutableStateOf(false)
        compose.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ReviewDesk(en.value, rows.value) { rows.value = rows.value + listOf(it) }
                }
            }
        }
        compose.onNodeWithTag("reviewREFUSE").performScrollTo().performClick()
        compose.onNodeWithTag("reviewSave").performScrollTo().performClick()
        compose.onNodeWithTag("reviewError").assertExists()
        compose.runOnIdle { assertEquals(listOf(work), rows.value) }
        refusal.drop(1).forEachIndexed { i, s ->
            compose.onNodeWithTag("reviewField$i").performScrollTo().performTextInput(s)
        }
        compose.onNodeWithTag("reviewSave").performScrollTo().performClick()
        compose.onNodeWithText("Motif du refus · Mesure").assertExists()
        compose.runOnIdle {
            assertEquals(listOf(work, refusal), rows.value)
            en.value = true
        }
        compose.onNodeWithText("Reason for refusal · Mesure").assertExists()
    }
}
