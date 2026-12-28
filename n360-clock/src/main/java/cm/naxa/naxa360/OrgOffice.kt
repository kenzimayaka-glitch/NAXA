package cm.naxa.naxa360

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

internal data class OrgScope(val organization: String, val site: String) {
    init { require(organization.isNotBlank() && site.isNotBlank()) }
}

internal enum class OrgRole {
    SELLER, SUPERVISOR, MANAGER, DIRECTOR, ADMIN, EXECUTIVE, FINANCE, SUPPORT,
    MARKETING, COMPLIANCE, ANALYST, AUDITOR, INTEGRATOR, CUSTOMER, PARTNER
}

internal enum class OrgRight(val roles: Set<OrgRole>) {
    SELF(OrgRole.entries.toSet()),
    STRUCTURE(setOf(OrgRole.ADMIN)),
    TEAM(setOf(OrgRole.DIRECTOR,OrgRole.MANAGER,OrgRole.SUPERVISOR)),
    ROUTE(setOf(OrgRole.SELLER)),
    REVIEW(setOf(OrgRole.SUPERVISOR)),
    ALLOCATE(setOf(OrgRole.MANAGER)),
    DETAIL(setOf(OrgRole.DIRECTOR,OrgRole.MANAGER)),
    PORTAL(setOf(OrgRole.CUSTOMER)),
    AUDIT(setOf(OrgRole.AUDITOR))
}

// An opaque instance must be recognized by the current authority. An indicator-reader
// receipt alone is insufficient. An envelope permission confers no other access.
internal class OrgMandate(
    val scope: OrgScope, val actor: String, val role: OrgRole, val until: Instant,
    rights: Set<OrgRight>, val envelope: String? = null
) {
    private val granted=rights.toSet()
    fun permits(right: OrgRight) = role in right.roles && right in granted
}

internal data class OrgAssignment(val worker: String, val manager: String, val since: LocalDate, val until: LocalDate?=null)
internal data class OrgSale(val id: String, val worker: String, val day: LocalDate, val territory: String,
    val envelope: String, val revenueMinor: Long, val costMinor: Long)
internal data class OrgTerritory(val id: String, val team: String, val availableMinutes: Long)
internal data class OrgBalance(val minutes: Long, val sales: Int, val revenueMinor: Long, val marginMinor: Long)
internal data class OrgInvoice(val customer: String, val reference: String, val dueMinor: Long)
internal data class OrgFeed(
    val scope: OrgScope, val currency: String, val people: Map<String,OrgRole>,
    val assignments: List<OrgAssignment> = emptyList(), val sales: List<OrgSale> = emptyList(),
    val territories: List<OrgTerritory> = emptyList(), val leads: Map<String,String> = emptyMap(),
    val invoices: List<OrgInvoice> = emptyList(),
    val secondaryRoles: Map<String,Set<OrgRole>> = emptyMap()
)
internal enum class OrgReview { SUBMITTED, RETURNED, APPROVED }
internal data class OrgReport(val author: String, val day: LocalDate, val lead: String,
    val outcome: String, val reflection: String, val status: OrgReview=OrgReview.SUBMITTED, val reason: String?=null)
internal data class OrgRouteDay(val day: LocalDate,val leads: List<String>,val plan: List<String>,
    val reports: List<OrgReport>)
internal data class OrgAudit(val sequence: Int, val at: Instant, val actor: String, val operation: String, val accepted: Boolean)
internal data class OrgWithdrawal(val scope: OrgScope, val customer: String, val request: String, val receipt: String?=null)

internal class OrgDenied : IllegalStateException("Access denied")

internal data class OfficeSnapshot(
    val routes:Map<LocalDate,List<String>> = emptyMap(),
    val reports:List<OrgReport> = emptyList(),
    val ratings:Map<String,Int> = emptyMap(),
    val withdrawal:OrgWithdrawal? = null
)

