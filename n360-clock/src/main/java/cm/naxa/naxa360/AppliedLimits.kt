package cm.naxa.naxa360

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal data class CommissionBand(val from:PolicyTerm,val rate:PolicyTerm) {
    init { require(from.unit==PolicyUnit.MINOR && rate.unit==PolicyUnit.BPS && rate.amount<=10000) }
}
internal data class RuleLimits(val tenant:String,val version:Int,val currency:String,
    val escalation:PolicyTerm,val channel:AutoChannel,val quota:PolicyTerm,
    val delegations:Set<PolicyRight>,val bands:List<CommissionBand>,val cap:PolicyTerm) {
    init {
        require(policyCode(tenant) && version>0 && currency.matches(Regex("[A-Z]{3}")))
        require(escalation.unit in setOf(PolicyUnit.HOURS,PolicyUnit.DAYS,PolicyUnit.WORKDAYS))
        require(escalation.amount in 1..36500L && quota.unit==PolicyUnit.COUNT && quota.amount>0)
        require(delegations.isNotEmpty() && delegations.all { it in setOf(PolicyRight.READ,PolicyRight.EDIT,PolicyRight.IMPORT) })
        require(PolicyRight.READ in delegations && (PolicyRight.IMPORT !in delegations || PolicyRight.EDIT in delegations))
        require(cap.unit==PolicyUnit.MINOR && cap.amount>0 && bands.size in 1..64)
        require(bands.first().from.amount==0L && bands.zipWithNext().all { (a,b)->a.from.amount<b.from.amount })
    }
}

// Resolve associated limits only for an authenticated, published policy at the effective date.
// Unconfigured parameters fail closed. A schedule alone never constitutes consent or authority.
internal class AppliedLimits(private val ledger:RuleHistory,private val day:LocalDate,
    source:RuleLimits,private val valid:(String,Int)->Boolean) {
    private val config=source.copy(delegations=source.delegations.toSet(),bands=source.bands.toList())
    private val version=checkNotNull(ledger.active(day))
    private val profile=version.profile
    init {
        require(ledger.tenant==config.tenant && version.number==config.version && profile.currency==config.currency)
        require(config.bands.first().rate==profile.commission)
        check(valid(config.tenant,version.number))
    }
    fun canDelegate(right:PolicyRight,granted:Set<PolicyRight>)=
        right in granted && right in config.delegations && valid(config.tenant,version.number)
    fun accepts(channel:AutoChannel,used:Long,consent:()->Boolean):Boolean {
        require(used>=0)
        return config.channel==channel && used<config.quota.amount &&
            valid(config.tenant,version.number) && consent() && valid(config.tenant,version.number)
    }
    fun incident(scope:AutoScope,id:String,type:AutoIncidentType,opened:Instant):AutoIncident {
        require(scope.tenant==config.tenant && policyCode(id) && opened.atZone(ZoneId.of(profile.zone)).toLocalDate()==day)
        check(valid(config.tenant,version.number))
        return AutoIncident(scope,id,type,opened,profile.copy(dormant=config.escalation).deadline(opened))
    }
    fun commission(netMinor:Long,currency:String):Long {
        require(currency==profile.currency && netMinor>=0)
        check(valid(config.tenant,version.number))
        var amount=BigDecimal.ZERO
        for((index,band) in config.bands.withIndex()) {
            val ceiling=minOf(netMinor,config.bands.getOrNull(index+1)?.from?.amount?:netMinor)
            if(ceiling>band.from.amount)amount+=(ceiling-band.from.amount).toBigDecimal()*band.rate.amount.toBigDecimal()
        }
        val value=amount.movePointLeft(4).setScale(0,profile.rounding).min(config.cap.amount.toBigDecimal())
        check(valid(config.tenant,version.number))
        return value.longValueExact()
    }
}
