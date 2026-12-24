package cm.naxa.cotiz

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DraftReplaySummaryTest {
    @Test fun reportsConflictBeforePending() {
        assertEquals("A conflict blocked sync. Review the drafts.", draftReplaySummary(2, 3, true, true))
        assertEquals("Un conflit bloque la reprise. Vérifiez les brouillons.", draftReplaySummary(2, 3, true, false))
    }

    @Test fun distinguishesPartialPendingEmptyAndCompleted() {
        assertEquals("2 synced, 3 still pending.", draftReplaySummary(2, 3, false, true))
        assertEquals("0 synchronisés, 3 encore en attente.", draftReplaySummary(0, 3, false, false))
        assertEquals("Aucun brouillon en attente.", draftReplaySummary(0, 0, false, false))
        assertEquals("2 draft(s) synced.", draftReplaySummary(2, 0, false, true))
    }
}
