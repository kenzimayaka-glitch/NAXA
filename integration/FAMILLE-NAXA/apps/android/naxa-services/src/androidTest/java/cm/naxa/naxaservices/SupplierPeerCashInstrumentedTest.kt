package cm.naxa.naxaservices

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cm.naxa.naxaservices.data.LocalPurchaseDocument
import cm.naxa.naxaservices.data.NaxaServicesLocalRepository
import cm.naxa.naxaservices.data.NsServicesDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class SupplierPeerCashInstrumentedTest {
    private fun id() = UUID.randomUUID().toString()
    private val org = id()
    private val site = id()
    private val actor = id()
    private val purchase = id()
    private val source = id()
    private val peer = id()
    private val key = id()
    private val canonical = id()
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private suspend fun <T> disk(file: String, block: suspend (NaxaServicesLocalRepository) -> T): T {
        val db = Room.databaseBuilder(context, NsServicesDatabase::class.java, file).build()
        return try { block(NaxaServicesLocalRepository(db)) } finally { db.close() }
    }

    private suspend fun seed(repo: NaxaServicesLocalRepository): String {
        repo.dao.insertPurchaseDocument(LocalPurchaseDocument(
            purchase, org, site, id(), "Fournisseur", "A1", "F1", "received",
            5000L, 0L, 0L, 0L, 0L, 5000L, 0L, 0L, 5000L, 0L, null, "", actor, 1L, 1L
        ))
        return repo.openCashSession(org, site, "register", "Recette", 10000L, actor).id
    }

    private fun page(cursor: Long, event: String, session: String?, amount: Long = 1000L,
                     method: String = "cash", businessKey: String = key, serverId: String = canonical): JSONObject {
        val body = JSONObject().put("org_id", org).put("site_id", site).put("actor_member_id", actor)
            .put("purchase_id", purchase).put("cash_session_id", session).put("payment_method", method)
            .put("idempotency_key", businessKey).put("payment_id", businessKey).put("amount_xaf", amount)
            .put("server_result", JSONObject().put("payment_id", serverId))
        val change = JSONObject().put("cursor", cursor).put("event_id", event).put("source_device_id", source)
            .put("site_id", site).put("aggregate_type", "supplier_payment").put("aggregate_id", businessKey)
            .put("action_code", "supplier.payment.recorded").put("aggregate_version", 1L).put("payload", body)
        return JSONObject().put("device_id", peer).put("next_cursor", cursor).put("changes", JSONArray().put(change))
    }

    @Test fun peerReopenReplayConflictAndClosure() = runBlocking<Unit> {
        val file = "supplier-peer-" + id() + ".db"
        try {
            val event = id()
            val cash = disk(file) { repo ->
                val session = seed(repo)
                val initial = repo.dao.observePendingOutboxCount(org).first()
                assertEquals(1, repo.persistRemoteSyncPage(org, peer, page(1L, event, session)))
                assertEquals("applied", repo.dao.findRemoteChange(event)?.applicationStatus)
                assertEquals(1000L, repo.dao.sessionExpensesTotal(org, site, session))
                assertEquals(initial, repo.dao.observePendingOutboxCount(org).first())
                session
            }
            disk(file) { repo ->
                assertEquals(0, repo.persistRemoteSyncPage(org, peer, page(1L, event, cash)))
                val duplicate = id()
                repo.persistRemoteSyncPage(org, peer, page(2L, duplicate, cash))
                assertEquals("applied", repo.dao.findRemoteChange(duplicate)?.applicationStatus)
                val conflict = id()
                repo.persistRemoteSyncPage(org, peer, page(3L, conflict, cash, amount = 1100L))
                assertEquals("needs_review", repo.dao.findRemoteChange(conflict)?.applicationStatus)
                assertEquals(1000L, requireNotNull(repo.dao.findPurchaseDocument(purchase, org, site)).paidTotalXaf)
                assertEquals(1000L, repo.dao.sessionExpensesTotal(org, site, cash))
                assertEquals(0L, repo.closeCashSession(org, site, cash, 9000L, "", actor).varianceXaf)
            }
        } finally { context.deleteDatabase(file) }
    }

    @Test fun closedTillAcceptsAnExactReplayButDefersAnUnseenPayment() = runBlocking<Unit> {
        val file = "supplier-closed-" + id() + ".db"
        try {
            val session = disk(file) { repo ->
                val current = seed(repo)
                repo.persistRemoteSyncPage(org, peer, page(1L, id(), current))
                assertEquals(0L, repo.closeCashSession(org, site, current, 9000L, "", actor).varianceXaf)
                current
            }
            disk(file) { repo ->
                val replay = id()
                repo.persistRemoteSyncPage(org, peer, page(2L, replay, session))
                assertEquals("applied", repo.dao.findRemoteChange(replay)?.applicationStatus)
                val late = id()
                val freshKey = id()
                repo.persistRemoteSyncPage(org, peer, page(3L, late, session, businessKey = freshKey, serverId = id()))
                assertEquals("needs_review", repo.dao.findRemoteChange(late)?.applicationStatus)
                assertNull(repo.dao.findSupplierPaymentByKey(org, freshKey))
                assertEquals(1000L, requireNotNull(repo.dao.findPurchaseDocument(purchase, org, site)).paidTotalXaf)
                assertEquals(1000L, repo.dao.sessionExpensesTotal(org, site, session))
                val closed = requireNotNull(repo.dao.findCashSession(session, org, site))
                assertEquals("closed", closed.status)
                assertEquals(9000L, closed.countedCloseXaf)
                assertEquals(0L, closed.varianceXaf)
            }
        } finally { context.deleteDatabase(file) }
    }

    @Test fun bankAndForeignTillDoNotDebitCash() = runBlocking<Unit> {
        val file = "supplier-bank-" + id() + ".db"
        try {
            disk(file) { repo ->
                val session = seed(repo)
                val other = repo.openCashSession(org, id(), "other", "Autre caisse", 2000L, actor).id
                val foreign = id()
                repo.persistRemoteSyncPage(org, peer, page(1L, foreign, other))
                assertEquals("needs_review", repo.dao.findRemoteChange(foreign)?.applicationStatus)
                assertNull(repo.dao.findSupplierPaymentByKey(org, key))
                val bank = id()
                repo.persistRemoteSyncPage(org, peer, page(2L, bank, null, method = "bank", businessKey = id(), serverId = id()))
                assertEquals("applied", repo.dao.findRemoteChange(bank)?.applicationStatus)
                assertEquals(1000L, requireNotNull(repo.dao.findPurchaseDocument(purchase, org, site)).paidTotalXaf)
                assertEquals(0L, repo.dao.sessionExpensesTotal(org, site, session))
                assertEquals(0L, repo.closeCashSession(org, site, session, 10000L, "", actor).varianceXaf)
            }
        } finally { context.deleteDatabase(file) }
    }

    @Test fun localPaymentAndSeparateManualExpenseRemainDistinct() = runBlocking<Unit> {
        val file = "supplier-local-" + id() + ".db"
        try {
            disk(file) { repo ->
                val session = seed(repo)
                repeat(2) { repo.recordSupplierPayment(org, site, purchase, 1000L, "cash", session, "", key, actor) }
                assertEquals(1000L, repo.dao.sessionExpensesTotal(org, site, session))
                repo.addExpense(org, site, session, "supplier_payment", "Règlement fournisseur A1", 1000L, actor)
                assertEquals(2000L, repo.dao.sessionExpensesTotal(org, site, session))
                assertEquals(0L, repo.closeCashSession(org, site, session, 8000L, "", actor).varianceXaf)
            }
        } finally { context.deleteDatabase(file) }
    }
}
