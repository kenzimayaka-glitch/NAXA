package cm.naxa.naxa360

import org.json.JSONObject
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class PersonalReceiptTest{
    private val actor="00000000-0000-4000-8000-000000000001"
    private val site="00000000-0000-4000-8000-000000000002"
    private val date=calendarDay("2026-12-25")
    private val stamp="2026-12-25T12:00:00+00:00"
    private val now=Instant.parse(stamp).toEpochMilli()
    @Test fun ownEditionOnlyAndNoCompanyReader(){
        fun open(role:String,edition:String)=PersonalAccess.from(JSONObject().put("actor",actor).put("site",site)
            .put("today",date.toString()).put("role",role).put("edition",edition).put("acceptedAt",stamp)
            .put("expiresAt",now+900000L),actor,"fixture",now+400000L,now)
        assertEquals(now+400000L,open("personal-owner",PERSONAL_EDITION).expiry)
        assertTrue(runCatching{open("indicator-reader",PERSONAL_EDITION)}.isFailure)
        assertTrue(runCatching{open("personal-owner",ORG_EDITION)}.isFailure)
    }
    @Test fun privateReportMustMatchTheDatesAmountsOwnerAndRevision(){
        val record=PersonalEdit("Dossiers","unités","4","3").encoded(0,actor).put("revision",1).put("at",stamp)
        val stats=JSONObject().put("bps","7500").put("excess","0").put("remaining","1").put("attained",false)
        val response=JSONObject().put("day",date.toString()).put("today",date.toString()).put("actor",actor)
            .put("site",site).put("history",JSONArray().put(record)).put("revision",1)
            .put("days",JSONArray().put(date.toString())).put("metrics",stats)
        fun report()=PersonalDay.decode(response,actor,site,date)
        assertEquals(1,report().revision)
        stats.put("bps","7400")
        assertTrue(runCatching{report()}.isFailure)
        record.put("actual",JSONObject.NULL)
        response.put("metrics",JSONObject.NULL)
        assertNull(report().latest?.values?.actual)
        for((key,bad) in listOf("actor" to site,"site" to actor,"day" to "2026-12-24")){
            val prior=response.get(key)
            response.put(key,bad)
            assertTrue(runCatching{report()}.isFailure)
            response.put(key,prior)
        }
        response.put("revision",3)
        assertTrue(runCatching{report()}.isFailure)
    }
}
