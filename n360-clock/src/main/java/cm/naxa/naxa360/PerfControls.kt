package cm.naxa.naxa360

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

// Inputs must come from the authenticated source. These checks reject mixed snapshots,
// they do not mint an entitlement or replace authorization on the server.
internal data class PerfPartition(val tenant: String, val site: String, val portfolio: String) {
    init { require(listOf(tenant, site, portfolio).all { it.isNotBlank() }) }
}

internal data class PerfWindow(val start: LocalDate, val endExclusive: LocalDate) {
    init { require(start < endExclusive) }
    operator fun contains(day: LocalDate) = day >= start && day < endExclusive

    companion object {
        fun quarter(year: Int, number: Int): PerfWindow {
            require(number in 1..4)
            val first = LocalDate.of(year, 1 + 3 * (number - 1), 1)
            return PerfWindow(first, first.plusMonths(3))
        }
    }
}

internal enum class PerfCadence {
    WEEK, MONTH;
    fun containing(day: LocalDate): PerfWindow {
        val first = when (this) {
            WEEK -> day.minusDays(day.dayOfWeek.value.toLong() - 1)
            MONTH -> day.withDayOfMonth(1)
        }
        return PerfWindow(first, if (this == WEEK) first.plusWeeks(1) else first.plusMonths(1))
    }
}

internal enum class PerfAggregation { TOTAL, MEAN }
internal data class PerfMetric(
    val source: String, val code: String, val version: Int, val unit: String,
    val cadence: PerfCadence, val aggregation: PerfAggregation
) {
    init { require(version > 0 && listOf(source, code, unit).all { it.isNotBlank() }) }
}

internal data class PerfObservation(
    val partition: PerfPartition, val metric: PerfMetric, val id: String,
    val occurred: Instant, val received: Instant, val amount: BigDecimal
) {
    init { require(id.isNotBlank() && received >= occurred) }
}

internal data class PerfReading(
    val metric: PerfMetric, val period: PerfWindow, val amount: BigDecimal?,
    val observations: List<PerfObservation>
)

private fun <T> Iterable<T>.perfDistinct(key: (T) -> Any): List<T> {
    val unique = linkedMapOf<Any, T>()
    for (event in this) {
        val old = unique.put(key(event), event)
        require(old == null || old == event)
    }
    return unique.values.toList()
}

// Never add overlapping weekly and monthly readings together.
internal fun perfReadings(
    partition: PerfPartition, metrics: List<PerfMetric>, at: Instant,
    zone: ZoneId, events: List<PerfObservation>
): List<PerfReading> {
    require(metrics.isNotEmpty() && metrics.distinctBy { it.source to it.code }.size == metrics.size)
    require(events.all { it.partition == partition && it.metric in metrics })
    val rows = events.filter { it.received <= at }.perfDistinct { it.metric to it.id }
    return metrics.map { metric ->
        val period = metric.cadence.containing(at.atZone(zone).toLocalDate())
        val matching = rows.filter { it.metric == metric && it.occurred.atZone(zone).toLocalDate() in period }
        val sum = matching.fold(BigDecimal.ZERO) { total, event -> total + event.amount }
        val amount = when {
            matching.isEmpty() -> null
            metric.aggregation == PerfAggregation.MEAN ->
                sum.divide(matching.size.toBigDecimal(), 6, RoundingMode.HALF_UP).stripTrailingZeros()
            else -> sum
        }
        PerfReading(metric, period, amount, matching)
    }
}

internal data class PerfAssignment(
    val partition: PerfPartition, val product: String, val recipient: String,
    val period: PerfWindow, val unit: String
) {
    init { require(listOf(product, recipient, unit).all { it.isNotBlank() }) }
}

internal data class PerfRevision(
    val version: Int, val effective: LocalDate, val target: BigDecimal, val reason: String,
    val acknowledged: LocalDate? = null
)

// One object per approved assignment. The caller supplies trusted business dates.
internal class PerfTarget(val assignment: PerfAssignment, initial: BigDecimal) {
    init { require(initial.signum() > 0) }
    private val changes = mutableListOf(PerfRevision(1, assignment.period.start, initial, ""))
    val history get() = changes.toList()
    var closedOn: LocalDate? = null
        private set
    private var lastAction: LocalDate? = null

