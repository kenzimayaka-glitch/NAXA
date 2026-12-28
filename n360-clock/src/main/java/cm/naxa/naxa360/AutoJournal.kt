package cm.naxa.naxa360

import android.content.Context
import android.util.AtomicFile
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.time.Duration
import java.time.Instant
import java.util.UUID

internal data class AutoReservation(val planId: UUID, val job: AutoJob)

internal class AutoPlan(
    val id: UUID, val actor: String, val scope: AutoScope, val channel: AutoChannel, val version: Int,
    calendar: CalendarDraft, triggers: List<AutoTrigger>, enabled: Set<AutoBranch>,
    private val attempts: Int, private val lease: Duration, private val retry: Duration
) {
    private val rules = calendar.copy(work = calendar.work.toSortedSet(), triggers = emptyList())
    private val items = triggers.toList()
    private val branches = enabled.toSet()
    init {
        require(actor.isNotBlank() && items.size in 1..5 && items.all { it.scope == scope })
    }
    private fun fingerprint(vararg fields: String): String {
        val buffer = ByteArrayOutputStream()
        DataOutputStream(buffer).use { out -> fields.forEach { out.writeUTF(it) } }
        return bookHash(buffer.toByteArray())
    }
    val label = "auto.v1." + fingerprint(id.toString(), actor, scope.tenant, scope.site, scope.contact, channel.name)
    private fun trigger(item: AutoTrigger) = fingerprint(item.branch.name, item.event.code, item.event.start,
        item.event.stop.reason.name, item.event.stop.at)
    val digest = fingerprint(label, version.toString(), attempts.toString(), lease.toString(), retry.toString(),
        rules.zone, rules.start, rules.end, rules.work.joinToString(","), rules.holidays, rules.leave,
        rules.unit.name, rules.sequence, rules.grace, rules.minimumHours, rules.cap, rules.days, rules.previous,
        rules.consent.toString(), rules.stop.reason.name, rules.stop.at,
        branches.map { it.name }.sorted().joinToString(","), items.joinToString(",") { trigger(it) })

    fun fresh() = AutoQueue(scope, channel, version, rules, items, branches, attempts, lease, retry)
}

