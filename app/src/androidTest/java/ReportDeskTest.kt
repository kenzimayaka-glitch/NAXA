package cm.naxa.btp

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class ReportDeskTest {
    @get:Rule val compose = createComposeRule()
    private val stamp = "1800000000000"
    private val today = LocalDate.of(2026,3,12)
    private val events = listOf(
        listOf("A","daily","1",stamp,"BRIEF","B1","2026-03-11","Z1","Pose","A","Plan","A,B,C","A,B","F1"),
        listOf("A","daily","2",stamp,"TASK","T1","B1","Pose","B","H1","2026-03-11"),
        listOf("A","daily","3",stamp,"BLOCK","T1","2026-03-11","Plan"),
        listOf("A","supply","4",stamp,"ORDER","O1","X","kg","S","10","120",""),
        listOf("A","supply","5",stamp,"RECEIVE","D1","O1","6","4","BL1","Lot humide"),
        listOf("A","supply","6",stamp,"ISSUE","I1","D1","2,5","Z1","Z1","300")
    )
    @Test fun distinguishMissingFromZero() {
        val empty = projectReading(events,"B",today)
        assertNull(empty.allocated)
        assertNull(empty.dailyTime)
        val r = projectReading(events,"A",today)
        assertEquals(1,r.late)
        assertEquals(1,r.blocked)
        assertEquals(0,r.done)
        assertEquals("300",r.allocated!!.stripTrailingZeros().toPlainString())
        assertEquals(listOf("D1 · X · 1.5 / 2 kg"),r.deliveries)
    }
    @Test fun scopedSummary() {
        compose.setContent { ReportDesk(true,events,"A") }
        compose.onNodeWithText("Completed tasks 0 / 1").assertExists()
        compose.onNodeWithText("300 XAF").assertExists()
        compose.onNodeWithText("D1 · X · 1.5 / 2 kg").assertExists()
    }
}
