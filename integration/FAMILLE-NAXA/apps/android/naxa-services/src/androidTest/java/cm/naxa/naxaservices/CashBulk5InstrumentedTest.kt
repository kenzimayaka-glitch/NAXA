package cm.naxa.naxaservices
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cm.naxa.naxaservices.data.NaxaServicesLocalRepository
import cm.naxa.naxaservices.data.NsServicesDatabase
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class CashBulk5InstrumentedTest {
    @Test fun varianceRequiresReasonAndOnlyOneClosureSurvivesDiskReopen() = runBlocking<Unit> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val filename = "cash-${UUID.randomUUID()}.db"
        suspend fun <T> disk(block: suspend (NaxaServicesLocalRepository) -> T): T {
            val db = Room.databaseBuilder(context, NsServicesDatabase::class.java, filename).build()
            return try { block(NaxaServicesLocalRepository(db)) } finally { db.close() }
        }
        val org = UUID.randomUUID().toString()
        val site = UUID.randomUUID().toString()
        val other = UUID.randomUUID().toString()
        val operator = UUID.randomUUID().toString()
        try {
            val id = disk { repo ->
                val id = repo.openCashSession(org, site, "register", "Recette locale", 1000L, operator).id
                assertTrue(runCatching { repo.closeCashSession(org, site, id, 900L, "", operator) }.exceptionOrNull() is IllegalArgumentException)
                assertEquals("open", repo.dao.findCashSession(id, org, site)?.status)
                assertTrue(runCatching { repo.closeCashSession(org, other, id, 900L, "Écart de recette", operator) }.exceptionOrNull() is IllegalStateException)
                val results = coroutineScope {
                    List(2) { async { runCatching { repo.closeCashSession(org, site, id, 900L, " Écart de recette ", operator) } } }.awaitAll()
                }
                assertEquals(1, results.count { it.isSuccess })
                assertEquals(1, results.count { it.exceptionOrNull() is IllegalArgumentException })
                id
            }
            disk { repo ->
                val closed = requireNotNull(repo.dao.findCashSession(id, org, site))
                assertEquals("closed", closed.status)
                assertEquals(900L, closed.countedCloseXaf)
                assertEquals(-100L, closed.varianceXaf)
                assertEquals("Écart de recette", closed.varianceReason)
                assertNull(repo.dao.findCashSession(id, org, other))
            }
        } finally { context.deleteDatabase(filename) }
    }
}
