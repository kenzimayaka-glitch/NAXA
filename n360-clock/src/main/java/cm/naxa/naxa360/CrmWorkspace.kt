package cm.naxa.naxa360

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

internal data class CrmKey(val scope:OrgScope,val id:String) {
    init { require(id.isNotBlank()) }
}

internal enum class CrmChannel { CALL, VISIT, EMAIL, SMS, INVOICE }
internal enum class CrmPermission { READ, DEDUPLICATE, SHARE, ASSIGN, READ_INVOICE, IMPORT, CAMPAIGN }
internal class CrmIdentity(val scope:OrgScope,val agent:String)
internal data class CrmParty(val key:CrmKey,val canonical:String,val opposed:Boolean,
    val consent:Set<CrmChannel>,val stage:DealStep=DealStep.PROSPECT)
internal data class CrmAgent(val scope:OrgScope,val id:String,val available:Boolean,val initialLoad:Int,
    val capacity:Int,val hours:CalendarDraft)
internal data class CrmAssignment(val lead:CrmKey,val agent:String,val due:ZonedDateTime)
internal enum class CrmEventKind { ACTIVITY, TOUCH, CONVERSION }
internal data class CrmEvent(val eventId:String,val party:CrmKey,val product:String,val at:Instant,
    val channel:CrmChannel,val kind:CrmEventKind=CrmEventKind.ACTIVITY,
    val campaign:String?=null,val costMinor:Long=0L)
internal data class CrmCampaignResult(val audience:Set<CrmKey>,val attribution:Map<String,CrmChannel>,
    val incurredMinor:Long)

