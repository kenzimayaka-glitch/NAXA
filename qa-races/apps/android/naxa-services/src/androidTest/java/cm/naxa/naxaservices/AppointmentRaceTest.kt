package cm.naxa.naxaservices

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cm.naxa.naxaservices.data.NaxaServicesLocalRepository
import cm.naxa.naxaservices.data.NsServicesDatabase
import kotlinx.coroutines.runBlocking
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class AppointmentRaceTest {
    private val org = UUID.randomUUID().toString()
    private val site = UUID.randomUUID().toString()
    private val member = UUID.randomUUID().toString()
    private val start = 1_900_000_000_000L
    private val slot = 1_800_000L
    private val end = start + slot

    private fun scenario(test: suspend (NaxaServicesLocalRepository) -> Unit) = runBlocking<Unit> {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(), NsServicesDatabase::class.java
        ).build()
        try { test(NaxaServicesLocalRepository(db)) } finally { db.close() }
    }

    private suspend fun NaxaServicesLocalRepository.book(at: Long = start, staff: String = member) =
        createAppointment(org, site, null, "Client QA", "Prestation QA", staff, at, at + slot, 0L, member)

    private suspend fun rejected(block: suspend () -> Unit) {
        assertTrue(runCatching { block() }.exceptionOrNull() is IllegalArgumentException)
    }

    @Test fun concurrentRequestsHaveOnlyOneWinnerAndAdjacentSlotStaysFree() = scenario { repo ->
        val attempts = coroutineScope {
            List(2) { async(Dispatchers.IO) { runCatching { repo.book() } } }.awaitAll()
        }
        assertEquals(1, attempts.count { it.isSuccess })
        assertEquals(1, attempts.count { it.exceptionOrNull() is IllegalArgumentException })
        assertEquals(end, repo.book(end).startsAtMillis)
        rejected { repo.book(end - 1) }
    }

    @Test fun previousViewCannotCancelOrMoveAnAlreadyMovedBooking() = scenario { repo ->
        val original = repo.book()
        val moved = repo.rescheduleAppointment(org, site, original.id, end, end + slot, "Report", member, original)
        rejected { repo.transitionAppointmentStatus(org, site, original.id, "cancelled", "Ancienne vue", member, original) }
        rejected { repo.rescheduleAppointment(org, site, original.id, start, end, "Ancienne vue", member, original) }
        assertEquals(moved, repo.dao.findAppointment(org, site, original.id))
        assertEquals(1, repo.dao.countOutboxActions(org, "appointment", original.id,
            listOf("appointment.rescheduled", "appointment.status_changed")))
        assertEquals("confirmed", repo.transitionAppointmentStatus(
            org, site, moved.id, "confirmed", "Accord client", member, moved
        ).status)
    }

    @Test fun staleStatusAndConflictingOrUnchangedSlotsDoNotQueueSync() = scenario { repo ->
        val first = repo.book()
        repo.book(end)
        val confirmed = repo.transitionAppointmentStatus(org, site, first.id, "confirmed", "Accord", member, first)
        rejected { repo.rescheduleAppointment(org, site, first.id, start - slot, start, "Report", member, first) }
        rejected { repo.rescheduleAppointment(org, site, first.id, end, end + slot, "Conflit", member, confirmed) }
        rejected { repo.rescheduleAppointment(org, site, first.id, start, end, "Identique", member, confirmed) }
        rejected { repo.rescheduleAppointment(org, site, first.id, start - slot, start, "x".repeat(501), member, confirmed) }
        assertEquals(confirmed, repo.dao.findAppointment(org, site, first.id))
        assertEquals(0, repo.dao.countOutboxActions(org, "appointment", first.id, listOf("appointment.rescheduled")))
    }

    @Test fun staffWhitespaceCannotEvadeOverlap() = scenario { repo ->
        repo.book()
        rejected { repo.book(staff = " ") }
        rejected { repo.book(staff = " " + member) }
        rejected { repo.book(staff = member + " ") }
        val colleague = UUID.randomUUID().toString()
        assertEquals(colleague, repo.book(staff = colleague).assignedMemberId)
    }

    @Test fun doualaTimeRoundTripsAcrossMidnightAndRejectsPartialInput() {
        val instant = Instant.parse("2028-02-28T23:30:00Z").toEpochMilli()
        assertEquals("2028-02-29 00:30", AppointmentTime.format(instant))
        assertEquals(instant, checkNotNull(AppointmentTime.parse("2028-02-29 00:30")))
        for (input in listOf("2027-02-29 00:30", "2028-02-29 00:30Z", "2028-02-29 24:00", "2028-2-29 0:30")) {
            assertNull(AppointmentTime.parse(input))
        }
    }
}
