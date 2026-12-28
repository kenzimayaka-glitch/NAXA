package cm.naxa.naxa360

import java.time.LocalDate

// The portfolio is the assignment of a specific team in a site.
// Resolve every version from the same office, never accept a caller-supplied rate.
internal fun PolicyOffice.comparePortfolio(
    session:String, partition:PerfPartition, team:String, currency:String,
    sales:List<PerfSale>, effectiveDates:List<LocalDate>
):List<PerfCommission> = synchronized(this) {
    val scope=PolicyScope(partition.tenant,partition.site,team,partition.portfolio)
    val approved=effectiveDates.map { date ->
        val version=requireNotNull(resolve(session,scope,date))
        require(version.profile.currency==currency && version.controller!=null && version.reviewer!=null)
        (version.id+"#"+version.version) to version.profile
    }
    val rates=approved.toMap()
    val result=perfComparePolicies(partition,currency,sales,approved.map { it.first }) { key,minor ->
        rates.getValue(key).commissionFor(minor)
    }
    effectiveDates.forEach { resolve(session,scope,it) }
    result
}