/**
 * One site, one authoritative feed and one accounting currency per instance.
 * Changes are local, optionally journaled by the authenticated host. No publishing or activation endpoint is called.
 * Both callbacks must be backed by a trusted host, never by a selection in the UI.
 */
internal class OrgOffice(
    feed: OrgFeed,
    private val clock: Clock,
    private val active: (OrgMandate) -> Boolean = { false },
    private val processed: (OrgWithdrawal) -> String? = { null }
) {
    private val scope=feed.scope
    val currency=feed.currency
    private val people=feed.people.toMap()
    private val secondary=feed.secondaryRoles.mapValues { it.value.toSet() }
    private var edges=feed.assignments.toList()
    private val sales=feed.sales.distinctBy { it.id }
    private val areas=feed.territories.associateBy { it.id }.toMutableMap()
    private val leads=feed.leads.toMutableMap()
    private val invoices=feed.invoices.toList()
    private val absences=mutableSetOf<Pair<String,LocalDate>>()
    private val routes=mutableMapOf<Pair<String,LocalDate>,List<String>>()
    private val reports=mutableMapOf<Triple<String,LocalDate,String>,OrgReport>()
    private val surveys=mutableMapOf<Pair<String,String>,Int>()
    private val withdrawals=mutableMapOf<String,OrgWithdrawal>()
    private val events=mutableListOf<OrgAudit>()
    private val day get() = LocalDate.now(clock)

    init {
        // The optional second mandate is read-only. No privilege union, no
        // administrator/auditor or customer/staff combination.
        require(secondary.all { (actor,roles) ->
            people[actor]==OrgRole.ANALYST && roles==setOf(OrgRole.AUDITOR)
        })
        require(currency.matches(Regex("[A-Z]{3}")) && people.keys.all { it.isNotBlank() })
        require(feed.sales.distinct().size==sales.size)
        require(sales.all { it.id.isNotBlank() && it.envelope.isNotBlank() && it.worker in people &&
            it.territory in areas && it.revenueMinor>=0 && it.costMinor>=0 })
        require(areas.size==feed.territories.size && areas.values.all {
            it.id.isNotBlank() && people[it.team]==OrgRole.SUPERVISOR && it.availableMinutes>=0 })
        require(leads.all { it.key.isNotBlank() && people[it.value]==OrgRole.SELLER })
        require(invoices.all { people[it.customer]==OrgRole.CUSTOMER && it.reference.isNotBlank() && it.dueMinor>=0 })
        require(invoices.distinctBy { it.customer to it.reference }.size==invoices.size)
        validate(edges)
    }

    private var bound:OrgMandate?=null
    private var journalActive:()->Boolean={ true }
    private var persist:((OfficeSnapshot)->Unit)?=null

    // Only a new, single-user office may acquire a durable journal. Restore no
    // permissions, no leads or invoices, and never replay actions into the UI.
    @Synchronized internal fun attachJournal(m:OrgMandate,state:OfficeSnapshot,live:()->Boolean,save:(OfficeSnapshot)->Unit) {
        check(bound==null && people.size==1 && events.isEmpty() && secondary.isEmpty())
        guard(m,OrgRight.SELF)
        if(m.permits(OrgRight.ROUTE)) {
            guard(m,OrgRight.ROUTE)
            require(state.ratings.isEmpty() && state.withdrawal==null)
            for((date,plan) in state.routes) {
                routes[m.actor to date]=plan.filter { leads[it]==m.actor }
            }
            for(item in state.reports) {
                require(item.author==m.actor && item.status==OrgReview.SUBMITTED && item.reason==null)
                if(leads[item.lead]==m.actor) reports[Triple(m.actor,item.day,item.lead)]=item
            }
        } else {
            guard(m,OrgRight.PORTAL)
            require(state.routes.isEmpty() && state.reports.isEmpty())
            for((ref,value) in state.ratings) {
                if(invoices.any { it.customer==m.actor && it.reference==ref }) surveys[m.actor to ref]=value
            }
            state.withdrawal?.let {
                require(it.scope==scope && it.customer==m.actor)
                withdrawals[m.actor]=it
            }
        }
        journalActive=live
        bound=m
        persist=save
    }

    // Write through before publishing. An unavailable key, stale writer or
    // revoked grant must leave all in-memory maps at the last committed state.
    private fun commitLocal(m:OrgMandate,change:(OfficeSnapshot)->OfficeSnapshot) {
        val save=persist ?: return
        if(bound!==m)throw OrgDenied()
        val current=OfficeSnapshot(routes.mapKeys { it.key.second }, reports.values.toList(),
            surveys.mapKeys { it.key.second },withdrawals[m.actor])
        try { save(change(current)) } catch(_:Exception) { throw OrgDenied() }
    }

    private fun supervisors(worker: String, date: LocalDate, graph: List<OrgAssignment> = edges) =
        graph.filter { it.worker==worker && it.since<=date && (it.until==null || date<it.until) }.map { it.manager }

    private fun under(worker: String, manager: String, date: LocalDate, graph: List<OrgAssignment> = edges): Boolean {
        val queue=ArrayDeque<String>()
        val seen=mutableSetOf<String>()
        queue.add(worker)
        while (queue.isNotEmpty()) {
            val cursor=queue.removeFirst()
            if (!seen.add(cursor)) continue
            for (parent in supervisors(cursor,date,graph)) {
                if (parent==manager) return true
                queue.add(parent)
            }
        }
        return false
    }

    // A cycle can first appear only on an edge start date. Intervals are half-open.
    private fun validate(graph: List<OrgAssignment>) {
        for (edge in graph) {
            require(edge.worker in people && edge.manager in people && edge.worker!=edge.manager)
            require(edge.until==null || edge.since<edge.until)
            require(!under(edge.manager,edge.worker,edge.since,graph))
        }
    }

    private fun record(m: OrgMandate, action: String, ok: Boolean) {
        events.add(OrgAudit(events.size+1,clock.instant(),if(m.scope==scope && m.actor in people) m.actor else "-",action,ok))
    }

    private fun authorized(m: OrgMandate, right: OrgRight) =
        (bound==null || bound===m) && m.scope==scope && (people[m.actor]==m.role || m.role in secondary[m.actor].orEmpty()) && m.permits(right) &&
            clock.instant()<m.until && runCatching { active(m) && journalActive() }.getOrDefault(false) && clock.instant()<m.until

    private fun guard(m: OrgMandate, right: OrgRight) {
        if (!authorized(m,right)) throw OrgDenied()
    }

    private fun <T> access(m: OrgMandate, right: OrgRight, action: String, read: Boolean=true, block: () -> T): T {
        var ok=false
        try {
            guard(m,right)
            val result=block()
            if (read) guard(m,right)
            ok=true
            return result
        } finally { record(m,action,ok) }
    }

    // Lightweight visibility probe for the host. Each operation is separately authorized and audited.
    @Synchronized fun live(m: OrgMandate) = authorized(m,OrgRight.SELF)
    @Synchronized fun routeDay(m: OrgMandate) = access(m,OrgRight.ROUTE,"route-day") {
        val date=day
        val key=m.actor to date
        val own=if(key in absences) emptyList() else leads.filterValues { it==m.actor }.keys.sorted()
        OrgRouteDay(date,own,routes[key].orEmpty().filter { it in own },
            reports.values.filter { it.author==m.actor && it.day==date })
    }
    @Synchronized fun rated(m: OrgMandate) = access(m,OrgRight.PORTAL,"ratings") {
        surveys.keys.filter { it.first==m.actor }.map { it.second }.toSet()
    }
    @Synchronized fun self(m: OrgMandate) = access(m,OrgRight.SELF,"self") { m.actor }
    @Synchronized fun audit(m: OrgMandate) = access(m,OrgRight.AUDIT,"audit") { events.toList() }

    @Synchronized fun reassign(m: OrgMandate, worker: String, managers: Set<String>) =
        access(m,OrgRight.STRUCTURE,"reassign",false) {
            val date=day
            require(worker in people && managers.isNotEmpty())
            require(edges.none { it.worker==worker && it.since>=date })
            val candidate=edges.map {
                if (it.worker==worker && (it.until==null || date<it.until)) it.copy(until=date) else it
            }+managers.map { OrgAssignment(worker,it,date) }
            validate(candidate)
            edges=candidate
        }

    @Synchronized fun team(m: OrgMandate, from: LocalDate, through: LocalDate): Long =
        access(m,OrgRight.TEAM,"team") {
            require(from<=through && through<=day)
            sales.filter { it.day in from..through && under(it.worker,m.actor,it.day) }
                .fold(0L) { sum,item -> Math.addExact(sum,item.revenueMinor) }
        }

    @Synchronized fun prepare(m: OrgMandate, orderedLeads: List<String>): List<String> =
        access(m,OrgRight.ROUTE,"prepare",false) {
            val key=m.actor to day
            val list=orderedLeads.toList()
            require(key !in absences && list.isNotEmpty() && list.distinct().size==list.size)
            require(list.all { leads[it]==m.actor })
            commitLocal(m) { it.copy(routes=it.routes+(key.second to list)) }
            routes[key]=list
            list.toList()
        }

    @Synchronized fun report(m: OrgMandate, lead: String, outcome: String, reflection: String): OrgReport =
        access(m,OrgRight.ROUTE,"report",false) {
            val date=day
            val key=Triple(m.actor,date,lead)
            require(leads[lead]==m.actor && (m.actor to date) !in absences && lead in routes[m.actor to date].orEmpty())
            require(listOf(outcome,reflection).all { it.isNotBlank() && it.length<=500 })
            require(reports[key]?.status.let { it==null || it==OrgReview.RETURNED })
            OrgReport(m.actor,date,lead,outcome.trim(),reflection.trim()).also { next ->
                commitLocal(m) { it.copy(reports=it.reports.filterNot { old->old.day==date && old.lead==lead }+next) }
                reports[key]=next
            }
        }

    @Synchronized fun myReports(m: OrgMandate, date: LocalDate): List<OrgReport> =
        access(m,OrgRight.ROUTE,"my-reports") { reports.values.filter { it.author==m.actor && it.day==date } }

    @Synchronized fun absence(m: OrgMandate, worker: String) = access(m,OrgRight.REVIEW,"absence",false) {
        val date=day
        require(people[worker]==OrgRole.SELLER && m.actor in supervisors(worker,date))
        absences.add(worker to date)
    }

    @Synchronized fun redistribute(m: OrgMandate, lead: String, recipient: String) =
        access(m,OrgRight.REVIEW,"redistribute",false) {
            val date=day
            val owner=requireNotNull(leads[lead])
            require((owner to date) in absences && (recipient to date) !in absences)
            require(people[recipient]==OrgRole.SELLER && m.actor in supervisors(owner,date) &&
                m.actor in supervisors(recipient,date))
            leads[lead]=recipient
            routes[owner to date]=routes[owner to date].orEmpty()-lead
        }

    @Synchronized fun inbox(m: OrgMandate): List<OrgReport> = access(m,OrgRight.REVIEW,"inbox") {
        reports.values.filter { it.status==OrgReview.SUBMITTED &&
            m.actor in supervisors(it.author,day) && m.actor in supervisors(it.author,it.day) }
    }

    @Synchronized fun review(m: OrgMandate, report: OrgReport, approve: Boolean, reason: String?=null) =
        access(m,OrgRight.REVIEW,"review",false) {
            val key=Triple(report.author,report.day,report.lead)
            require(reports[key]===report && report.status==OrgReview.SUBMITTED)
            require(m.actor in supervisors(report.author,day) && m.actor in supervisors(report.author,report.day))
            require(approve || (!reason.isNullOrBlank() && reason.length<=500))
            reports[key]=report.copy(status=if(approve) OrgReview.APPROVED else OrgReview.RETURNED,
                reason=if(approve) null else reason?.trim())
        }

    @Synchronized fun allocate(m: OrgMandate, territory: String, team: String) =
        access(m,OrgRight.ALLOCATE,"allocate",false) {
            val area=requireNotNull(areas[territory])
            require(people[team]==OrgRole.SUPERVISOR && listOf(area.team,team).all { m.actor in supervisors(it,day) })
            areas[territory]=area.copy(team=team)
        }

    // Current allocation scenario; no historical sale or original worker is rewritten.
    @Synchronized fun balances(m: OrgMandate): Map<String,OrgBalance> =
        access(m,OrgRight.ALLOCATE,"balances") {
            val teams=people.filterValues { it==OrgRole.SUPERVISOR }.keys.filter { m.actor in supervisors(it,day) }
            teams.associateWith { team ->
                val assigned=areas.values.filter { it.team==team }
                val amounts=sales.filter { it.day<=day && areas[it.territory]?.team==team }
                val total=amounts.fold(0L) { x,y -> Math.addExact(x,y.revenueMinor) }
                val costs=amounts.fold(0L) { x,y -> Math.addExact(x,y.costMinor) }
                OrgBalance(assigned.fold(0L) { x,y -> Math.addExact(x,y.availableMinutes) },
                    amounts.size,total,Math.subtractExact(total,costs))
            }
        }

    @Synchronized fun envelope(m: OrgMandate, reference: String): List<OrgSale> =
        access(m,OrgRight.DETAIL,"envelope") {
            if (m.envelope!=reference) throw OrgDenied()
            sales.filter { it.envelope==reference && it.day<=day && under(it.worker,m.actor,it.day) }
        }

    @Synchronized fun total(m: OrgMandate, reference: String): Long =
        access(m,OrgRight.DETAIL,"total") {
            envelope(m,reference).fold(0L) { total,sale -> Math.addExact(total,sale.revenueMinor) }
        }

    @Synchronized fun bills(m: OrgMandate) =
        access(m,OrgRight.PORTAL,"bills") { invoices.filter { it.customer==m.actor } }

    @Synchronized fun survey(m: OrgMandate, invoice: String, rating: Int) =
        access(m,OrgRight.PORTAL,"survey",false) {
            val key=m.actor to invoice
            require(rating in 1..5 && m.actor !in withdrawals && key !in surveys)
            require(invoices.any { it.customer==m.actor && it.reference==invoice })
            commitLocal(m) { it.copy(ratings=it.ratings+(invoice to rating)) }
            surveys[key]=rating
        }

    @Synchronized fun withdraw(m: OrgMandate): OrgWithdrawal =
        access(m,OrgRight.PORTAL,"withdraw",false) {
            withdrawals.getOrPut(m.actor) {
                OrgWithdrawal(scope,m.actor,UUID.randomUUID().toString()).also { next ->
                    commitLocal(m) { it.copy(withdrawal=next) }
                }
            }
        }

    @Synchronized fun withdrawal(m: OrgMandate): OrgWithdrawal? =
        access(m,OrgRight.PORTAL,"withdrawal") {
            withdrawals[m.actor]?.let { request ->
                if(request.receipt!=null) request else {
                    val receipt=processed(request)
                    guard(m,OrgRight.PORTAL)
                    if(receipt.isNullOrBlank()) request else request.copy(receipt=receipt).also { next ->
                        commitLocal(m) { it.copy(withdrawal=next) }
                        withdrawals[m.actor]=next
                    }
                }
            }
        }
}
