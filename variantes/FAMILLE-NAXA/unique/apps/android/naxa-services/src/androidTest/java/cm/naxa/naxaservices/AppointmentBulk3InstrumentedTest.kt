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

@RunWith(AndroidJUnit4::class)
class AppointmentBulk3InstrumentedTest {
    @Test fun appointmentConflictAndCancellationSurviveDatabaseReopen() = runBlocking<Unit> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val filename = "bulk3-" + UUID.randomUUID() + ".db"
        fun open() = Room.databaseBuilder(context, NsServicesDatabase::class.java, filename).build()
        suspend fun <T> withDatabase(block: suspend (NsServicesDatabase) -> T): T {
            val db = open()
            return try { block(db) } finally { db.close() }
        }
        val org = UUID.randomUUID().toString()
        val site = UUID.randomUUID().toString()
        val otherSite = UUID.randomUUID().toString()
        val member = UUID.randomUUID().toString()
        val start = 1800000000000L
        val end = start + 3600000L
        try {
            val id = withDatabase { db ->
                val repo = NaxaServicesLocalRepository(db)
                suspend fun book() = repo.createAppointment(org, site, null, "Client fictif", "Visite fictive", member, start, end, 0L, member)
                val appt = book()
                assertEquals("booked", repo.dao.findAppointment(org, site, appt.id)?.status)
                assertTrue(runCatching { book() }.exceptionOrNull() is IllegalArgumentException)
                assertNull(repo.dao.findAppointment(org, otherSite, appt.id))
                repo.transitionAppointmentStatus(org, site, appt.id, "cancelled", "Annulation demandée", member)
                appt.id
            }
            withDatabase { db ->
                val repo = NaxaServicesLocalRepository(db)
                assertEquals("cancelled", repo.dao.findAppointment(org, site, id)?.status)
                assertNull(repo.dao.findAppointment(org, otherSite, id))
                assertTrue(runCatching {
                    repo.transitionAppointmentStatus(org, site, id, "confirmed", "Retour interdit", member)
                }.exceptionOrNull() is IllegalArgumentException)
                assertEquals("cancelled", repo.dao.findAppointment(org, site, id)?.status)
            }
        } finally {
            context.deleteDatabase(filename)
        }
    }
}
