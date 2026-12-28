package cm.naxa.naxa360

import java.time.Duration
import java.time.Instant
import org.json.JSONObject

// Read-only adapter for an authenticated snapshot. An assertion of signature is
// evidence from the configured authority, never a document signature generated here.
internal class CrmReceiptReader(private val actor:CrmIdentity,private val now:()->Instant,
    private val trusted:(CrmIdentity,CrmOffer)->Boolean,private val fetch:(JSONObject)->JSONObject) {
    fun load(offer:CrmOffer,maxAge:Duration):CrmDeal {
        require(actor.scope==offer.party.scope && trusted(actor,offer) && !maxAge.isNegative)
        val request=JSONObject().put("tenant",actor.scope.organization).put("party",offer.party.id)
            .put("quote",offer.reference).put("revision",offer.version)
        val data=fetch(request)
        val captured=Instant.ofEpochMilli(data.getLong("captured"))
        fun valid():Boolean {
            val age=Duration.between(captured,now())
            return !age.isNegative && age<=maxAge && trusted(actor,offer)
        }
        check(valid())
        val scope=OrgScope(data.getString("tenant"),data.getString("site"))
        val matched=CrmOffer(CrmKey(scope,data.getString("party")),data.getString("quote"),
            data.getInt("revision"),data.getString("product"),data.getString("currency"),
            data.getLong("price"),data.getInt("units"),data.getLong("discount"))
        check(matched==offer)
        val rows=data.getJSONArray("events")
        require(rows.length()<=1024)
        val receipts=List(rows.length()) { i ->
            val row=rows.getJSONObject(i)
            val at=Instant.ofEpochMilli(row.getLong("at"))
            require(at<=captured)
            CrmProof(offer,CrmAction.valueOf(row.getString("action")),row.getString("source"),
                row.getString("reference"),at,row.getLong("amount"))
        }
        return CrmDeal.fromReceipt(actor,offer,receipts,::valid)
    }
}
