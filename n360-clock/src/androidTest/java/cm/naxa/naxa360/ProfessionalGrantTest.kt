package cm.naxa.naxa360

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class ProfessionalGrantTest {
    private val actor="00000000-0000-4000-8000-000000000001"
    private val site="00000000-0000-4000-8000-000000000002"
    private val org="00000000-0000-4000-8000-000000000003"
    private val other="00000000-0000-4000-8000-000000000004"
    private val stamp="2026-12-25T11:00:00.000Z"
    private val now=Instant.parse("2026-12-25T12:00:00Z").toEpochMilli()
    private fun receipt()=JSONObject().put("actor",actor).put("organization",org).put("site",site)
        .put("subject","agent").put("role","indicator-reader").put("edition",ORG_EDITION)
        .put("acceptedAt","2026-12-25T12:00:00.000Z").put("expiresAt",now+900000L)
        .put("asOf",stamp).put("indicators",JSONArray(listOf("score","target","commission","lifecycle")))
    private fun open(body: JSONObject=receipt(), token: String="fixture", expiration: Long=now+900000L)=
        OrganizationAccess.from(body,actor,site,token,expiration,now)

    @Test fun identityHasStrictTimeAndRejectsAnonymousSessions() {
        fun auth(expiry: Any, anonymous: Any=false)=JSONObject().put("expires_at",expiry)
            .put("user",JSONObject().put("id",actor).put("is_anonymous",anonymous))
        val seconds=now/1000+45
        assertEquals(actor to now+45000L,verifiedIdentity(auth(seconds).put("extra","metadata"),now))
        for (invalid in listOf(auth(seconds,true),auth(seconds,"false"),auth(now/1000),
            auth(seconds.toString()),auth(seconds.toDouble()),auth(Long.MAX_VALUE),
            auth(seconds).put("user",JSONObject().put("id","00000000-0000-0000-0000-000000000000")))) {
            assertTrue(runCatching { verifiedIdentity(invalid,now) }.isFailure)
        }
    }

    @Test fun receiptRejectsAmbiguousScopeAndInvalidTiming() {
        for (body in listOf(receipt().put("personal",true),receipt().put("tenantId",other),
            receipt().put("asOf","2026-12-25T11:00:00Z"),
            receipt().put("asOf","2026-12-25T12:00:00.001Z"),
            receipt().put("expiresAt",now+900001L),receipt().put("expiresAt",(now+45000L).toString()),
            receipt().put("indicators",JSONArray(listOf("SCORE"))))) {
            assertTrue(runCatching { open(body) }.isFailure)
        }
        assertTrue(runCatching { open(expiration=now) }.isFailure)
        for (value in listOf("","invalid header","a,b","x\ny")) {
            assertTrue(runCatching { open(token=value) }.isFailure)
        }
    }

    @Test fun requestMustBelongToTheExactReceipt() {
        val grant=open()
        val request=grant.requests().first()
        val envelope=grant.payload(request).getJSONObject("p")
        assertEquals(org,envelope.getString("organization"))
        assertEquals(site,envelope.getJSONObject("scope").getString("unitId"))
        assertEquals(site,envelope.getString("site"))
        assertEquals("score",envelope.getString("type"))
        assertEquals("agent",envelope.getString("subjectId"))
        assertEquals(stamp,envelope.getString("asOf"))
        assertEquals(6,envelope.length())
        envelope.put("site",other)
        assertEquals(site,grant.payload(request).getJSONObject("p").getString("site"))
        for (foreign in listOf(open(),open(receipt().put("organization",other)))) {
            assertTrue(runCatching { grant.payload(foreign.requests().first()) }.isFailure)
        }
    }

    @Test fun closedProjectionRejectsExtraAttributesAndCrossedContexts() {
        val grant=open()
        val context=mapOf("type" to "score","tenantId" to org,"subjectId" to "agent",
            "factCount" to 1,"asOf" to stamp)
        val calculation=mapOf("status" to "OK","scoreBps" to "8200")
        val base=mapOf<String,Any?>("status" to "PREVIEW","context" to context,
            "scope" to mapOf("unitId" to site),"calculation" to calculation,"policyId" to "policy","policyVersion" to 1)
        val score=grant.requests().first()
        assertTrue(grant.accepts(score,base))
        assertTrue(grant.accepts(score,mapOf("status" to "DATA_UNAVAILABLE")))
        for ((field,value) in listOf("actor" to actor,"tenantId" to other,"subjectId" to "other",
            "type" to "target","asOf" to "2026-12-25T11:00:00.001Z")) {
            assertFalse(grant.accepts(score,base+("context" to (context+(field to value)))))
        }
        assertFalse(grant.accepts(score,base+("scope" to mapOf("unitId" to other))))
        assertFalse(grant.accepts(score,base+("organization" to other)))
        assertFalse(grant.accepts(score,base+("calculation" to (calculation+("currency" to "XAF")))))
        assertFalse(grant.accepts(score,base+("status" to "DATA_UNAVAILABLE")))
        assertFalse(grant.accepts(open().requests().first(),base))
        val values=listOf(
            mapOf("met" to false,"achievementBps" to "5000","remaining" to 2),
            mapOf("amountMinor" to "120","currency" to "XAF"),
            mapOf("elapsedDays" to 3,"state" to "active")
        )
        grant.requests().drop(1).forEachIndexed { i,request ->
            val ctx=context+("type" to listOf("target","commission","lifecycle")[i])
            val body=base+("context" to ctx)+("calculation" to (values[i]+("status" to "OK")))
            assertTrue(grant.accepts(request,if(i==0) body+("direction" to "higher") else body))
        }
    }

    @Test fun revokedOrReplacedBindingsDenyOldRequestsWithoutNetwork() {
        val app=SessionApplication()
        val grant=open()
        fun install()=app.connect("test-only",System.currentTimeMillis()+60000L,org,
            grant.requests(),"http://127.0.0.1:17863")
        try {
            install()
            val first=requireNotNull(app.cockpit.value)
            app.disconnect()
            assertNull(app.cockpit.value)
            assertEquals(401,first.port.preview(first.request).httpStatus)
            install()
            val second=requireNotNull(app.cockpit.value)
            assertEquals(401,first.port.preview(first.request).httpStatus)
            assertSame(second,app.cockpit.value)
            assertEquals(403,second.port.preview(open().requests().first()).httpStatus)
        } finally {
            app.disconnect()
        }
    }
}
