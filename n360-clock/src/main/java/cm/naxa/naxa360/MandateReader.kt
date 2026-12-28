package cm.naxa.naxa360

import java.time.Instant
import org.json.JSONObject

internal data class ProducerPoint(val id:String,val latitude:Double,val longitude:Double,val value:Long)
internal data class ProducerSlice(val mandate:OrgMandate,val lens:PerfLens,val source:String,val asOf:Instant,
    val points:List<ProducerPoint>) {
    val total get()=points.fold(0L){a,b->Math.addExact(a,b.value)}
}

internal val PerfLens.producer:String get()=when(this) {
    PerfLens.INDIVIDUAL->"journal"
    PerfLens.TEAM->"staff"
    PerfLens.HIERARCHY->"directory"
    PerfLens.GEOGRAPHY->"territories"
    PerfLens.TIME->"calendar"
    PerfLens.PRODUCT->"catalog"
    PerfLens.FINANCE->"billing"
    PerfLens.COMPARISON->"benchmark"
    PerfLens.FORECAST->"pipeline"
    PerfLens.CORRECTION->"audit"
    PerfLens.CLIENT->"crm"
    PerfLens.COMPENSATION->"commissions"
}

// Only the authenticated transport can issue a receipt. Keep the proof and generation
// bound to one exact principal. Check again after loading before disclosing a snapshot.
internal class MandateReader(private val receipt:JSONObject,
    private val request:(String,JSONObject)->Pair<Int,JSONObject?>) {
    private val generation=receipt.getInt("generation")
    private val proof=receipt.getString("proof")
    val mandate:OrgMandate
    @Volatile private var stopped=false
    init {
        val role=OrgRole.valueOf(receipt.getString("role"))
        val rights=when(role) {
            OrgRole.ANALYST->setOf(OrgRight.SELF)
            OrgRole.AUDITOR->setOf(OrgRight.SELF,OrgRight.AUDIT)
            OrgRole.DIRECTOR->setOf(OrgRight.SELF,OrgRight.DETAIL)
            else->error("Unknown mandate")
        }
        require(generation>0 && proof.isNotBlank() && receipt.getLong("served")<receipt.getLong("expires"))
        mandate=OrgMandate(OrgScope(receipt.getString("org"),receipt.getString("site")),receipt.getString("actor"),
            role,Instant.ofEpochMilli(receipt.getLong("expires")),rights)
    }
    private fun context()=JSONObject().put("org",mandate.scope.organization).put("site",mandate.scope.site)
        .put("actor",mandate.actor).put("role",mandate.role.name)
    private fun verify(reply:JSONObject) {
        check(!stopped && reply.getString("org")==mandate.scope.organization && reply.getString("site")==mandate.scope.site &&
            reply.getString("actor")==mandate.actor && reply.getString("role")==mandate.role.name &&
            reply.getString("proof")==proof && reply.getInt("generation")==generation &&
            reply.getLong("served")<mandate.until.toEpochMilli())
    }
    fun disconnect(){stopped=true}
    fun checkRemote():Boolean {
        if(stopped)return false
        return runCatching {
            val result=request("check",context())
            if(result.first==401 || result.first==403)stopped=true
            check(result.first==200)
            val data=checkNotNull(result.second)
            verify(data)
            check(data.getLong("expires")==mandate.until.toEpochMilli())
            true
        }.getOrDefault(false)
    }
    fun read(lens:PerfLens,maxAgeMs:Long):ProducerSlice {
        check(maxAgeMs>=0 && mandate.permits(OrgRight.DETAIL) && checkRemote())
        val reply=request("producer",context().put("lens",lens.name).put("source",lens.producer))
        check(reply.first==200)
        val data=checkNotNull(reply.second)
        verify(data)
        check(data.getString("lens")==lens.name && data.getString("source")==lens.producer)
        val stamp=data.getLong("asOf")
        check(Math.subtractExact(data.getLong("served"),stamp) in 0L..maxAgeMs)
        val rows=data.getJSONArray("rows")
        require(rows.length() in 1..500)
        val points=List(rows.length()) { i->
            val point=rows.getJSONObject(i)
            ProducerPoint(point.getString("id"),point.getDouble("lat"),point.getDouble("lon"),point.getLong("amount"))
        }
        require(points.all { policyCode(it.id) && it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0 })
        require(points.distinctBy { it.id }.size==points.size)
        val result=ProducerSlice(mandate,lens,lens.producer,Instant.ofEpochMilli(stamp),points)
        check(checkRemote())
        return result
    }
}
