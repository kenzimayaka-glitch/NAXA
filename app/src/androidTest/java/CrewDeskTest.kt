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

class CrewDeskTest {
    @get:Rule val ui = createComposeRule()
    private val slot = "2028-02-29 21:00 05:00"
    private val booking = listOf("BOOK", "S1", "N", "L", "T1/2", "E1", "A:Lead,B:Fit", slot)
    private val clock = listOf("CLOCK", "S1", "A", slot, "23:50-00:10,02:00-02:10")
    private val change = listOf("FIX", "S1", "A", slot, "23:45-00:15", "Pause corrigée", "1")
    private val note = listOf("NOTE", "S1", "A", "REF-1", "1")

    @Test fun simultaneousResourcesAndCapacity() {
        val history = listOf(booking)
        val second = listOf("BOOK", "S2", "Sud", "B", "T2/1", "E2", "C:Lead", "2028-03-01 04:59 08:00")
        fun revised(index: Int, value: String) = second.toMutableList().also { it[index] = value }
        assertNull(crewIssue(history, second))
        assertNotNull(crewIssue(history, revised(4, "t1/3")))
        assertNotNull(crewIssue(history, revised(5, "e1")))
        assertNotNull(crewIssue(history, revised(6, "b:Driver")))
        assertNotNull(crewIssue(history, revised(6, "C:Driver,D:Lead")))
        assertNotNull(crewIssue(history, revised(6, "C:")))
        assertNotNull(crewIssue(history, booking))
        assertNull(crewIssue(history, booking.toMutableList().also {
            it[1] = "S3"
            it[7] = "2028-03-01 05:00 08:00"
        }))
    }

    @Test fun timedBreaksAreDeductedOnce() {
        assertEquals(CrewTotals(450, 280, 390), crewTotals(slot, clock[4]))
        assertEquals(CrewTotals(120, 0, 120), crewTotals("2028-02-29 22:00 00:00", "-"))
        assertEquals(CrewTotals(120, 0, 60), crewTotals("2028-03-01 05:00 07:00", "-"))
        for (breaks in listOf("20:00-21:00", "23:45-00:05,00:04-00:20", "21:00-05:00", "00:10-00:10"))
            assertNotNull(crewIssue(listOf(booking), clock.dropLast(1) + breaks))
        assertNotNull(crewIssue(listOf(booking), clock.take(3) + listOf("2028-03-01 04:00 06:00", "-")))
        assertNotNull(crewIssue(listOf(booking), listOf("CLOCK", "S1", "X", slot, "-")))
    }

    @Test fun correctionSupersedesReportedReviewAndRejectsStaleWrites() {
        val before = listOf(booking, clock)
        assertNotNull(crewIssue(before, clock))
        assertNull(crewIssue(before, note))
        val reviewed = before + listOf(note)
        assertNotNull(crewIssue(reviewed, note))
        assertNotNull(crewIssue(reviewed, change.take(5) + listOf("", "1")))
        assertNull(crewIssue(reviewed, change))
        val corrected = reviewed + listOf(change)
        assertNotNull(crewIssue(corrected, change))
        assertNotNull(crewIssue(corrected, note))
        assertNull(crewIssue(corrected, note.take(3) + listOf("REF-2", "2")))
        assertNotNull(crewIssue(listOf(clock), booking))
        assertNotNull(crewIssue(before, listOf("APPROVE", "S1", "A")))
    }

    @Test fun touchClockAndRereadNetTime() {
        val rows = mutableStateOf(listOf(booking))
        ui.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    CrewDesk(false, rows.value) { rows.value = rows.value + listOf(it) }
                }
            }
        }
        fun node(key: String) = ui.onNodeWithTag("crew-$key").performScrollTo()
        node("mode").performClick()
        ui.onNodeWithText("Pointage").performClick()
        clock.drop(1).forEachIndexed { i, value -> node(i.toString()).performTextInput(value) }
        node("review").performClick()
        ui.runOnIdle { assertEquals(1, rows.value.size) }
        node("save").performClick()
        ui.runOnIdle { assertEquals(listOf(booking, clock), rows.value) }
        ui.onNodeWithText("A · v1 · 450 min · Validation attendue").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Après minuit · 280 min · Nuit · 390 min").performScrollTo().assertIsDisplayed()
        node("review").performClick()
        ui.onNodeWithText("Utilisez la correction motivée.").performScrollTo().assertIsDisplayed()
        ui.runOnIdle { assertEquals(2, rows.value.size) }
    }
}
