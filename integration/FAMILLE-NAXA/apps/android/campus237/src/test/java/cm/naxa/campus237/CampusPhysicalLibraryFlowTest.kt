package cm.naxa.campus237

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class CampusPhysicalLibraryFlowTest {
    private val c = CampusLibraryCase(
        "synthetic", PhysicalLibraryReservation.Actor("qa", "school", "librarian"),
        PhysicalLibraryReservation.Title("book", "school", true),
        PhysicalLibraryReservation.Pupil("fixture", "school", true, true),
        PhysicalLibraryReservation.Entry("reservation-1", "school", "book", "fixture", "waiting"),
        emptyList(), 1L)
    private inner class Host : CampusLibraryHost {
        var current = c
        var writes = 0
        var result: PhysicalLibraryReservation.Entry? = null
        var afterWrite: () -> Unit = {}
        override suspend fun load() = current
        override suspend fun submit(request: PhysicalLibraryReservation.Entry) { writes++; afterWrite() }
        override suspend fun read(id: String) = result
    }
    @Test fun matchingReadbackConfirms() = runBlocking {
        val h = Host()
        h.result = c.request
        assertEquals(CampusLibraryOutcome.CONFIRMED, reserveCampusBook(h, c))
        assertEquals(1, h.writes)
    }
    @Test fun changedSessionCannotConfirmAfterWrite() = runBlocking {
        val h = Host()
        h.result = c.request
        h.afterWrite = { h.current = c.copy(session = "different") }
        assertEquals(CampusLibraryOutcome.PENDING, reserveCampusBook(h, c))
        assertEquals(1, h.writes)
    }
    @Test fun absentOrForeignReadbackNeverConfirms() = runBlocking {
        val h = Host()
        h.result = c.request.copy(school = "other-school")
        assertEquals(CampusLibraryOutcome.PENDING, reserveCampusBook(h, c))
        assertEquals(1, h.writes)
    }
}
