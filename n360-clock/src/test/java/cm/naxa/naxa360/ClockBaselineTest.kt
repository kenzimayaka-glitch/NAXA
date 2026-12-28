package cm.naxa.naxa360

import org.json.JSONObject
import org.json.JSONArray
import org.junit.Test
import org.junit.Assert.*
import java.time.Instant

class ClockBaselineTest {
    @Test fun releaseRejectsFreshReceiptWhenPhoneIs84sBehind() {
        val actor="00000000-0000-4000-8000-000000000001"
        val site="00000000-0000-4000-8000-000000000002"
        val stamp="2026-12-25T12:00:00.000Z"
        val issued=Instant.parse(stamp).toEpochMilli()
        val payload=JSONObject().put("actor",actor).put("site",site)
            .put("organization","00000000-0000-4000-8000-000000000003")
            .put("subject","agent").put("role","indicator-reader").put("edition",ORG_EDITION)
            .put("acceptedAt",stamp).put("expiresAt",issued+900000L)
            .put("indicators",JSONArray().put("score")).put("asOf",stamp)
        fun receive(now:Long)=OrganizationAccess.from(payload,actor,site,"fixture",issued+3600000,now)
        assertEquals(site,receive(issued).site)
        assertTrue(runCatching { receive(issued-84000L) }.isFailure)
        assertTrue(runCatching { receive(issued+900001L-84000L) }.isSuccess)
        assertTrue(runCatching { receive(issued+850000L+84000L) }.isFailure)
    }
}