    private fun checkOpen(scope: PerfPartition, version: Int, date: LocalDate) {
        require(scope == assignment.partition && closedOn == null && version == changes.last().version)
        require(lastAction?.let { it <= date } != false && date < assignment.period.endExclusive)
    }

    fun acknowledge(scope: PerfPartition, version: Int, recipient: String, date: LocalDate) {
        checkOpen(scope, version, date)
        require(recipient == assignment.recipient && changes.last().acknowledged == null)
        changes[changes.lastIndex] = changes.last().copy(acknowledged = date)
        lastAction = date
    }

    fun revise(scope: PerfPartition, version: Int, date: LocalDate, effective: LocalDate,
               target: BigDecimal, reason: String) {
        checkOpen(scope, version, date)
        require(changes.last().acknowledged != null && effective > date && effective > changes.last().effective)
        require(effective in assignment.period && target.signum() > 0 && reason.isNotBlank())
        changes += PerfRevision(Math.incrementExact(version), effective, target, reason)
        lastAction = date
    }

    fun on(day: LocalDate): PerfRevision {
        require(day in assignment.period)
        return changes.last { it.effective <= day }
    }

    fun close(scope: PerfPartition, version: Int, date: LocalDate) {
        require(scope == assignment.partition && closedOn == null && date >= assignment.period.endExclusive)
        require(changes.last().version == version && changes.last().acknowledged != null)
        closedOn = date
    }
}

internal enum class PerfStage { ENTERED, CONVERTED }
internal data class PerfLeadEvent(
    val partition: PerfPartition, val campaign: String, val id: String, val lead: String,
    val stage: PerfStage, val occurred: Instant, val received: Instant
) {
    init { require(received >= occurred && listOf(campaign, id, lead).all { it.isNotBlank() }) }
}

internal data class PerfConversion(
    val entrants: Int, val converted: Int, val observedDays: Int, val requestedDays: Long,
    val pending: Int, val evidence: List<PerfLeadEvent>
) {
    val percent = if (entrants == 0) null else converted.toBigDecimal().movePointRight(2)
        .divide(entrants.toBigDecimal(), 4, RoundingMode.HALF_UP).stripTrailingZeros()
}

// The feed supplies a complete-through watermark. Only mature cohorts enter the rate.
// An outcome arriving after the snapshot cannot affect it.
internal fun perfCohorts(
    partition: PerfPartition, campaign: String, period: PerfWindow, zone: ZoneId,
    horizonDays: Int, snapshot: Instant, completeThrough: Instant, events: List<PerfLeadEvent>
): PerfConversion {
    require(horizonDays > 0 && completeThrough <= snapshot && campaign.isNotBlank())
    require(events.all { it.partition == partition && it.campaign == campaign })
    val rows = events.filter { it.received <= snapshot }.perfDistinct { it.id }
        .sortedWith(compareBy<PerfLeadEvent> { it.occurred }.thenBy { it.id })
    val entrants = rows.filter { it.stage == PerfStage.ENTERED }.associateBy { it.lead }
    require(entrants.size == rows.count { it.stage == PerfStage.ENTERED })
    val wins = rows.filter { it.stage == PerfStage.CONVERTED }.groupBy { it.lead }
    require(wins.all { (lead, outcomes) ->
        val entry = entrants[lead]
        entry != null && outcomes.all { it.occurred >= entry.occurred }
    })
    val proof = mutableListOf<PerfLeadEvent>()
    val days = mutableSetOf<LocalDate>()
    var count = 0
    var converted = 0
    var pending = 0
    for (entry in entrants.values) {
        val day = entry.occurred.atZone(zone).toLocalDate()
        if (day !in period) continue
        val until = entry.occurred.atZone(zone).plusDays(horizonDays.toLong()).toInstant()
        if (until > completeThrough) {
            pending++
            continue
        }
        count++
        days += day
        proof += entry
        wins[entry.lead]?.firstOrNull { it.occurred < until }?.let {
            converted++
            proof += it
        }
    }
    return PerfConversion(count, converted, days.size, ChronoUnit.DAYS.between(period.start, period.endExclusive),
        pending, proof.toList())
}

