package cm.naxa.naxaservices

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cm.naxa.naxaservices.data.NaxaServicesLocalRepository
import cm.naxa.naxaservices.data.NsServicesDatabase
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PressingHandoffInstrumentedTest {
    @Test fun ticketHandoffSurvivesReopenWithoutDuplicateTransitions() = runBlocking<Unit> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val filename = "handoff-" + UUID.randomUUID() + ".db"
        suspend fun <T> withRepository(block: suspend (NaxaServicesLocalRepository) -> T): T {
            val db = Room.databaseBuilder(context, NsServicesDatabase::class.java, filename).build()
            return try { block(NaxaServicesLocalRepository(db)) } finally { db.close() }
        }
        val org = UUID.randomUUID().toString()
        val site = UUID.randomUUID().toString()
        val actor = UUID.randomUUID().toString()
        val otherSite = UUID.randomUUID().toString()
        try {
            val order = withRepository { repo ->
                val ticket = repo.createPressingOrder(org, site, null, "Client fictif", "", "Deux chemises", 2000L, 0L, 1800000000000L, actor)
                assertEquals("received", ticket.status)
                assertTrue(ticket.ticketNumber.startsWith("PRS-"))
                assertNull(repo.dao.findPressingOrder(ticket.id, org, otherSite))
                ticket
            }
            for ((from, to) in listOf("received" to "in_progress", "in_progress" to "ready", "ready" to "picked_up")) {
                withRepository { repo ->
                    val snapshot = requireNotNull(repo.dao.findPressingOrder(order.id, org, site))
                    assertEquals(from, snapshot.status)
                    val wrongSiteFailure = runCatching { repo.advancePressingOrder(snapshot.copy(siteId = otherSite), actor, "Périmètre refusé") }.exceptionOrNull()
                    assertTrue(wrongSiteFailure is IllegalStateException)
                    repo.advancePressingOrder(snapshot, actor, "Passage vers " + to)
                    val replayFailure = runCatching { repo.advancePressingOrder(snapshot, actor, "Double geste") }.exceptionOrNull()
                    assertTrue(replayFailure is IllegalArgumentException)
                }
            }
            withRepository { repo ->
                val pickedUp = requireNotNull(repo.dao.findPressingOrder(order.id, org, site))
                assertEquals("picked_up", pickedUp.status)
                assertEquals(order.ticketNumber, pickedUp.ticketNumber)
                assertEquals("Deux chemises", pickedUp.itemsSummary)
                assertNull(repo.dao.findPressingOrder(order.id, org, otherSite))
                val transitions = repo.dao.observePressingStatusEvents(order.id, org, site).first()
                assertEquals(3, transitions.size)
                assertEquals(setOf("received" to "in_progress", "in_progress" to "ready", "ready" to "picked_up"),
                    transitions.map { it.fromStatus to it.toStatus }.toSet())
                assertTrue(repo.dao.observePressingStatusEvents(order.id, org, otherSite).first().isEmpty())
            }
        } finally {
            context.deleteDatabase(filename)
        }
    }
}