// Session-local planning. It neither shares records nor sends campaigns; the host
// must independently authorize each agent, site, object and operation.
internal class CrmWorkspace(
    private val organization:String,
    contacts:List<CrmParty>,
    private val allowed:(CrmIdentity,CrmPermission,CrmKey)->Boolean = { _,_,_->false }
) {
    private val parties=contacts.associate { it.key to it.copy(consent=it.consent.toSet()) }.toMutableMap()
    private val paired=mutableMapOf<CrmKey,CrmKey>()
    private val events=mutableMapOf<String,CrmEvent>()
    private val assigned=mutableMapOf<CrmKey,CrmAssignment>()

    init {
        require(organization.isNotBlank() && contacts.size==parties.size)
        require(contacts.all { it.canonical.isNotBlank() && it.key.scope.organization==organization })
    }

    private fun permits(who:CrmIdentity,permission:CrmPermission,key:CrmKey):Boolean =
        who.scope.organization==organization && who.agent.isNotBlank() && key in parties &&
            runCatching { allowed(who,permission,key) }.getOrDefault(false)

    private fun checkRight(who:CrmIdentity,permission:CrmPermission,key:CrmKey) {
        if(!permits(who,permission,key)) throw SecurityException("CRM scope denied")
    }

    private fun cluster(key:CrmKey)=listOfNotNull(key,paired[key])
    private fun canonical(key:CrmKey)=parties.getValue(key).canonical
    private fun primary(key:CrmKey)=cluster(key).minWith(compareBy<CrmKey>{it.scope.site}.thenBy { it.id })
    private fun consents(key:CrmKey,channel:CrmChannel)=cluster(key).all {
        val record=parties.getValue(it)
        !record.opposed && channel in record.consent && record.stage!=DealStep.LOST
    }

    @Synchronized fun merge(who:CrmIdentity,first:CrmKey,second:CrmKey) {
        for(key in listOf(first,second)) checkRight(who,CrmPermission.DEDUPLICATE,key)
        require(first!=second && first !in paired && second !in paired && canonical(first)==canonical(second))
        // An opt-out is propagated conservatively. Separating the records must
        // never resurrect an earlier consent for the same confirmed identity.
        if(parties.getValue(first).opposed || parties.getValue(second).opposed) {
            for(key in listOf(first,second)) parties[key]=parties.getValue(key).copy(opposed=true)
        }
        paired[first]=second
        paired[second]=first
    }

    @Synchronized fun split(who:CrmIdentity,key:CrmKey) {
        checkRight(who,CrmPermission.DEDUPLICATE,key)
        val other=requireNotNull(paired[key])
        checkRight(who,CrmPermission.DEDUPLICATE,other)
        paired.remove(key)
        paired.remove(other)
    }

    @Synchronized fun canContact(who:CrmIdentity,key:CrmKey,channel:CrmChannel):Boolean =
        cluster(key).all { permits(who,CrmPermission.READ,it) } && consents(key,channel)

    @Synchronized fun mayShare(who:CrmIdentity,key:CrmKey,recipient:CrmIdentity):Boolean =
        who.agent!=recipient.agent && cluster(key).all {
            permits(who,CrmPermission.READ,it) && permits(who,CrmPermission.SHARE,it) &&
                permits(recipient,CrmPermission.READ,it)
        }

    @Synchronized fun distribute(who:CrmIdentity,leads:List<CrmKey>,agents:List<CrmAgent>,
                                start:Instant,delayHours:Int):List<CrmAssignment> {
        require(delayHours>=0 && leads.isNotEmpty() && leads.distinct().size==leads.size)
        require(agents.distinctBy { it.scope to it.id }.size==agents.size)
        require(agents.all { it.id.isNotBlank() && it.initialLoad in 0..it.capacity && it.scope.organization==organization })
        val pending=assigned.toMutableMap()
        val result=leads.map { lead ->
            checkRight(who,CrmPermission.ASSIGN,lead)
            val party=parties.getValue(lead)
            require(party.stage==DealStep.PROSPECT && lead !in pending && lead !in paired)
            fun load(agent:CrmAgent)=agent.initialLoad.toLong()+pending.values.count {
                it.agent==agent.id && it.lead.scope==agent.scope
            }
            val agent=requireNotNull(agents.filter {
                it.available && it.scope==lead.scope && load(it)<it.capacity
            }.minWithOrNull(compareBy<CrmAgent>{ load(it) }.thenBy { it.id }))
            // Internal first-review task, not a communication or a grant of consent.
            val local=start.atZone(ZoneId.of(agent.hours.zone))
            require(local.second==0 && local.nano==0 && local.withEarlierOffsetAtOverlap()==local)
            val stamp=local.format(DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm",Locale.ROOT))
            val slot=calendarSchedule(agent.hours.copy(
                unit=CalendarCadence.HOUR,sequence=delayHours.toString(),
                triggers=listOf(CalendarTrigger("FIRST",stamp)))).single()
            require(slot.scheduled)
            CrmAssignment(lead,agent.id,slot.adjusted).also { pending[lead]=it }
        }
        leads.forEach { checkRight(who,CrmPermission.ASSIGN,it) }
        assigned.putAll(pending)
        return result
    }

    // One immutable source ID per organization. Conflicting replays reject the
    // entire import, including rows that preceded the conflict.
    @Synchronized fun ingest(who:CrmIdentity,batch:List<CrmEvent>):Int {
        val pending=mutableMapOf<String,CrmEvent>()
        for(event in batch) {
            checkRight(who,CrmPermission.IMPORT,event.party)
            require(event.eventId.isNotBlank() && event.product.isNotBlank() && event.costMinor>=0)
            if(event.kind!=CrmEventKind.ACTIVITY) require(!event.campaign.isNullOrBlank())
            if(event.kind!=CrmEventKind.TOUCH) require(event.costMinor==0L)
            val previous=events[event.eventId] ?: pending[event.eventId]
            if(previous==null) pending[event.eventId]=event else require(previous==event)
        }
        events.putAll(pending)
        return pending.size
    }

    private fun visible(who:CrmIdentity,event:CrmEvent) =
        permits(who,CrmPermission.READ,event.party) &&
            (event.channel!=CrmChannel.INVOICE || permits(who,CrmPermission.READ_INVOICE,event.party))

    @Synchronized fun history(who:CrmIdentity,key:CrmKey,product:String):List<CrmEvent> {
        checkRight(who,CrmPermission.READ,key)
        val linked=cluster(key)
        return events.values.filter { it.party in linked && it.product==product && visible(who,it) }
            .sortedWith(compareByDescending<CrmEvent>{ it.at }.thenBy { it.eventId })
    }

    @Synchronized fun campaign(who:CrmIdentity,id:String,product:String,channel:CrmChannel,
                              targets:Set<CrmKey>):CrmCampaignResult {
        require(id.isNotBlank() && product.isNotBlank() && channel in setOf(CrmChannel.EMAIL,CrmChannel.SMS,CrmChannel.CALL))
        val authorized=targets.filter { key ->
            cluster(key).all { permits(who,CrmPermission.CAMPAIGN,it) && permits(who,CrmPermission.READ,it) }
        }
        val audience=authorized.filter { consents(it,channel) }.map { primary(it) }.toSet()
        val rows=events.values.filter { it.campaign==id && it.product==product && it.party in authorized && visible(who,it) }
        val touches=rows.filter { it.kind==CrmEventKind.TOUCH }
        val attribution=mutableMapOf<String,CrmChannel>()
        for(conversion in rows.filter { it.kind==CrmEventKind.CONVERSION }) {
            val winner=touches.filter { primary(it.party)==primary(conversion.party) && it.at<=conversion.at }
                .maxWithOrNull(compareBy<CrmEvent>{ it.at }.thenBy { it.eventId })
            if(winner!=null) attribution[conversion.eventId]=winner.channel
        }
        return CrmCampaignResult(audience,attribution,touches.fold(0L) { sum,row -> Math.addExact(sum,row.costMinor) })
    }
}
