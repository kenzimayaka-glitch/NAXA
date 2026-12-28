package cm.naxa.naxa360

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// A local decision model. No network, alarms, wall clock, transport or implicit authorization.
// The caller owns the verified identity, active policy and provider receipt verification.
internal data class AutoScope(val tenant: String, val site: String, val contact: String) {
    init { require(listOf(tenant, site, contact).all { it.isNotBlank() }) }
}
internal enum class AutoBranch { NEW_LEAD, UNANSWERED_QUOTE }
internal enum class AutoChannel { IN_APP, PUSH, EMAIL, SMS, WHATSAPP }
internal data class AutoTrigger(val scope: AutoScope, val branch: AutoBranch, val event: CalendarTrigger)
internal data class AutoKey(val scope: AutoScope, val code: String, val ordinal: Int,
                            val channel: AutoChannel, val version: Int)
internal enum class AutoPhase { PLANNED, RESERVED, ACCEPTED, CONFIRMED, CANCELLED, EXHAUSTED }
internal data class AutoJob(
    val key: AutoKey, val branch: AutoBranch, val due: Instant,
    val phase: AutoPhase = AutoPhase.PLANNED, val attempts: Int = 0,
    val reservation: Long = 0, val until: Instant? = null, val stop: CalendarStop = CalendarStop.NONE
)
internal data class AutoReceipt(val key: AutoKey, val receipt: String, val delivered: Boolean)
internal data class AutoTrace(val key: AutoKey, val phase: AutoPhase, val at: Instant, val stop: CalendarStop)

