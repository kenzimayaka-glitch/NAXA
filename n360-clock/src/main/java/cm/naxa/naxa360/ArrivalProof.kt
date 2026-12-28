package cm.naxa.naxa360

import java.time.Instant
import java.time.ZoneId

// Never associate by an unverified display label. The host must attest that
// the visit belongs to this exact organization, assignment, lead and seller.
internal fun OrgOffice.arrivalFor(m:OrgMandate,report:OrgReport,round:FieldRound,zone:ZoneId,
    lookup:(OrgMandate,OrgReport)->BookKey?):Instant? {
    if(report.author!=m.actor || !live(m))return null
    if(myReports(m,report.day).none { it===report })return null
    val visit=lookup(m,report)?:return null
    val whenSeen=round.evidence(m.actor,visit)?.captured?:return null
    if(whenSeen.atZone(zone).toLocalDate()!=report.day || !live(m))return null
    return whenSeen.takeIf { lookup(m,report)===visit && myReports(m,report.day).any { it===report } && live(m) }
}
