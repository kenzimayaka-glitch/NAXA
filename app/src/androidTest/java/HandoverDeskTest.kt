package cm.naxa.btp

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class HandoverDeskTest {
    @get:Rule val compose = createComposeRule()
    private val log = mutableListOf<List<String>>()
    private fun row(kind: String, id: String, link: String = "Zone", proof: String = "Doc",
        note: String = "Constat", lot: String = "L1", date: String = "2026-11-02") =
        listOf(kind, lot, date, id, link, proof, note)
    private fun accept(event: List<String>) {
        assertTrue(event[0], handoverAllowed(log, event))
        log.add(event)
    }
    private fun reject(event: List<String>) = assertFalse(event[0], handoverAllowed(log, event))
    private val hash = "a".repeat(64)
    private fun start() {
        accept(row("CHECK", "C"))
        accept(row("ACCEPTED", "PV", proof = hash))
    }

    @Test fun recordAgainstDefects() {
        reject(row("ACCEPTED", "PV", proof = hash))
        accept(row("ISSUE", "R"))
        reject(row("ACCEPTED", "PV", proof = hash))
        reject(row("CONDITIONAL", "PV", proof = hash))
        accept(row("CONDITIONAL", "PV", proof = hash, note = "Suite [R]"))
        reject(row("CLEAR", "K", "R", lot = "L2"))
        accept(row("CLEAR", "K", "R"))
        reject(row("ACCEPTED", "PV2", proof = hash))
        accept(row("ACCEPTED", "PV2", proof = "b".repeat(64)))
    }

    @Test fun documentIndex() {
        start()
        reject(row("FILE", "A", "WRONG"))
        accept(row("PLAN", "P1", "PV", "v1"))
        accept(row("PLAN", "P2", "PV", "v2"))
        accept(row("FILE", "F", "PV", "v1"))
        reject(row("REVIEW", "X", "PV"))
        accept(row("REVIEW", "V", "P1"))
        reject(row("REVIEW", "V2", "P1"))
        accept(row("REVIEW", "V3", "F"))
    }

    @Test fun warrantyLifecycle() {
        start()
        reject(row("TERM", "W", "PV", "2026-10-01"))
        reject(row("TERM", "W", "PV", "2027-02-29"))
        reject(row("TERM", "W", "PV", "2027-01-01", "CTR"))
        accept(row("TERM", "W", "PV", "2027-01-01", "CTR | Clause 4"))
        reject(row("CLAIM", "S", "W", lot = "L2"))
        accept(row("CLAIM", "S", "W", date = "2027-01-02"))
        reject(row("DENY", "D", "S"))
        accept(row("DENY", "D", "S", date = "2027-01-03"))
        reject(row("COVER", "D2", "S", date = "2027-01-04"))
    }

    @Test fun rejectionAndCorruptHistory() {
        accept(row("CHECK", "C"))
        reject(row("REFUSED", "PV"))
        accept(row("REFUSED", "PV", proof = hash))
        reject(row("ACCEPTED", "PV2", proof = "b".repeat(64)))
        reject(row("CHECK", "C"))
        log.add(listOf("CHECK"))
        reject(row("CHECK", "C2"))
    }

    @Test fun enterInspection() {
        val rows = mutableStateListOf<List<String>>()
        compose.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    HandoverDesk(true, rows) { rows.add(it) }
                }
            }
        }
        listOf("lot" to "L1", "date" to "2026-11-02", "ref" to "C",
            "subject" to "Zone", "proof" to "Doc", "notes" to "Constat").forEach { (key, input) ->
            compose.onNodeWithTag("handover." + key).performScrollTo().performTextInput(input)
        }
        compose.onNodeWithTag("handover.save").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(row("CHECK", "C"), rows.single()) }
        compose.onNodeWithText("Package history").performScrollTo().assertIsDisplayed()
    }
}

