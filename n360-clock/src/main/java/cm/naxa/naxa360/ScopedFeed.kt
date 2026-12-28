package cm.naxa.naxa360

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant
import java.util.Collections

internal data class FeedGrant(val partition:PerfPartition,val subject:String,val source:String,val generation:Long,
    val expires:Instant,val canPost:Boolean=false)
internal data class FeedItem(val partition:PerfPartition,val source:String,val key:String,val at:Instant,
    val currency:String,val minor:Long,val refundOf:String?=null) {
    init {
        require(policyCode(key) && policyCode(source) && minor>0 && currency.matches(Regex("[A-Z]{3}")))
        require(refundOf==null || policyCode(refundOf) && key!=refundOf)
    }
}
internal data class FeedBatch(val partition:PerfPartition,val source:String,val captured:Instant,val items:List<FeedItem>)
internal data class FeedBalance(val captured:Instant,val sales:Long,val returned:Long,val pending:List<FeedItem>,
    val timeline:List<FeedItem>) {
    val net get()=Math.subtractExact(sales,returned)
}

// Always recompute from the canonical snapshot, including refunds received before their sale.
internal class ScopedFeed(private val lookup:(String)->FeedGrant?,private val now:()->Instant) {
    fun requireGrant(session:String,partition:PerfPartition,source:String,write:Boolean=false):FeedGrant {
        val grant=checkNotNull(lookup(session))
        check(grant.partition==partition && grant.source==source && grant.subject.isNotBlank())
        check(grant.expires>now() && (!write || grant.canPost))
        return grant
    }
    fun read(session:String,partition:PerfPartition,source:String,currency:String,maxAge:Duration,
             fetch:()->FeedBatch):FeedBalance {
        val ticket=requireGrant(session,partition,source)
        require(!maxAge.isNegative && currency.matches(Regex("[A-Z]{3}")))
        val batch=fetch()
        require(batch.partition==partition && batch.source==source)
        val rows=linkedMapOf<String,FeedItem>()
        for(item in batch.items) {
            require(item.partition==partition && item.source==source && item.currency==currency && item.at<=batch.captured)
            val prior=rows.put(item.key,item)
            require(prior==null || prior==item)
        }
        val sorted=rows.values.sortedWith(compareBy<FeedItem> { it.at }.thenBy { it.key })
        val pending=mutableListOf<FeedItem>()
        val applied=mutableMapOf<String,Long>()
        var gross=0L
        var refunds=0L
        for(item in sorted) {
            val target=item.refundOf
            if(target==null) gross=Math.addExact(gross,item.minor)
            else {
                val sale=rows[target]
                if(sale==null) { pending+=item; continue }
                require(sale.refundOf==null && sale.at<=item.at)
                val total=Math.addExact(applied[target]?:0L,item.minor)
                require(total<=sale.minor)
                applied[target]=total
                refunds=Math.addExact(refunds,item.minor)
            }
        }
        val age=Duration.between(batch.captured,now())
        check(!age.isNegative && age<=maxAge)
        check(ticket==requireGrant(session,partition,source))
        return FeedBalance(batch.captured,gross,refunds,Collections.unmodifiableList(pending),Collections.unmodifiableList(sorted))
    }
}

internal data class RenewalShare(val seller:Long,val supervisor:Long) {
    val total get()=Math.addExact(seller,supervisor)
}
internal data class RenewalStatement(val original:RenewalShare,val revised:RenewalShare,val variance:RenewalShare)

// Statement-only reconciliation. The seller receives any indivisible residual unit.
internal fun FeedBalance.reconcileRenewal(sellerBps:Int,rateBps:Int,recorded:RenewalShare):RenewalStatement {
    require(sellerBps in 0..10000 && rateBps in 0..10000 && pending.isEmpty())
    require(recorded.seller>=0 && recorded.supervisor>=0 && net>=0)
    fun fraction(base:Long,bps:Int)=BigDecimal.valueOf(base).multiply(bps.toBigDecimal())
        .movePointLeft(4).setScale(0,RoundingMode.HALF_UP).longValueExact()
    fun split(amount:Long):RenewalShare {
        val pot=fraction(amount,rateBps)
        val manager=fraction(pot,10000-sellerBps)
        return RenewalShare(pot-manager,manager)
    }
    val next=split(net)
    return RenewalStatement(split(sales),next,RenewalShare(next.seller-recorded.seller,next.supervisor-recorded.supervisor))
}
