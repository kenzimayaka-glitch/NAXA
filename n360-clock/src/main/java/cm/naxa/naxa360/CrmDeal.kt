package cm.naxa.naxa360

import java.time.Instant

internal data class CrmOffer(
    val party:CrmKey,val reference:String,val version:Int,val product:String,val currency:String,
    val priceMinor:Long,val units:Int,val discountMinor:Long
) {
    val grossMinor=Math.multiplyExact(priceMinor,units.toLong())
    val netMinor=Math.subtractExact(grossMinor,discountMinor)
    init {
        require(reference.isNotBlank() && product.isNotBlank() && currency.matches(Regex("[A-Z]{3}")))
        require(priceMinor>0 && units>0 && discountMinor in 0L until grossMinor && version>=1)
    }
}

internal enum class CrmAction { DISCOUNT_APPROVED, SIGNED, AGREED, CREDIT_SALE, INVOICED, ACTIVATED, SUSPENDED, REACTIVATED }
internal enum class CrmService { NOT_ACTIVE, ACTIVE, SUSPENDED }
internal data class CrmProof(
    val offer:CrmOffer,val action:CrmAction,val source:String,val sourceReference:String,
    val at:Instant,val amountMinor:Long
)

internal data class CrmDealView(val offer:CrmOffer,val signature:String?,val creditSale:String?,
    val invoice:String?,val service:CrmService,val stage:DealStep)

// Projects externally attested business events only. It never creates a signature,
// grants credit, issues an invoice or provisions the customer account.
internal class CrmDeal(
    private val owner:CrmIdentity,
    private val eligible:(CrmIdentity,CrmOffer)->Boolean = { _,_->false },
    private val confirmed:(CrmProof)->Boolean = { false }
) {
    private var quote:CrmOffer?=null
    private val history=mutableListOf<CrmProof>()
    private fun checkScope(offer:CrmOffer) {
        if(owner.scope!=offer.party.scope || owner.agent.isBlank() ||
            !runCatching { eligible(owner,offer) }.getOrDefault(false)) throw SecurityException("Offer unavailable")
    }
    private fun current()=requireNotNull(quote).also { checkScope(it) }
    private fun events(offer:CrmOffer)=history.filter { it.offer==offer }
    private fun service(events:List<CrmProof>)=when(events.lastOrNull {
        it.action in setOf(CrmAction.ACTIVATED,CrmAction.SUSPENDED,CrmAction.REACTIVATED)
    }?.action) {
        CrmAction.ACTIVATED,CrmAction.REACTIVATED -> CrmService.ACTIVE
        CrmAction.SUSPENDED -> CrmService.SUSPENDED
        else -> CrmService.NOT_ACTIVE
    }

    companion object {
        // Restore only the authenticated revision. No earlier offers are inferred.
        fun fromReceipt(owner:CrmIdentity,offer:CrmOffer,receipts:List<CrmProof>,current:()->Boolean):CrmDeal {
            val verified=receipts.toList()
            val deal=CrmDeal(owner,{who,value -> who===owner && value==offer && current()},{it in verified})
            deal.checkScope(offer)
            deal.quote=offer
            verified.forEach { deal.accept(it) }
            deal.checkScope(offer)
            return deal
        }
    }

    @Synchronized fun revise(offer:CrmOffer) {
        checkScope(offer)
        val previous=quote
        if(previous==null) require(offer.version==1) else {
            require(offer.reference==previous.reference && offer.party==previous.party &&
                offer.version==Math.incrementExact(previous.version))
            require(events(previous).none { it.action==CrmAction.AGREED })
        }
        quote=offer
    }

    @Synchronized fun accept(event:CrmProof):Boolean {
        val offer=current()
        require(event.offer==offer && event.source.isNotBlank() && event.sourceReference.isNotBlank())
        require(event.amountMinor==offer.netMinor)
        if(!runCatching { confirmed(event) }.getOrDefault(false)) throw SecurityException("Unconfirmed source")
        val existing=history.firstOrNull { it.source==event.source && it.sourceReference==event.sourceReference }
        if(existing!=null) { require(existing==event); return false }
        val events=events(offer)
        require(events.lastOrNull()?.let { it.at<=event.at }!=false)
        fun has(action:CrmAction)=events.any { it.action==action }
        val state=service(events)
        when(event.action) {
            CrmAction.DISCOUNT_APPROVED -> require(offer.discountMinor>0 && !has(CrmAction.DISCOUNT_APPROVED) &&
                !has(CrmAction.SIGNED))
            CrmAction.SIGNED -> require(!has(CrmAction.SIGNED) && (offer.discountMinor==0L || has(CrmAction.DISCOUNT_APPROVED)))
            CrmAction.AGREED -> require(has(CrmAction.SIGNED) && !has(CrmAction.AGREED))
            CrmAction.CREDIT_SALE -> require(has(CrmAction.AGREED) && !has(CrmAction.CREDIT_SALE))
            CrmAction.INVOICED -> require(has(CrmAction.CREDIT_SALE) && !has(CrmAction.INVOICED) &&
                event.sourceReference!=offer.reference)
            CrmAction.ACTIVATED -> require(has(CrmAction.CREDIT_SALE) && state==CrmService.NOT_ACTIVE)
            CrmAction.SUSPENDED -> require(state==CrmService.ACTIVE)
            CrmAction.REACTIVATED -> require(state==CrmService.SUSPENDED)
        }
        checkScope(offer)
        history.add(event)
        return true
    }

    @Synchronized fun view():CrmDealView {
        val offer=current()
        val events=events(offer)
        fun ref(action:CrmAction)=events.singleOrNull { it.action==action }?.sourceReference
        val sale=ref(CrmAction.CREDIT_SALE)
        return CrmDealView(offer,ref(CrmAction.SIGNED),sale,ref(CrmAction.INVOICED),service(events),
            if(sale==null) DealStep.OFFER else DealStep.CUSTOMER)
    }
}
