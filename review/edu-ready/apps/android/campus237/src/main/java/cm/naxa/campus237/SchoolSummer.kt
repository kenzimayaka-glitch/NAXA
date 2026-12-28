package cm.naxa.campus237

import java.time.Instant
import java.time.ZoneId

// The school summer is half-open in Douala. Never extend an entitlement
// or infer a renewal from the display. Training passes retain their own dates.
internal fun schoolSummer(now:Long,end:Long):Boolean {
    if(now<0 || end<=now || end>253402300799999L)return false
    val zone=ZoneId.of("Africa/Douala")
    val from=Instant.ofEpochMilli(now).atZone(zone)
    val last=Instant.ofEpochMilli(end-1).atZone(zone)
    return from.monthValue in 7..9 && last.monthValue in 7..9 && from.year==last.year
}
