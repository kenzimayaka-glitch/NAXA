package cm.naxa.naxa360

import org.junit.Assert.*
import org.junit.Test

class CockpitScopeRegressionTest {
    private fun request(unit: String) = CockpitPreviewRead.Request(
        "tenant-a", CockpitReadState.Type.SCORE, "actor", mapOf("unitId" to unit),
        "2026-12-21T08:00:00.000Z"
    )

    @Test fun anotherTenantNeverReachesThePort() {
        val result = CockpitPreviewRead.load({ error("Unexpected request") }, "tenant-b", request("one"))
        assertEquals(CockpitReadState.Status.ACCESS_DENIED, result.status)
        assertNull(result.value)
    }

    @Test fun changingUnitInvalidatesAnOtherwiseValidScore() {
        val port = CockpitPreviewRead.Port {
            CockpitPreviewRead.Reply(request("one"), 200, mapOf(
                "status" to "PREVIEW", "policyId" to "policy", "policyVersion" to 1,
                "calculation" to mapOf("status" to "OK", "scoreBps" to "17")
            ))
        }
        assertEquals("0,17 %", CockpitPreviewRead.load(port, "tenant-a", request("one")).value)
        val stale = CockpitPreviewRead.load(port, "tenant-a", request("two"))
        assertEquals(CockpitReadState.Status.SERVICE_UNAVAILABLE, stale.status)
        assertNull(stale.value)
    }
}
