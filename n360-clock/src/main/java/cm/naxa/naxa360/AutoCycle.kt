package cm.naxa.naxa360

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal data class AutoPause(val from: LocalDate, val until: LocalDate) {
    init { require(until > from) }
}

internal data class AutoEvidence(val scope: AutoScope, val id: String, val day: LocalDate,
                                 val source: ContactEvidence, val confirmed: Boolean) {
    init { require(id.isNotBlank()) }
}
internal enum class AutoAudience { OWNER, SUPERVISOR, MANAGER }
internal data class AutoMilestone(
    val status: Health, val day: LocalDate, val recipients: Set<AutoAudience>,
    val due: LocalDate?, val channel: AutoChannel?
)

internal data class AutoCycle(
    val rule: FollowRule, val proof: AutoEvidence?, val milestones: List<AutoMilestone>,
    val closure: AutoEvidence?
) {
    val status get() = when {
        proof == null -> Health.UNKNOWN
        closure != null -> Health.ACTIVE
        else -> milestones.lastOrNull()?.status ?: Health.ACTIVE
    }
}

// Evaluate one episode from the last verified contact. Pass its confirmed closure
// as the next anchor when evaluating the next episode. No implicit email-open event.
internal fun autoCycle(
    scope: AutoScope, rule: FollowRule, asOf: LocalDate, anchor: AutoEvidence?,
    later: List<AutoEvidence>, pauses: List<AutoPause>, slaDays: Int,
    channel: AutoChannel?, allowed: (AutoScope, AutoChannel) -> Boolean
): AutoCycle {
    require(slaDays > 0 && later.all { it.scope == scope })
    require(anchor == null || anchor.scope == scope)
    if (anchor == null || !anchor.confirmed || anchor.day > asOf)
        return AutoCycle(rule, null, emptyList(), null)
    val ordered = pauses.sortedBy { it.from }
    require(ordered.zipWithNext().all { (a, b) -> a.until <= b.from })
    fun shifted(initial: LocalDate): LocalDate {
        var date = initial
        for (pause in ordered) {
            if (pause.from > date) break
            val start = maxOf(pause.from, anchor.day)
            if (pause.until > start) date = date.plusDays(ChronoUnit.DAYS.between(start, pause.until))
        }
        return date
    }
    val risk = shifted(anchor.day.plusDays(rule.riskDays.toLong()))
    val dormant = shifted(rule.due(anchor.day, rule.dormancy))
    val inactive = shifted(rule.due(anchor.day, rule.inactive))
    val facts = later.distinct()
    require(facts.distinctBy { it.id }.size == facts.size)
    val closure = facts.filter { it.confirmed && it.day > anchor.day && it.day <= asOf && it.id != anchor.id }
        .minWithOrNull(compareBy<AutoEvidence> { it.day }.thenBy { it.id })
    val steps = mutableListOf<AutoMilestone>()
    fun reached(day: LocalDate) = day <= asOf && (closure == null || day < closure.day)
    val permitted = channel?.takeIf { closure == null && allowed(scope, it) }
    if (reached(risk)) steps += AutoMilestone(Health.AT_RISK, risk, setOf(AutoAudience.OWNER), null, null)
    if (reached(dormant)) steps += AutoMilestone(Health.DORMANT, dormant,
        setOf(AutoAudience.OWNER, AutoAudience.SUPERVISOR), dormant.plusDays(slaDays.toLong()), permitted)
    if (reached(inactive)) steps += AutoMilestone(Health.INACTIVE, inactive,
        setOf(AutoAudience.MANAGER), null, permitted)
    return AutoCycle(rule, anchor, steps.toList(), closure)
}

internal enum class AutoIncidentType { KYC, CRM, SYNC }
internal data class AutoIncident(val scope: AutoScope, val id: String, val kind: AutoIncidentType,
                                 val opened: Instant, val escalation: Instant) {
    init { require(id.isNotBlank() && escalation > opened) }
}
internal data class AutoRoute(val initial: String, val supervisor: String) {
    init { require(initial.isNotBlank() && supervisor.isNotBlank() && initial != supervisor) }
}

internal class AutoAlerts(
    private val scope: AutoScope, routes: Map<AutoIncidentType, AutoRoute>,
    private val permitted: (AutoIncident, String) -> Boolean
) {
    private val routing = routes.toMap()
    private val known = mutableMapOf<String, AutoIncident>()
    private val acknowledgments = mutableMapOf<String, Pair<String, Instant>>()

    @Synchronized fun register(event: AutoIncident) {
        require(event.scope == scope && event.kind in routing)
        require(known[event.id]?.let { it == event } != false)
        known[event.id] = event
    }

    @Synchronized fun recipients(event: AutoIncident, now: Instant): Set<String> {
        require(event.scope == scope && known[event.id] == event)
        if (now < event.opened || acknowledgments.containsKey(event.id)) return emptySet()
        val route = routing.getValue(event.kind)
        return listOfNotNull(route.initial, route.supervisor.takeIf { now >= event.escalation })
            .filter { permitted(event, it) }.toSet()
    }

    @Synchronized fun acknowledge(event: AutoIncident, actor: String, now: Instant) {
        require(actor in recipients(event, now))
        acknowledgments[event.id] = actor to now
    }
}

internal enum class AutoFactor { USAGE, SUPPORT, PAYMENT, SATISFACTION, ENGAGEMENT }
internal data class AutoMeasure(val scope: AutoScope, val factor: AutoFactor, val source: String,
                                val observed: Instant, val normalized: Int) {
    init { require(source.isNotBlank() && normalized in 0..100) }
}
internal data class AutoScore(val value: BigDecimal?, val coverage: Int, val missing: Set<AutoFactor>,
                              val proof: List<AutoMeasure>)

// Weighted coverage is explicit. A partial score uses only available weights,
// and a completely unknown score has no numeric value.
internal fun autoScore(scope: AutoScope, asOf: Instant, weights: Map<AutoFactor, Int>,
                       observations: List<AutoMeasure>): AutoScore {
    require(weights.values.all { it in 1..100 } && weights.values.sum() == 100)
    require(observations.all { it.scope == scope && it.factor in weights })
    val latest = observations.filter { it.observed <= asOf }.groupBy { it.factor }.map { (_, values) ->
        val newest = values.maxOf { it.observed }
        val options = values.filter { it.observed == newest }.distinct()
        require(options.size == 1)
        options.single()
    }
    val coverage = latest.sumOf { weights.getValue(it.factor) }
    val weighted = latest.sumOf { weights.getValue(it.factor) * it.normalized }
    val value = if (coverage == 0) null else weighted.toBigDecimal()
        .divide(coverage.toBigDecimal(), 2, RoundingMode.HALF_UP)
    return AutoScore(value, coverage, weights.keys - latest.map { it.factor }.toSet(), latest)
}
