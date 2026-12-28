package cm.naxa.naxa360

import java.time.Clock
import java.time.LocalDate

// The host issues exact slices for this profile. Neither a role name nor a portfolio
// chosen on screen grants access. Refresh the lease on a role or policy change.
internal class PerfProfile(
    val mandate: OrgMandate, val reader: PerfReader, slices: Collection<PerfSlice>,
    val evidenceAllowed: Boolean
) {
    val permitted: Set<PerfSlice> = java.util.Collections.unmodifiableSet(slices.toSet())
    init {
        require(mandate.actor == reader.subject && reader.subject.isNotBlank())
        require(mandate.scope == OrgScope(reader.partition.tenant, reader.partition.site))
        require(permitted.all { it.reader == reader })
    }
}

internal class PerfDesk(
    private val profile: PerfProfile,
    private val clock: Clock,
    private val active: (PerfProfile) -> Boolean,
    private val source: (PerfSlice) -> List<PerfLine>
) {
    fun boundTo(m:OrgMandate)=profile.mandate===m && valid()
    private fun valid(): Boolean = profile.mandate.until > clock.instant() && active(profile)
    fun allows(slice: PerfSlice) = valid() && slice in profile.permitted
    fun choices(): List<PerfSlice> = if (valid())
        profile.permitted.sortedBy { it.lens.ordinal } else emptyList()
    fun details(slice: PerfSlice) = allows(slice) && profile.evidenceAllowed
    private val breakdown = PerfBreakdown(::allows, source)
    fun load(slice: PerfSlice): List<PerfGroup> {
        // Aggregate-only feeds must not deliver identifiable evidence to this screen.
        require(details(slice))
        return breakdown.load(slice).also { require(details(slice)) }
    }
    fun resolve(line: PerfLine): PerfLine {
        val current = load(line.slice).flatMap { it.proof }.singleOrNull { it == line }
        require(details(line.slice))
        return requireNotNull(current)
    }
}

internal data class PerfInterview(
    val plan: PerfPlan, val meeting: LocalDate, val commitment: String,
    val acknowledged: LocalDate? = null, val followUp: String? = null, val completed: LocalDate? = null
)

// One session-local interview per independently reviewed score version.
// The host must authorize a reviewer for this particular subject, not just the site.
internal class PerfCoaching(
    private val score: PerfScoreKey, private val subject: String, private val review: PerfReview,
    private val clock: Clock, private val active: (OrgMandate, PerfScoreKey, String) -> Boolean
) {
    private var interview: PerfInterview? = null
    private var archive:InterviewArchive?=null
    @Synchronized fun attach(context:android.content.Context,actor:OrgMandate):PerfCoaching {
        check(archive==null && interview==null && allowed(actor))
        val store=InterviewArchive(context,subject,requireNotNull(approved()))
        interview=store.read { allowed(actor) }
        archive=store
        return this
    }
    private fun save(actor:OrgMandate,next:PerfInterview) {
        check(allowed(actor))
        archive?.replace(interview,next) { allowed(actor) }
        interview=next
    }
    private fun approved(): PerfPlan? = review.plan?.takeIf {
        it.decision == review.decision && it.decision.key == score && it.decision.reviewer != subject
    }
    fun reviewer(actor: OrgMandate): Boolean =
        actor.actor == approved()?.decision?.reviewer && actor.permits(OrgRight.REVIEW)
    fun allowed(actor: OrgMandate): Boolean =
        approved() != null && actor.until > clock.instant() && subject.isNotBlank() &&
            actor.scope == OrgScope(score.partition.tenant, score.partition.site) &&
            (reviewer(actor) || (actor.actor == subject && actor.permits(OrgRight.SELF))) &&
            active(actor, score, subject)

    @Synchronized fun current(actor: OrgMandate): PerfInterview? {
        require(allowed(actor))
        archive?.let { interview=it.read { allowed(actor) } }
        return interview
    }

    private fun note(text: String): String {
        val value = text.trim()
        require(value.length in 1..400 && value.none { it.isISOControl() })
        return value
    }

    @Synchronized fun meet(actor: OrgMandate, commitment: String) {
        require(allowed(actor) && reviewer(actor) && interview == null)
        val plan = requireNotNull(approved())
        val date = LocalDate.now(clock)
        require(date >= plan.decision.decided && date <= plan.due)
        save(actor,PerfInterview(plan, date, note(commitment)))
    }
    @Synchronized fun acknowledge(actor: OrgMandate) {
        val item = requireNotNull(current(actor))
        val date = LocalDate.now(clock)
        require(actor.actor == subject && item.acknowledged == null && date >= item.meeting)
        save(actor,item.copy(acknowledged = date))
    }
    @Synchronized fun finish(actor: OrgMandate, result: String) {
        val item = requireNotNull(current(actor))
        val date = LocalDate.now(clock)
        require(reviewer(actor) && item.completed == null && date >= requireNotNull(item.acknowledged))
        save(actor,item.copy(followUp = note(result), completed = date))
    }
}