internal data class PerfScoreKey(val partition: PerfPartition, val scoreId: String, val version: Int) {
    init { require(scoreId.isNotBlank() && version > 0) }
}

internal data class PerfAppeal(val key: PerfScoreKey, val reason: String, val submitted: LocalDate)
internal data class PerfDecision(val key: PerfScoreKey, val reviewer: String, val confirmed: Boolean,
                                 val explanation: String, val decided: LocalDate)
internal data class PerfPlan(val decision: PerfDecision, val action: String, val due: LocalDate)

internal class PerfReview(
    private val key: PerfScoreKey, private val author: String, private val subject: String,
    private val mayReview: (PerfScoreKey, String) -> Boolean
) {
    init { require(author.isNotBlank() && subject.isNotBlank()) }
    var appeal: PerfAppeal? = null
        private set
    var decision: PerfDecision? = null
        private set
    var plan: PerfPlan? = null
        private set

    fun dispute(actor: String, request: PerfAppeal) {
        require(request.key == key && actor == subject && request.reason.isNotBlank() && appeal == null)
        appeal = request
    }

    fun decide(result: PerfDecision) {
        val request = requireNotNull(appeal)
        require(result.key == key && decision == null && result.decided >= request.submitted)
        require(result.reviewer.isNotBlank() && result.reviewer != author && result.reviewer != subject)
        require(result.explanation.isNotBlank() && mayReview(key, result.reviewer))
        decision = result
    }

    fun schedule(actor: String, next: PerfPlan) {
        val result = requireNotNull(decision)
        require(next.decision == result && plan == null && next.due > result.decided && next.action.isNotBlank())
        require(actor == result.reviewer && mayReview(key, actor))
        plan = next
    }
}

internal data class PerfSale(
    val partition: PerfPartition, val event: String, val at: Instant, val currency: String,
    val amount: BigDecimal, val cancels: String? = null
) {
    init {
        require(event.isNotBlank() && currency.matches(Regex("[A-Z]{3}")) && amount.signum() > 0)
        require(cancels == null || (cancels.isNotBlank() && cancels != event))
    }
}

internal data class PerfNetSales(val valid: List<PerfSale>, val voided: Map<String, String>) {
    val net get() = valid.fold(BigDecimal.ZERO) { total, sale -> total + sale.amount }
}

// Full cancellations only. The caller rerates the remaining portfolio under each
// approved policy, including tier crossings. No negative payroll event is emitted.
internal fun perfNetSales(scope: PerfPartition, currency: String, events: List<PerfSale>): PerfNetSales {
    require(currency.matches(Regex("[A-Z]{3}")))
    require(events.all { it.partition == scope && it.currency == currency })
    val ordered = events.perfDistinct { it.event }.sortedWith(compareBy<PerfSale> { it.at }.thenBy { it.event })
    val sales = ordered.filter { it.cancels == null }.associateBy { it.event }
    val voided = linkedMapOf<String, String>()
    for (event in ordered) {
        val target = event.cancels ?: continue
        val sale = requireNotNull(sales[target])
        require(event.at >= sale.at && event.amount.compareTo(sale.amount) == 0)
        require(voided.put(target, event.event) == null)
    }
    return PerfNetSales(sales.values.filterNot { it.event in voided }, voided.toMap())
}

internal data class PerfCommission(val policy: String, val beforeMinor: Long?, val afterMinor: Long?) {
    val adjustmentMinor get() = if (beforeMinor == null || afterMinor == null) null
        else Math.subtractExact(afterMinor, beforeMinor)
}

// All amounts at this adapter boundary are integer minor units.
internal fun perfComparePolicies(
    scope: PerfPartition, currency: String, events: List<PerfSale>,
    policies: List<String>, approvedRate: (String, Long) -> Long?
): List<PerfCommission> {
    require(policies.size >= 2 && policies.all { it.isNotBlank() } && policies.distinct().size == policies.size)
    events.forEach { it.amount.longValueExact() }
    val after = perfNetSales(scope, currency, events).net.longValueExact()
    val before = perfNetSales(scope, currency, events.filter { it.cancels == null }).net.longValueExact()
    return policies.map { policy ->
        PerfCommission(policy, approvedRate(policy, before), approvedRate(policy, after))
    }
}