// One plan per contact and channel. Shared quotas are evaluated by calendarSchedule.
// Receiver callbacks are facts supplied by the caller, never a delivery guarantee.
internal class AutoQueue(
    private val scope: AutoScope, channel: AutoChannel, version: Int,
    calendar: CalendarDraft, triggers: List<AutoTrigger>, enabled: Set<AutoBranch>,
    private val maxAttempts: Int, private val lease: Duration, private val retryDelay: Duration
) {
    private val jobs = linkedMapOf<AutoKey, AutoJob>()
    private val receipts = mutableMapOf<String, AutoReceipt>()
    private val audit = mutableListOf<AutoTrace>()
    private val rules = calendar.copy(work = calendar.work.toSet(), triggers = emptyList())
    private val zone = ZoneId.of(rules.zone.trim())
    private val moment = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm", Locale.ROOT).withZone(zone)
    private val contacts = mutableListOf<Instant>()
    private var last: Instant? = null
    private val halts = mutableMapOf<String, Pair<Instant, CalendarStop>>()
    private fun parse(text: String) = java.time.LocalDateTime.parse(text.trim(), moment)
        .atZone(zone).withEarlierOffsetAtOverlap().toInstant()

    init {
        require(version > 0 && maxAttempts > 0 && !lease.isNegative && !lease.isZero)
        require(!retryDelay.isNegative && !retryDelay.isZero)
        require(triggers.all { it.scope == scope })
        val active = triggers.filter { it.branch in enabled }
        // Contact-wide withdrawal applies even to a disabled branch.
        val shared = triggers.map { it.event.stop }.filter { it.reason.contactWide } +
            listOfNotNull(rules.stop.takeIf { it.reason != CalendarStop.NONE })
        val firstStop = shared.minByOrNull { parse(it.at) } ?: rules.stop
        contacts += rules.previous.split(',').filter { it.isNotBlank() }.map(::parse).sorted()
        for (trigger in active) {
            val halt = (shared + trigger.event.stop).filter { it.reason != CalendarStop.NONE }
                .minByOrNull { parse(it.at) } ?: continue
            halts[trigger.event.code.trim().uppercase(Locale.ROOT)] = parse(halt.at) to halt.reason
        }
        val plan = rules.copy(triggers = active.map { it.event }, stop = firstStop)
        val branches = active.associateBy { it.event.code.trim().uppercase(Locale.ROOT) }
        if (active.isNotEmpty()) for (slot in calendarSchedule(plan)) {
            val key = AutoKey(scope, slot.code, slot.ordinal, channel, version)
            val phase = if (slot.scheduled) AutoPhase.PLANNED else AutoPhase.CANCELLED
            jobs[key] = AutoJob(key, branches.getValue(slot.code).branch, slot.adjusted.toInstant(),
                phase, stop = slot.stop)
        }
    }

    @Synchronized fun snapshot() = jobs.values.toList()
    @Synchronized fun history() = audit.toList()
    @Synchronized fun confirmedCount() = jobs.values.count { it.phase == AutoPhase.CONFIRMED }

    private fun clock(at: Instant) {
        require(last?.let { it <= at } != false)
        last = at
    }
    private fun put(job: AutoJob, at: Instant) {
        jobs[job.key] = job
        audit += AutoTrace(job.key, job.phase, at, job.stop)
    }
    private fun pending(job: AutoJob) = job.phase == AutoPhase.PLANNED || job.phase == AutoPhase.RESERVED

    @Synchronized fun stop(owner: AutoScope, at: Instant, reason: CalendarStop, code: String? = null) {
        require(owner == scope && reason != CalendarStop.NONE)
        clock(at)
        for (job in snapshot()) {
            if (pending(job) && (reason.contactWide || code == null || code == job.key.code)) {
                put(job.copy(phase = AutoPhase.CANCELLED, until = null, stop = reason), at)
            }
        }
    }

    // Re-evaluate quiet hours and rolling capacity after a delayed reservation or retry.
    private fun available(at: Instant): Instant {
        var earliest = at
        if (contacts.isNotEmpty()) {
            earliest = maxOf(earliest, contacts.last().plus(Duration.ofHours(rules.minimumHours.trim().toLong())))
            val limit = rules.cap.trim().toInt()
            if (contacts.size >= limit) earliest = maxOf(earliest,
                contacts[contacts.size - limit].plus(Duration.ofDays(rules.days.trim().toLong())))
        }
        val rounded = earliest.truncatedTo(java.time.temporal.ChronoUnit.MINUTES)
        val slot = calendarSchedule(rules.copy(sequence = "0", grace = "0", previous = "",
            triggers = listOf(CalendarTrigger("OPEN", moment.format(rounded))))).single()
        // Do not send during a delayed occurrence of an ambiguous civil minute.
        val local = earliest.atZone(zone)
        if (zone.rules.getValidOffsets(local.toLocalDateTime()).size > 1)
            return earliest.plus(Duration.ofHours(1))
        return maxOf(earliest, slot.adjusted.toInstant())
    }

    @Synchronized fun reserve(at: Instant): AutoJob? {
        clock(at)
        if (jobs.values.any { it.phase == AutoPhase.RESERVED && requireNotNull(it.until) > at }) return null
        val next = jobs.values.filter { pending(it) && it.due <= at }.minByOrNull { it.due } ?: return null
        val ready = available(at)
        if (ready > at) return null
        val ticket = next.copy(phase = AutoPhase.RESERVED, until = at.plus(lease),
            reservation = Math.incrementExact(next.reservation))
        put(ticket, at)
        return ticket
    }

    // Only a reservation still owned by the current worker can advance. A stale
    // callback must never advance the replacement lease.
    @Synchronized fun decide(ticket: AutoJob, at: Instant, activeVersion: Int,
                             reason: CalendarStop, accepted: Boolean): Boolean {
        require(ticket.key.scope == scope)
        clock(at)
        if (ticket.phase != AutoPhase.RESERVED || jobs[ticket.key] != ticket ||
            at >= requireNotNull(ticket.until)) return false
        val halt = halts[ticket.key.code]
        if (halt != null && at >= halt.first) {
            stop(scope, at, halt.second, ticket.key.code)
            return false
        }
        if (reason != CalendarStop.NONE || activeVersion != ticket.key.version) {
            if (activeVersion != ticket.key.version) stop(scope, at, CalendarStop.CANCELLED)
            else stop(scope, at, reason, ticket.key.code)
            return false
        }
        val ready = available(at)
        if (ready > at) {
            put(ticket.copy(phase = AutoPhase.PLANNED, due = ready, until = null), at)
            return false
        }
        val attempts = ticket.attempts + 1
        val phase = when {
            accepted -> AutoPhase.ACCEPTED
            attempts >= maxAttempts -> AutoPhase.EXHAUSTED
            else -> AutoPhase.PLANNED
        }
        if (accepted) contacts += at
        put(ticket.copy(phase = phase, attempts = attempts, until = null,
            due = if (phase == AutoPhase.PLANNED) at.plus(retryDelay) else ticket.due), at)
        return accepted
    }

    @Synchronized fun receipt(result: AutoReceipt, at: Instant): Boolean {
        require(result.key.scope == scope && result.receipt.isNotBlank())
        val job = requireNotNull(jobs[result.key])
        val previous = receipts[result.receipt]
        if (previous != null) {
            require(previous == result)
            return false
        }
        if (job.phase != AutoPhase.ACCEPTED) return false
        clock(at)
        receipts[result.receipt] = result
        // A provider failure after acceptance requires reconciliation. Never
        // schedule another send automatically when the outcome is uncertain.
        put(job.copy(phase = if (result.delivered) AutoPhase.CONFIRMED else AutoPhase.EXHAUSTED), at)
        return true
    }
}
