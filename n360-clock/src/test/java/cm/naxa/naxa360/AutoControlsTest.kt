package cm.naxa.naxa360

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class AutoControlsTest {
    private val a = AutoScope("A", "site", "contact")
    private val b = a.copy(tenant = "B")
    private val now = Instant.parse("2026-02-02T09:00:00Z")
    private val tomorrow = now.plus(Duration.ofDays(1))
    private val lead = AutoTrigger(a, AutoBranch.NEW_LEAD, CalendarTrigger("L", "2026-02-02 09:00"))
    private val quote = AutoTrigger(a, AutoBranch.UNANSWERED_QUOTE, CalendarTrigger("Q", "2026-02-02 09:00"))
    private val rule = CalendarDraft(zone = "UTC", unit = CalendarCadence.DAY, sequence = "0",
        consent = true, work = (1..7).toSet())
    private fun queue(settings: CalendarDraft = rule, events: List<AutoTrigger> = listOf(lead, quote),
                      branches: Set<AutoBranch> = AutoBranch.values().toSet(),
                      channel: AutoChannel = AutoChannel.EMAIL) =
        AutoQueue(a, channel, 3, settings, events, branches, 2, Duration.ofMinutes(5), Duration.ofMinutes(10))
    private fun rejected(block: () -> Unit) {
        assertThrows(IllegalArgumentException::class.java) { block() }
    }

    @Test fun AUTO01_branchSelectionLeaseRecoveryAndSingleAcceptance() {
        val plan = queue(branches = setOf(AutoBranch.UNANSWERED_QUOTE))
        val ticket = requireNotNull(plan.reserve(now))
        assertEquals(AutoBranch.UNANSWERED_QUOTE, ticket.branch)
        assertNull(plan.reserve(now.plusSeconds(299)))
        val again = requireNotNull(plan.reserve(now.plusSeconds(300)))
        assertEquals(ticket.key, again.key)
        assertFalse(plan.decide(ticket, now.plusSeconds(300), 3, CalendarStop.NONE, true))
        assertTrue(plan.decide(again, now.plusSeconds(300), 3, CalendarStop.NONE, true))
        assertNull(plan.reserve(tomorrow))
        assertEquals(1, plan.history().count { it.phase == AutoPhase.ACCEPTED })
    }

    @Test fun AUTO01_stableBranchOrderAndBoundedRetry() {
        val plan = queue(events = listOf(quote, lead))
        assertEquals(listOf("L", "Q"), plan.snapshot().map { it.key.code })
        val reservation = requireNotNull(plan.reserve(now))
        assertFalse(plan.decide(reservation, now, 3, CalendarStop.NONE, false))
        assertNull(plan.reserve(now.plusSeconds(599)))
        val next = requireNotNull(plan.reserve(now.plusSeconds(600)))
        assertFalse(plan.decide(next, now.plusSeconds(600), 3, CalendarStop.NONE, false))
        assertEquals(AutoPhase.EXHAUSTED, plan.snapshot().first().phase)
    }

    @Test fun AUTO02_contactWithdrawalCancelsPendingAndReservedAtSecondDeadline() {
        val plan = queue()
        assertEquals(listOf(now, tomorrow), plan.snapshot().map { it.due })
        val ticket = requireNotNull(plan.reserve(tomorrow))
        plan.stop(a, tomorrow, CalendarStop.WITHDRAWN, "Q")
        assertFalse(plan.decide(ticket, tomorrow, 3, CalendarStop.NONE, true))
        assertTrue(plan.snapshot().all { it.stop == CalendarStop.WITHDRAWN })
        assertNull(plan.reserve(tomorrow))
        assertEquals(0, plan.confirmedCount())
    }

    @Test fun AUTO02_objectReplyAndDelayedPermissionCheckStaySeparate() {
        val plan = queue()
        plan.stop(a, now, CalendarStop.REPLIED, "L")
        val ticket = requireNotNull(plan.reserve(tomorrow))
        assertEquals("Q", ticket.key.code)
        assertFalse(plan.decide(ticket, tomorrow, 3, CalendarStop.REFUSED, true))
        assertEquals(listOf(CalendarStop.REPLIED, CalendarStop.REFUSED), plan.snapshot().map { it.stop })
        val delayed = queue(rule.copy(stop = CalendarHalt(CalendarStop.ACCESS, "2026-02-02 10:00")))
        val later = now.plusSeconds(3600)
        assertFalse(delayed.decide(requireNotNull(delayed.reserve(later)), later, 3, CalendarStop.NONE, true))
    }

    private val january = LocalDate.of(2026, 1, 31)
    private val evidence = AutoEvidence(a, "visit", january, ContactEvidence.VISIT, true)
    private val calendar = FollowRule(3, true, 60, 3, 5)
    private fun cycle(day: LocalDate, policy: FollowRule = calendar, facts: List<AutoEvidence> = emptyList(),
                      pauses: List<AutoPause> = emptyList(), allowed: Boolean = false) =
        autoCycle(a, policy, day, evidence, facts, pauses, 4, AutoChannel.EMAIL) { _, _ -> allowed }

    @Test fun AUTO03_calendarMonthsAreNotNinetyDaysAndSeasonalPauseShiftsThresholds() {
        val april = LocalDate.of(2026, 4, 30)
        assertEquals(Health.DORMANT, cycle(april).status)
        assertEquals(Health.AT_RISK, cycle(april, FollowRule(4, false, 60, 90, 150)).status)
        val pause = AutoPause(january.plusDays(20), january.plusDays(30))
        assertEquals(Health.AT_RISK, cycle(april, pauses = listOf(pause)).status)
        assertEquals(Health.DORMANT, cycle(april.plusDays(10), pauses = listOf(pause)).status)
        rejected { cycle(april, pauses = listOf(pause, pause)) }
    }

    @Test fun AUTO03_onlyConfirmedActivityCanCloseTheEpisode() {
        val day = january.plusMonths(6)
        val reply = AutoEvidence(a, "reply", day, ContactEvidence.REPLY, false)
        assertEquals(Health.INACTIVE, cycle(day, facts = listOf(reply)).status)
        assertEquals(Health.ACTIVE, cycle(day, facts = listOf(reply.copy(confirmed = true))).status)
        rejected { cycle(day, facts = listOf(reply.copy(scope = b))) }
        val unknown = autoCycle(a, calendar, day, null, emptyList(), emptyList(), 4, null) { _, _ -> false }
        assertEquals(Health.UNKNOWN, unknown.status)
    }

    @Test fun AUTO04_internalOwnersAndDeadlinesSurviveMarketingRefusal() {
        val timeline = cycle(january.plusMonths(5)).milestones
        assertEquals(listOf(Health.AT_RISK, Health.DORMANT, Health.INACTIVE), timeline.map { it.status })
        assertEquals(setOf(AutoAudience.OWNER), timeline.first().recipients)
        assertEquals(setOf(AutoAudience.OWNER, AutoAudience.SUPERVISOR), timeline[1].recipients)
        assertEquals(LocalDate.of(2026, 5, 4), timeline[1].due)
        assertEquals(setOf(AutoAudience.MANAGER), timeline.last().recipients)
        assertTrue(timeline.all { it.channel == null })
    }

    @Test fun AUTO04_authorizedChannelEndsOnVerifiedRenewal() {
        val day = january.plusMonths(4)
        assertEquals(AutoChannel.EMAIL, cycle(day, allowed = true).milestones.last().channel)
        val renewal = AutoEvidence(a, "renewed", day, ContactEvidence.RENEWAL, true)
        val closed = cycle(day.plusMonths(2), facts = listOf(renewal, renewal), allowed = true)
        assertEquals(renewal, closed.closure)
        assertTrue(closed.milestones.none { it.channel != null || it.status == Health.INACTIVE })
    }

    @Test fun AUTO05_quietHoursQuotaAndDuplicateDeliveryReceipt() {
        val late = lead.copy(event = CalendarTrigger("L", "2026-02-01 22:00"))
        val plan = queue(rule.copy(cap = "1", days = "2"), listOf(late, quote))
        val opening = now.minusSeconds(3600)
        assertNull(plan.reserve(opening.minusSeconds(1)))
        val ticket = requireNotNull(plan.reserve(opening))
        assertTrue(plan.decide(ticket, opening, 3, CalendarStop.NONE, true))
        assertEquals(0, plan.confirmedCount())
        val receipt = AutoReceipt(ticket.key, "provider-receipt", true)
        assertTrue(plan.receipt(receipt, now))
        assertFalse(plan.receipt(receipt, now))
        assertEquals(1, plan.confirmedCount())
        assertNull(plan.reserve(tomorrow))
        assertEquals("Q", plan.reserve(opening.plus(Duration.ofDays(2)))?.key?.code)
    }

    @Test fun AUTO05_allChannelsDenyMissingConsentAndLateNightExecution() {
        for (channel in AutoChannel.values()) {
            val denied = queue(rule.copy(consent = false), channel = channel)
            assertNull(denied.reserve(tomorrow))
            val delayed = queue(channel = channel)
            assertNull(delayed.reserve(now.plusSeconds(12 * 3600)))
            assertNotNull(delayed.reserve(tomorrow))
        }
    }

    private val incidents = AutoIncidentType.values().map {
        AutoIncident(a, it.name, it, now, tomorrow)
    }
    private val routes = AutoIncidentType.values().associateWith { AutoRoute(it.name, "supervisor") }

    @Test fun AUTO06_threeRoutesStopEscalationAfterAcknowledgment() {
        val plan = AutoAlerts(a, routes) { _, _ -> true }
        for (incident in incidents) {
            plan.register(incident)
            assertEquals(setOf(incident.kind.name), plan.recipients(incident, now))
            plan.acknowledge(incident, incident.kind.name, now)
            plan.register(incident)
            assertTrue(plan.recipients(incident, tomorrow).isEmpty())
        }
    }

    @Test fun AUTO06_revocationAndOrganizationIsolationAtEscalation() {
        val plan = AutoAlerts(a, routes) { event, actor -> actor == "supervisor" && event.kind != AutoIncidentType.KYC }
        incidents.forEach(plan::register)
        val kyc = incidents.first { it.kind == AutoIncidentType.KYC }
        val crm = incidents.first { it.kind == AutoIncidentType.CRM }
        assertTrue(plan.recipients(kyc, tomorrow).isEmpty())
        assertEquals(setOf("supervisor"), plan.recipients(crm, tomorrow))
        rejected { plan.acknowledge(kyc, "supervisor", tomorrow) }
        rejected { plan.register(crm.copy(scope = b)) }
    }

    private val weights = mapOf(AutoFactor.USAGE to 30, AutoFactor.SUPPORT to 20,
        AutoFactor.PAYMENT to 25, AutoFactor.SATISFACTION to 25)
    private val measures = weights.keys.map {
        AutoMeasure(a, it, it.name, now, if (it == AutoFactor.PAYMENT) 0 else 80)
    }

    @Test fun AUTO07_knownZeroAndMissingMeasureHaveDifferentCoverage() {
        val full = autoScore(a, now, weights, measures)
        assertEquals("60.00", full.value?.toPlainString())
        assertEquals(100, full.coverage)
        val partial = autoScore(a, now, weights, measures.filterNot { it.factor == AutoFactor.PAYMENT })
        assertEquals("80.00", partial.value?.toPlainString())
        assertEquals(75, partial.coverage)
        assertEquals(setOf(AutoFactor.PAYMENT), partial.missing)
        assertNull(autoScore(a, now, weights, emptyList()).value)
    }

    @Test fun AUTO07_ambiguousReadingsAndForeignDataRefused() {
        val first = measures.first()
        rejected { autoScore(a, now, weights, measures + first.copy(normalized = 1)) }
        rejected { autoScore(a, now, weights, measures + first.copy(scope = b)) }
        rejected { autoScore(a, now, weights - AutoFactor.USAGE, measures) }
        val future = first.copy(observed = tomorrow, normalized = 0)
        assertEquals("60.00", autoScore(a, now, weights, measures + future).value?.toPlainString())
    }

    @Test fun AUTO08_retryReceiptReplayAndRollbackAreScoped() {
        val plan = queue()
        val one = requireNotNull(plan.reserve(now))
        assertFalse(plan.decide(one, now, 3, CalendarStop.NONE, false))
        val next = now.plusSeconds(600)
        val retry = requireNotNull(plan.reserve(next))
        assertTrue(plan.decide(retry, next, 3, CalendarStop.NONE, true))
        val receipt = AutoReceipt(retry.key, "verified", true)
        assertTrue(plan.receipt(receipt, next))
        val due = tomorrow.plusSeconds(600)
        val stale = requireNotNull(plan.reserve(due))
        assertFalse(plan.decide(stale, due, 2, CalendarStop.NONE, true))
        assertFalse(plan.receipt(receipt, due))
        assertEquals(1, plan.confirmedCount())
        assertEquals(AutoPhase.CANCELLED, plan.snapshot().last().phase)
        assertTrue(plan.history().all { it.key.scope == a && it.key.version == 3 })
        rejected { plan.receipt(receipt.copy(key = retry.key.copy(scope = b)), due) }
        rejected { plan.receipt(receipt.copy(delivered = false), due) }
    }

    @Test fun AUTO08_uncertainProviderOutcomeNeverAutomaticallyResends() {
        val plan = queue(events = listOf(lead))
        val ticket = requireNotNull(plan.reserve(now))
        assertTrue(plan.decide(ticket, now, 3, CalendarStop.NONE, true))
        assertTrue(plan.receipt(AutoReceipt(ticket.key, "failure", false), tomorrow))
        assertNull(plan.reserve(tomorrow))
        assertEquals(0, plan.confirmedCount())
        assertEquals(AutoPhase.EXHAUSTED, plan.snapshot().single().phase)
        rejected { queue(events = listOf(lead.copy(scope = b))) }
    }
}
