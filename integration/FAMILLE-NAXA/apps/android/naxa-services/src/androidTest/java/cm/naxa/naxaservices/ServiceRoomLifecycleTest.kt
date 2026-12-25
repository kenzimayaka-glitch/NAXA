package cm.naxa.naxaservices

import android.content.Context
import android.util.Log
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cm.naxa.naxaservices.data.*
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

/** Real repository + file-backed Android Room. Synthetic accounts. No hosted session or remote delivery. */
@RunWith(AndroidJUnit4::class)
class ServiceRoomLifecycleTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val file = "duo-${UUID.randomUUID()}.db"
    private fun open() = Room.databaseBuilder(context, NsServicesDatabase::class.java, file).build()
    private var db = open()
    private val org = UUID.randomUUID().toString()
    private val member = UUID.randomUUID().toString()
    private val device = UUID.randomUUID().toString()
    private val site = UUID.randomUUID().toString()
    private fun repository(id: String = org) = NaxaServicesLocalRepository(db, LocalQueueOwner(id, member, device))
    private fun restart() { db.close(); db = open() }

    @After fun cleanup() { db.close(); context.deleteDatabase(file) }

    private suspend fun rejected(action: suspend () -> Unit) {
        val error = runCatching { action() }.exceptionOrNull()
        check(error is IllegalArgumentException) { "Expected a business rejection, received $error" }
    }

    private suspend fun onlyOne(action: suspend () -> Unit) = coroutineScope {
        val start = CompletableDeferred<Unit>()
        val jobs = List(2) {
            async(Dispatchers.IO) {
                start.await()
                try { action(); true } catch (_: IllegalArgumentException) { false }
            }
        }
        start.complete(Unit)
        check(jobs.awaitAll().count { it } == 1)
    }

    @Test fun sameDueDateAndBalanceAreRequiredForEveryChargeConfirmation() = runBlocking<Unit> {
        val repo = repository()
        val due = System.currentTimeMillis() + 86_400_000L
        val charge = repo.saveRecurringCharge(org, site, null, "Loyer", "Locaux", 15000, "monthly", due, 3, member)
        rejected {
            repo.saveRecurringCharge(org, "other", charge.id, "Loyer", "Locaux", 15000, "monthly", due, 3, member)
        }
        check(repo.dao.observeRecurringCharges(org, "other").first().isEmpty())
        onlyOne { repo.recordRecurringChargePayment(org, site, charge.id, 5000, member, due, 15000) }
        rejected { repo.recordRecurringChargePayment(org, site, charge.id, 10001, member, due, 10000) }
        onlyOne { repo.recordRecurringChargePayment(org, site, charge.id, 10000, member, due, 10000) }
        restart()
        val dao = repository().dao
        val next = requireNotNull(dao.findRecurringCharge(charge.id, org, site)).nextDueAtMillis
        check(next > due && dao.sumChargePaymentsForCycle(charge.id, next) == 0L)
        check(dao.sumChargePaymentsForCycle(charge.id, due) == 15000L)
        check(dao.countOutboxActions(org, "recurring_charge", charge.id, listOf("recurring_charge.payment_recorded")) == 2)
        Log.i("DuoAndroid", "Charges: partial 5000 + 10000, no duplicate on either cycle, cross-site edit rejected")
    }

    @Test fun cashStockDepositAndExpensePersistWithOneClosingEvent() = runBlocking<Unit> {
        val repo = repository()
        val till = repo.openCashSession(org, site, "T1", "Caisse", 5000, member)
        val item = repo.createInventoryItem(org, site, "A1", "Savon", "kg", 0.5)
        repo.recordInventoryMovement(org, site, item.id, "in", 3.5, "Livraison", member)
        repo.recordInventoryMovement(org, site, item.id, "loss", 0.5, "Perte", member)
        rejected { repo.recordInventoryMovement(org, "foreign", item.id, "in", 2.0, "Interdit", member) }
        val (sale, queued) = repo.recordSale(org, site, till.id, "Savon", 2000, "cash", member, item.id, 2.0)
        rejected { repo.recordSale(org, site, till.id, "Survente", 1001, "cash", member, item.id, 1.001) }
        repo.createPressingOrder(org, site, null, "Client", "", "Tissu", 2500, 1000,
            System.currentTimeMillis() + 3600000L, member, "cash", till.id)
        repo.addExpense(org, site, till.id, "Livraison", "Transport", 500, member)
        rejected { repo.closeCashSession(org, site, till.id, 7499, "", member) }
        onlyOne { repo.closeCashSession(org, site, till.id, 7500, "", member) }
        rejected { repo.recordSale(org, site, till.id, "Après clôture", 1000, "cash", member, item.id, 1.0) }
        val before = repo.dao.loadOwnedRetryableOutboxEvents(org, member, device).map { it.eventId }
        check(queued.eventId in before)
        restart()
        val dao = repository().dao
        check(dao.findInventoryItem(item.id, org, site)?.quantity == 1.0)
        check(dao.findSale(org, site, sale.id)?.totalXaf == 2000L)
        val closed = requireNotNull(dao.findCashSession(till.id, org, site))
        check(closed.status == "closed" && closed.varianceXaf == 0L)
        check(dao.countOutboxActions(org, "cash_session", till.id, listOf("cash_session.closed")) == 1)
        check(dao.loadOwnedRetryableOutboxEvents(org, member, device).map { it.eventId } == before)
        check(dao.loadOwnedRetryableOutboxEvents(org, member, "other").isEmpty())
        check(dao.loadOwnedRetryableOutboxEvents(org, "other", device).isEmpty())
        Log.i("DuoAndroid", "Cash: 5000 + 2000 + 1000 - 500 = 7500; one close, 1 kg left, queue isolated after reopen")
    }

    @Test fun conflictingAppointmentsAndStaleHandoverAreRejected() = runBlocking<Unit> {
        val repo = repository()
        val slot = System.currentTimeMillis() + 86400000L
        onlyOne { repo.createAppointment(org, site, null, "Client", "Coupe", member, slot, slot + 600000, 0L, member) }
        val appt = repo.dao.observeAppointments(org, site).first().single()
        repo.transitionAppointmentStatus(org, site, appt.id, "confirmed", "Confirmé", member)
        restart()
        val reopened = repository()
        rejected { reopened.transitionAppointmentStatus(org, "other", appt.id, "completed", "Terminé", member) }
        onlyOne { reopened.transitionAppointmentStatus(org, site, appt.id, "completed", "Terminé", member) }
        check(reopened.dao.findAppointment(org, site, appt.id)?.status == "completed")
        check(reopened.dao.countOutboxActions(org, "appointment", appt.id, listOf("appointment.status_changed")) == 2)
        Log.i("DuoAndroid", "Agenda: one booking, conflict rejected and one completion after reopening")
    }

    @Test fun workflowsInThreeLocalConfigurationsFromIntakeToHandover() = runBlocking<Unit> {
        val standard = "approved in_progress quality_check ready delivered closed"
        val routes = linkedMapOf(
            "pressing" to "in_progress ready picked_up",
            "coiffure" to standard, "beaute" to standard, "autre" to standard,
            "couture" to "measurement quote_pending waiting_customer approved in_progress quality_check fitting ready delivered closed",
            "parfumerie" to "quote_pending waiting_customer $standard",
            "reparation" to "diagnostic awaiting_approval $standard",
            "garage" to "diagnostic quote_pending awaiting_approval $standard",
            "menuiserie" to "diagnostic quote_pending approved fabrication quality_check installation ready delivered closed",
            "nettoyage" to "approved planning on_site in_progress quality_check ready delivered closed",
            "domicile" to "quote_pending approved planning on_site in_progress quality_check ready delivered closed",
            "impression" to "proof_ready approved production quality_check ready delivered closed",
            "photo_evenementiel" to "planning shooting post_production quality_check ready delivered closed"
        )
        check(routes.keys == ActivityWorkflows.profiles.toSet() && routes.size == 13)
        for (mode in listOf("solo", "single_site_multi_workstation", "multi_site_network")) {
            for ((profile, route) in routes) {
                val id = UUID.randomUUID().toString()
                val repo = repository(id)
                repo.saveOrganizationProfile(id, "Atelier", mode)
                val primary = repo.createLocalSite(id, "A", "Atelier A", "", "").id
                val target = if (mode == "multi_site_network") repo.createLocalSite(id, "B", "Atelier B", "", "").id else primary
                val station = if (mode == "solo") null else {
                    repo.createLocalWorkstation(id, primary, "01", "Accueil", "reception", 1, false)
                    repo.createLocalWorkstation(id, target, "02", "Atelier", "other", 1, false).id
                }
                val stages = route.split(" ")
                val workflow = ActivityWorkflows.get(profile)
                val type = if (workflow.recordType == "retail") "work_order" else workflow.recordType
                val record = if (profile == "pressing") {
                    var order = repo.createPressingOrder(id, target, station, "Client", "", "Deux chemises",
                        4000L, 0L, System.currentTimeMillis() + 86400000L, member)
                    for (next in stages) {
                        repo.advancePressingOrder(order, member, "Étape validée")
                        rejected { repo.advancePressingOrder(order, member, "Ancienne fiche") }
                        order = requireNotNull(repo.dao.findPressingOrder(order.id, id, target))
                        check(order.status == next)
                    }
                    order.id
                } else {
                    val fields = workflow.fields.associate { field ->
                        field.key to when (field.kind) {
                            ActivityFieldKind.DATE -> "2027-01-10"
                            ActivityFieldKind.NUMBER -> "2"
                            ActivityFieldKind.SELECT -> field.options.first().value
                            else -> "Test atelier"
                        }
                    }
                    check(ActivityWorkflows.validate(profile, fields).isEmpty()) { "Invalid fields for $profile" }
                    val meta = JSONObject().put("activity_profile", profile).put("workflow_version", 2)
                        .put("journey", workflow.journey).put("fields", JSONObject(fields))
                    val entry = repo.createManagementRecord(id, target, type, "REF-$profile", "Commande", "Client",
                        4000, 0, null, "received", meta.toString(), member, station)
                    rejected { repo.transitionManagementRecord(id, target, entry.id, "closed", "Prématuré", member) }
                    for (next in stages) {
                        check(repo.transitionManagementRecord(id, target, entry.id, next, "Étape validée", member).status == next)
                    }
                    rejected { repo.transitionManagementRecord(id, target, entry.id, "closed", "Doublon", member) }
                    entry.id
                }
                val otherSite = if (target == primary) "absent" else primary
                restart()
                val dao = repository(id).dao
                check(dao.observeOrganizationProfile(id).first()?.businessMode == mode)
                if (profile == "pressing") {
                    check(dao.findPressingOrder(record, id, target)?.status == "picked_up")
                    check(dao.findPressingOrder(record, id, otherSite) == null)
                } else {
                    check(dao.findManagementRecord(id, target, record)?.status == "closed")
                    check(dao.findManagementRecord(id, otherSite, record) == null)
                }
                val events = dao.loadOwnedRetryableOutboxEvents(id, member, device).filter { it.aggregateId == record }
                check(events.size == stages.size + 1 && events.first().actionCode == "$type.created")
                events.drop(1).forEachIndexed { n, event ->
                    val data = JSONObject(event.payloadJson)
                    check(data.getString("to_status") == stages[n] && data.getInt("expected_version") == n + 1)
                }
                Log.i("DuoAndroid", "ROOM_PASS $profile $mode → ${stages.last()} events=${events.size}")
            }
        }
    }
}
