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

class DailyDeskTest {
    @get:Rule val compose = createComposeRule()
    private val day = "2026-03-11"
    private val brief = listOf("BRIEF", "B1", day, "Z1", "Pose", "A", "Plan", "A,B,C", "A,B", "F1")
    private val task = listOf("TASK", "T1", "B1", "Pose", "B", "H1", day)
    private val block = listOf("BLOCK", "T1", day, "Plan")
    private val resume = listOf("RESUME", "T1", day, "Plan2")
    private val done = listOf("DONE", "T1", day, "P1")
    private val log = listOf("LOG", "B1", "1", "2", "F1", "T1", "Pose", "J1", "Sec", "")

    private fun List<String>.withField(i: Int, value: String) = toMutableList().also { it[i] = value }
    private fun rejects(vararg rows: List<String>) {
        assertTrue(runCatching { replayDaily(rows.toList()) }.exceptionOrNull() is IllegalArgumentException)
    }

    @Test fun dailyBriefingChecksZoneRosterAndAttendance() {
        replayDaily(listOf(brief))
        rejects(brief.withField(2, "2026-02-29"))
        rejects(brief.withField(5, "C"))
        rejects(brief.withField(8, "A,A"))
        rejects(brief.withField(8, "A,D"))
        rejects(brief.withField(9, ""))
        rejects(brief, brief.withField(1, "B2"))
        rejects(brief.dropLast(1))
    }

    @Test fun dailyTaskTracksBlocksAndEvidence() {
        rejects(task)
        rejects(brief, task.withField(4, "C"))
        rejects(brief, task.withField(5, ""))
        rejects(brief, task.withField(6, "2026-03-10"))
        rejects(brief, task, resume)
        rejects(brief, task, block, done)
        rejects(brief, task, block, resume.withField(3, ""))
        rejects(brief, task, done.withField(3, ""))
        rejects(brief, task, done, block)
        rejects(brief, task, done.withField(2, "2026-03-12"))
        replayDaily(listOf(brief, task, block, resume, done))
    }

    @Test fun dailyLogReconcilesWorkCountAndWeatherRevisions() {
        rejects(brief, task, log)
        rejects(brief, task, done, log.withField(3, "3"))
        rejects(brief, task, done, log.withField(4, "F2"))
        rejects(brief, task, done, log.withField(5, "-"))
        rejects(brief, task, done, log.withField(7, ""))
        rejects(brief, task, done, log, log.withField(9, "M1"))
        replayDaily(listOf(brief, task, done, log, log.withField(2, "2").withField(9, "M1")))
    }

    @Test fun dailyEntryRejectsBlankThenShowsPersistedRowInBothLanguages() {
        val rows = mutableStateOf<List<List<String>>>(emptyList())
        val en = mutableStateOf(false)
        compose.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    DailyDesk(en.value, rows.value) { rows.value = rows.value + listOf(it) }
                }
            }
        }
        compose.onNodeWithTag("dailySave").performScrollTo().performClick()
        compose.onNodeWithTag("dailyError").assertExists()
        compose.runOnIdle { assertTrue(rows.value.isEmpty()) }
        brief.drop(1).forEachIndexed { i, s ->
            compose.onNodeWithTag("dailyField$i").performScrollTo().performTextInput(s)
        }
        compose.onNodeWithTag("dailySave").performScrollTo().performClick()
        compose.onNodeWithText("Comptes pointés · A,B").assertExists()
        compose.runOnIdle {
            assertEquals(listOf(brief), rows.value)
            en.value = true
        }
        compose.onNodeWithText("Checked-in accounts · A,B").assertExists()
    }
}
