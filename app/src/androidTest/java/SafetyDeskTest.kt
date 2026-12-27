package cm.naxa.btp

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import java.time.LocalDateTime
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class SafetyDeskTest {
    @get:Rule val compose = createComposeRule()
    private val rows = mutableListOf<List<String>>()
    private val now = LocalDateTime.of(2026, 11, 3, 10, 0)
    private fun event(kind: String, number: Int, link: String = "-", group: String = "ACCESS",
        stamp: String = "2026-11-03 09:00", zone: String = "Z-0001", proof: String = "D-" + (1000 + number)) =
        listOf(kind, "R-" + (1000 + number), stamp, zone, link, proof, group)
    private fun add(row: List<String>) {
        assertTrue(row[0], safetyAllowed(rows, row, now))
        rows.add(row)
    }
    private fun deny(row: List<String>) = assertFalse(row[0], safetyAllowed(rows, row, now))

    @Test fun equipmentAndReview() {
        add(event("GEAR", 1, "E-0001", "PPE"))
        deny(event("ANOMALY", 2, "E-0001", "PPE"))
        add(event("ANOMALY", 2, "E-0001", "PPE", "2026-11-03 09:20"))
        deny(event("CHECK", 3, "R-1002", "REVIEWER"))
        deny(event("CHECK", 3, "R-1002", "SITE", "2026-11-03 09:22"))
        add(event("CHECK", 3, "R-1002", "REVIEWER", "2026-11-03 09:23"))
        assertEquals(1, safetyCounts(rows)!![7])
        deny(event("REVIEW", 4, "R-1002", "REVIEWER", "2026-11-03 09:23"))
        add(event("REVIEW", 4, "R-1002", "REVIEWER", "2026-11-03 09:24"))
        assertEquals(0, safetyCounts(rows)!![7])
        assertEquals(1, safetyCounts(rows)!![6])
        assertEquals("CHECK", rows[2][0])
    }

    @Test fun escalationAndAcknowledgementRemainDistinct() {
        add(event("HAZARD", 1))
        add(event("INCIDENT", 2))
        assertEquals(listOf(0,0,1,1,2,1,0,0,0,0), safetyCounts(rows))
        deny(event("ACK", 3, "R-1002", "HSE", zone = "Z-0002"))
        deny(event("ACK", 3, "R-9999", "HSE"))
        deny(event("ACK", 3, "R-1002", "HSE", "2026-11-03 08:59"))
        add(event("ACK", 3, "R-1002", "HSE", "2026-11-03 09:10"))
        assertEquals(listOf(0,0,1,1,1,1,0,0,1,0), safetyCounts(rows))
        deny(event("ACK", 4, "R-1002", "SITE"))
        deny(event("ESCALATE", 4, "R-1003", "SITE"))
        add(event("ESCALATE", 4, "R-1002", "SITE", "2026-11-03 09:11"))
        deny(event("ESCALATE", 5, "R-1002", "HSE"))
        add(event("ACK", 5, "R-1001", "SITE"))
        assertEquals(listOf(0,0,1,1,0,0,0,0,2,1), safetyCounts(rows))
    }

    @Test fun onlyAnonymousStructuredReferences() {
        assertNull(safetyCounts(rows))
        deny(event("INCIDENT", 1, group = "FREE TEXT"))
        deny(event("INCIDENT", 1, zone = "Z-0000"))
        deny(event("INCIDENT", 1, proof = "D-12345678"))
        deny(event("INCIDENT", 1, link = "NAME"))
        deny(event("INCIDENT", 1, stamp = "2026-11-03 10:01"))
        deny(event("INCIDENT", 1, stamp = "2026-02-30 01:00"))
        add(event("INCIDENT", 1))
        deny(event("HAZARD", 2, proof = "D-1001"))
        deny(event("HAZARD", 1, proof = "D-1020"))
        rows.add(listOf("INVALID"))
        assertNull(safetyCounts(rows))
        deny(event("GEAR", 3, "E-0001", "PPE"))
    }

    @Test fun isolatedProjectLogs() {
        add(event("HAZARD", 1))
        val ack = event("ACK", 2, "R-1001", "HSE")
        assertFalse(safetyAllowed(emptyList(), ack, now))
        assertTrue(safetyAllowed(rows, ack, now))
        assertEquals(1, rows.size)
    }

    @Test fun localEntryAndSummary() {
        val history = mutableStateListOf<List<String>>()
        compose.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    SafetyDesk(true, history) { history.add(it) }
                }
            }
        }
        compose.onNodeWithText("No entries available").performScrollTo().assertIsDisplayed()
        listOf("ref" to "1001", "zone" to "0001", "gear" to "0001", "proof" to "1001").forEach { (field, value) ->
            compose.onNodeWithTag("safety." + field).performScrollTo().performTextInput(value)
        }
        compose.onNodeWithTag("safety.save").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals("R-1001", history.single()[1])
            assertEquals("E-0001", history.single()[4])
        }
        compose.onNodeWithText("Equipment declarations · 1").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Show my references").performScrollTo().performClick()
        compose.onNodeWithText("R-1001 · Equipment declaration").performScrollTo().assertIsDisplayed()
    }
}