// A single-process, bounded local event log. The host restores the exact original plan,
// including its UUID. Reopening never creates a missing file. An I/O or policy mismatch
// is an error, never permission to recreate the queue or send anything.
internal class AutoJournal(
    context: Context, private val plan: AutoPlan,
    private val authorized: (AutoPlan) -> Boolean,
    private val consent: (AutoPlan) -> Boolean
) {
    private enum class Action { RESERVE, ACCEPT, RETRY, STOP, CONFIRM, FAIL }
    private data class Record(val action: Action, val at: Instant, val code: String = "",
                              val ordinal: Int = 0, val reservation: Long = 0, val value: String = "")
    private val file = AtomicFile(File(context.noBackupFilesDir, plan.label + ".bin"))
    private companion object {
        val guard = Any()
        const val MAX_EVENTS = 2048
    }

    private fun write(records: List<Record>) {
        check(records.size <= MAX_EVENTS)
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            out.writeUTF(plan.digest)
            out.writeInt(records.size)
            for (record in records) {
                out.writeUTF(record.action.name)
                out.writeUTF(record.at.toString())
                out.writeUTF(record.code)
                out.writeInt(record.ordinal)
                out.writeLong(record.reservation)
                out.writeUTF(record.value)
            }
        }
        val sealed = BookVault.seal(plan.label, bytes.toByteArray())
        check(authorized(plan))
        BookVault.replace(file, sealed)
    }

    private fun read(): List<Record> {
        check(authorized(plan))
        val bytes = file.openRead().use {
            require(it.channel.size() in 29L..4194304L)
            it.readBytes()
        }
        val data = BookVault.unseal(plan.label, bytes)
        return DataInputStream(data.inputStream()).use { input ->
            require(input.readUTF() == plan.digest)
            val size = input.readInt()
            require(size in 0..MAX_EVENTS)
            val records = List(size) {
                Record(Action.valueOf(input.readUTF()), Instant.parse(input.readUTF()), input.readUTF(),
                    input.readInt(), input.readLong(), input.readUTF())
            }
            require(input.read() == -1)
            records
        }
    }

    private fun restore(records: List<Record>): AutoQueue {
        val queue = plan.fresh()
        for (step in records) {
            val key = AutoKey(plan.scope, step.code, step.ordinal, plan.channel, plan.version)
            when (step.action) {
                Action.RESERVE -> {
                    val ticket = checkNotNull(queue.reserve(step.at))
                    check(ticket.key == key && ticket.reservation == step.reservation)
                }
                Action.RETRY, Action.ACCEPT -> {
                    val ticket = queue.snapshot().single { it.key == key }
                    check(ticket.phase == AutoPhase.RESERVED && ticket.reservation == step.reservation)
                    val result = queue.decide(ticket, step.at, plan.version, CalendarStop.NONE,
                        step.action == Action.ACCEPT)
                    check(result == (step.value == "accepted"))
                }
                Action.STOP -> queue.stop(plan.scope, step.at, CalendarStop.valueOf(step.value))
                Action.CONFIRM, Action.FAIL -> check(queue.receipt(
                    AutoReceipt(key, step.value, step.action == Action.CONFIRM), step.at))
            }
        }
        check(authorized(plan))
        return queue
    }

    fun create() = synchronized(guard) {
        check(authorized(plan))
        check(!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists())
        plan.fresh()
        check(consent(plan))
        write(emptyList())
    }

    fun snapshot(): List<AutoJob> = synchronized(guard) { restore(read()).snapshot() }

    private fun cancel(records: List<Record>, at: Instant, reason: CalendarStop) {
        require(reason != CalendarStop.NONE)
        if (records.any { it.action == Action.STOP }) return
        val stop = Record(Action.STOP, maxOf(at, records.lastOrNull()?.at ?: at), value = reason.name)
        write(records + stop)
    }

    fun withdraw(at: Instant) = synchronized(guard) {
        cancel(read(), at, CalendarStop.WITHDRAWN)
    }

    private fun blocked(records: List<Record>, at: Instant, version: Int): Boolean {
        if (records.any { it.action == Action.STOP }) return true
        if (plan.version != version || !consent(plan)) {
            cancel(records, at, if (plan.version != version) CalendarStop.CANCELLED else CalendarStop.WITHDRAWN)
            return true
        }
        return false
    }

    fun reserve(at: Instant, activeVersion: Int): AutoReservation? = synchronized(guard) {
        val records = read()
        if (blocked(records, at, activeVersion)) return@synchronized null
        // Keep room for a stop event even when a policy has exhausted its retry budget.
        check(records.size < MAX_EVENTS - 2)
        val ticket = restore(records).reserve(at) ?: return@synchronized null
        if (blocked(records, at, activeVersion)) return@synchronized null
        write(records + Record(Action.RESERVE, at, ticket.key.code, ticket.key.ordinal, ticket.reservation))
        AutoReservation(plan.id, ticket)
    }

    // Local disposition only. No delivery is inferred from an acceptance.
    fun decide(reservation: AutoReservation, at: Instant, activeVersion: Int, accepted: Boolean): Boolean = synchronized(guard) {
        require(reservation.planId == plan.id)
        val ticket = reservation.job
        require(ticket.key.scope == plan.scope && ticket.key.channel == plan.channel && ticket.key.version == plan.version)
        val records = read()
        if (blocked(records, at, activeVersion)) return@synchronized false
        val queue = restore(records)
        if (ticket.phase != AutoPhase.RESERVED || ticket !in queue.snapshot() ||
            at >= requireNotNull(ticket.until)) return@synchronized false
        check(records.size < MAX_EVENTS - 1)
        val result = queue.decide(ticket, at, activeVersion, CalendarStop.NONE, accepted)
        if (blocked(records, at, activeVersion)) return@synchronized false
        val action = if (accepted) Action.ACCEPT else Action.RETRY
        write(records + Record(action, at, ticket.key.code, ticket.key.ordinal, ticket.reservation,
            if (result) "accepted" else "pending"))
        result
    }

    // Only verified receipts belong here. A late confirmation for a previously
    // accepted job can be recorded after withdrawal, but cannot re-enable dispatch.
    fun receipt(planId: UUID, result: AutoReceipt, at: Instant): Boolean = synchronized(guard) {
        require(planId == plan.id && result.receipt.length in 1..256)
        val records = read()
        if (!restore(records).receipt(result, at)) return@synchronized false
        check(records.size < MAX_EVENTS - 1)
        val action = if (result.delivered) Action.CONFIRM else Action.FAIL
        write(records + Record(action, at, result.key.code, result.key.ordinal, value = result.receipt))
        true
    }

    fun clear() = synchronized(guard) {
        check(authorized(plan))
        file.delete()
    }
}
