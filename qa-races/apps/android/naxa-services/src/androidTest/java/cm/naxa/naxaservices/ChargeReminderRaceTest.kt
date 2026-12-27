package cm.naxa.naxaservices

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import cm.naxa.naxaservices.auth.AuthAccount
import cm.naxa.naxaservices.auth.AuthSession
import cm.naxa.naxaservices.auth.SessionVault
import cm.naxa.naxaservices.data.LocalChargePayment
import cm.naxa.naxaservices.data.LocalRecurringCharge
import cm.naxa.naxaservices.data.NaxaServicesLocalRepository
import cm.naxa.naxaservices.data.NsServicesDatabase
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ChargeReminderRaceTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val now = System.currentTimeMillis()
    private val org = UUID.randomUUID().toString()
    private val site = UUID.randomUUID().toString()
    private val member = UUID.randomUUID().toString()
    private fun scenario(block: suspend (NaxaServicesLocalRepository, LocalRecurringCharge) -> Unit) = runBlocking<Unit> {
        val db = Room.inMemoryDatabaseBuilder(context, NsServicesDatabase::class.java).build()
        try {
            val repo = NaxaServicesLocalRepository(db)
            val charge = repo.saveRecurringCharge(org, site, null, "QA", "Rent", 500, "monthly", now, 2, member)
            block(repo, charge)
        } finally {
            db.close()
        }
    }

    @Test fun staleReminderCannotUndoPaymentOrPostTwice() = scenario { repo, charge ->
        var posts = 0
        assertTrue(runCatching { repo.dispatchChargeReminder(charge, now) { error("permission lost") } }.isFailure)
        assertNull(repo.dao.findRecurringCharge(charge.id, org, site)?.lastReminderAtMillis)
        assertTrue(repo.dispatchChargeReminder(charge, now) { posts++ })
        assertFalse(repo.dispatchChargeReminder(charge, now) { posts++ })
        assertEquals(charge.updatedAtMillis, requireNotNull(repo.dao.findRecurringCharge(charge.id, org, site)).updatedAtMillis)
        repo.recordRecurringChargePayment(org, site, charge.id, 500, member, now, 0, 500)
        assertFalse(repo.dispatchChargeReminder(charge, now) { posts++ })
        assertEquals(1, posts)
        val next = requireNotNull(repo.dao.findRecurringCharge(charge.id, org, site))
        assertTrue(next.nextDueAtMillis > now)
        assertNull(next.lastReminderAtMillis)
        assertTrue(runCatching {
            repo.recordRecurringChargePayment(org, site, charge.id, 500, member, now, 0, 500)
        }.isFailure)
        assertEquals(0L, repo.dao.sumChargePaymentsForCycle(charge.id, next.nextDueAtMillis))
    }

    @Test fun deactivationAndSiteChangeCannotBeOverwrittenByAStaleForm() = scenario { repo, charge ->
        val other = UUID.randomUUID().toString()
        assertTrue(runCatching {
            repo.saveRecurringCharge(org, other, charge.id, "QA", "Rent", 500, "monthly", now, 3, member)
        }.isFailure)
        assertTrue(repo.dao.observeChargeCycles(org, other).first().isEmpty())
        assertTrue(repo.deactivateRecurringCharge(org, site, charge.id, member))
        assertFalse(repo.dispatchChargeReminder(charge, now) { error("must not post") })
        assertTrue(runCatching {
            repo.saveRecurringCharge(org, site, charge.id, "QA", "Rent", 500, "monthly", now, 3, member)
        }.isFailure)
        assertFalse(requireNotNull(repo.dao.findRecurringCharge(charge.id, org, site)).active)
    }

    @Test fun partialPaymentCannotBeDuplicatedOrLeftInAnOrphanedCycle() = scenario { repo, charge ->
        repo.recordRecurringChargePayment(org, site, charge.id, 100, member, now, 0, 500)
        assertTrue(runCatching {
            repo.recordRecurringChargePayment(org, site, charge.id, 100, member, now, 0, 500)
        }.isFailure)
        assertTrue(runCatching {
            repo.saveRecurringCharge(org, site, charge.id, "QA", "Rent", 500, "monthly", now + 1, 2, member)
        }.isFailure)
        assertTrue(runCatching {
            repo.saveRecurringCharge(org, site, charge.id, "QA", "Rent", 90, "monthly", now, 2, member)
        }.isFailure)
        repo.saveRecurringCharge(org, site, charge.id, "Edited", "Rent", 500, "monthly", now, 1, member)
        assertEquals(100L, repo.dao.observeChargeCycles(org, site).first().single().paidInCycle)
    }

    @Test fun balanceIncludesPaymentsOutsideTheHistoryWindow() = scenario { repo, charge ->
        repeat(201) {
            repo.dao.insertChargePayment(LocalChargePayment(UUID.randomUUID().toString(),
                org, site, charge.id, now, now + it, 1, member))
        }
        assertEquals(200, repo.dao.observeChargePayments(org, site).first().size)
        assertEquals(201L, repo.dao.observeChargeCycles(org, site).first().single().paidInCycle)
    }

    @Test fun revokedSiteAndRoleLoseReminderAccessOnRefresh() {
        val suffix = "-reminder-" + UUID.randomUUID()
        val isolated = object : ContextWrapper(context) {
            override fun getSharedPreferences(name: String, mode: Int): SharedPreferences =
                context.getSharedPreferences(name + suffix, mode)
        }
        val vault = SessionVault(isolated)
        val owner = AuthAccount(member, "QA", "promoter", org, "Org", "solo", "fr", listOf(site), emptyList())
        val original = AuthSession("access", "refresh", 600, false, owner, "device")
        try {
            vault.save(original)
            val binding = requireNotNull(vault.binding())
            assertTrue(vault.permitsChargeReminder(binding, org, site))
            assertFalse(vault.permitsChargeReminder(binding, "other", site))
            vault.save(original.copy(account = owner.copy(activeSiteIds = listOf("other"))))
            assertFalse(vault.permitsChargeReminder(binding, org, site))
            vault.save(original.copy(account = owner.copy(roleCode = "cashier")))
            assertFalse(vault.permitsChargeReminder(binding, org, site))
            vault.save(original.copy(requirePasswordChange = true))
            assertFalse(vault.permitsChargeReminder(binding, org, site))
        } finally {
            vault.clear()
        }
    }
}
