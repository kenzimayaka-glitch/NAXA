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
class InventoryBulk4InstrumentedTest {
    @Test fun competingConsumptionCannotOversellAndDurableReadbackStaysScoped() = runBlocking<Unit> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val filename = "stock-${UUID.randomUUID()}.db"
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
                val id = repo.createInventoryItem(org, site, "FIXTURE", "Article test", "unit", 0.0).id
                repo.recordInventoryMovement(org, site, id, "in", 5.0, "Entrée test", operator)
                val results = coroutineScope {
                    List(2) { async {
                        runCatching { repo.recordInventoryMovement(org, site, id, "consumption", 4.0, "Consommation test", operator) }
                    } }.awaitAll()
                }
                assertEquals(1, results.count { it.isSuccess })
                assertEquals(1, results.count { it.exceptionOrNull() is IllegalArgumentException })
                assertTrue(runCatching { repo.recordInventoryMovement(org, other, id, "consumption", 1.0, "Hors site", operator) }.exceptionOrNull() is IllegalArgumentException)
                id
            }
            disk { repo ->
                assertEquals(1.0, requireNotNull(repo.dao.findInventoryItem(id, org, site)).quantity, 0.0001)
                assertNull(repo.dao.findInventoryItem(id, org, other))
                assertEquals(2, repo.dao.observeInventoryMovements(org, site).first().size)
                assertTrue(repo.dao.observeInventoryMovements(org, other).first().isEmpty())
            }
        } finally { context.deleteDatabase(filename) }
    }
}
