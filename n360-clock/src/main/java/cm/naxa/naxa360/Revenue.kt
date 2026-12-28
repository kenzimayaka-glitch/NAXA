package cm.naxa.naxa360

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

internal enum class RevenueKind(val fr:String,val en:String) {
    FORECAST("Prévision","Forecast"), INVOICE("Facture","Invoice"),
    RECEIPT("Encaissement","Collection"), CREDIT("Avoir","Credit note"),
    REFUND("Remboursement","Refund"), SUBSCRIPTION("Abonnement","Subscription"),
    STOP("Fin d’abonnement","End subscription")
}

internal data class RevenueEntry(
    val kind:RevenueKind, val id:String, val day:String, val amount:String="",
    val currency:String="XAF", val fx:String="1", val tax:String="0", val cost:String="0",
    val link:String="", val annual:Boolean=false
)

internal data class RevenueBalance(val reference:String,val currency:String,val gross:BigDecimal,
    val collected:BigDecimal,val balance:BigDecimal,val inXaf:BigDecimal)
internal data class RevenueReport(
    val forecast:BigDecimal,val billed:BigDecimal,val taxes:BigDecimal,
    val collected:BigDecimal,val costs:BigDecimal,val fxDifference:BigDecimal,
    private val annualBase:BigDecimal,val active:Int,val invoices:List<RevenueBalance>,
    val events:Int
){
    val monthly:BigDecimal=annualBase.divide(BigDecimal("12"),2,RoundingMode.HALF_UP)
    val annual:BigDecimal=annualBase.setScale(2,RoundingMode.HALF_UP)
    val gross:BigDecimal=billed+taxes
    val margin:BigDecimal=billed-costs
    val marginPercent:BigDecimal?=if(billed.signum()<=0)null
        else margin.movePointRight(2).divide(billed,2,RoundingMode.HALF_UP)
    val due=invoices.filter{it.balance.signum()>0}.sumOf{it.inXaf}
    val refundable=invoices.filter{it.balance.signum()<0}.sumOf{it.inXaf.negate()}
}

internal fun BigDecimal.revenueText(english:Boolean):String{
    val raw=stripTrailingZeros().toPlainString()
    return if(english)raw else raw.replace('.',',')
}

private fun String.revenueKey()=trim().uppercase(Locale.ROOT)
private fun BigDecimal.roundFor(n:Int)=setScale(n,RoundingMode.HALF_UP)

// Balance movements are cumulative. Recompute the tax on the remaining
// taxable base to prevent a series of credits from stranding a minor unit.
private class RevenueBill(val currency:String,val rate:BigDecimal,val tax:BigDecimal,
    var base:BigDecimal,var cost:BigDecimal){
    var paid=BigDecimal.ZERO
    val gross get()=base+(base*tax).movePointLeft(2).roundFor(if(currency=="XAF")0 else 2)
    fun value(amount:BigDecimal)=(amount*rate).roundFor(0)
    fun balance(id:String)=RevenueBalance(id,currency,gross,paid,gross-paid,value(gross)-value(paid))
}

// A scenario has no transport or accounting side effects. Flows cover the
// selected month. Invoices and recurring contracts carry forward at month end.
internal fun revenueReport(entries:List<RevenueEntry>,month:YearMonth,english:Boolean=false):RevenueReport{
    fun tr(fr:String,en:String)=if(english)en else fr
    fun decimal(raw:String,scale:Int):BigDecimal{
        val value=raw.trim().replace(',','.')
        require(value.matches(Regex("[0-9]{1,12}([.][0-9]{1,6})?"))){
            tr("Montant ou taux invalide.","Invalid amount or rate.")
        }
        val result=value.toBigDecimal()
        require(result.scale()<=scale){tr("Trop de décimales.","Too many decimal places.")}
        return result
    }
    val zero=BigDecimal.ZERO
    val ids=mutableSetOf<String>()
    val plans=mutableMapOf<String,String>()
    val bills=linkedMapOf<String,RevenueBill>()
    val recurring=mutableMapOf<String,BigDecimal>()
    var forecast=zero
    var billed=zero
    var taxes=zero
    var costs=zero
    var collected=zero
    var fxDifference=zero
    var previous=LocalDate.MIN
    var count=0
    require(entries.size<=100){tr("Limite de 100 opérations.","Limit of 100 entries.")}
    for(row in entries){
        val id=row.id.revenueKey()
        val link=row.link.revenueKey()
        require(id.matches(Regex("[A-Z0-9][A-Z0-9._/-]{0,39}")) && ids.add(id)){
            tr("Référence invalide ou déjà utilisée.","Invalid or duplicate reference.")
        }
        val day=runCatching{calendarDay(row.day)}.getOrNull()
        require(day!=null && day>=previous){tr("Saisissez les dates dans l’ordre chronologique.","Enter dates in chronological order.")}
        previous=day
        if(day>month.atEndOfMonth())continue
        val current=YearMonth.from(day)==month
        if(current)count++
        if(row.kind==RevenueKind.STOP){
            require(recurring.remove(link)!=null){tr("Abonnement actif introuvable.","Active subscription not found.")}
            continue
        }
        val unit=row.currency
        require(unit in setOf("XAF","EUR","USD")){tr("Devise inconnue.","Unknown currency.")}
        val scale=if(unit=="XAF")0 else 2
        val amount=decimal(row.amount,scale)
        require(amount.signum()>0){tr("Le montant doit être positif.","Enter a positive amount.")}
        val rate=if(row.kind==RevenueKind.CREDIT)
            requireNotNull(bills[link]){tr("Facture introuvable.","Invoice not found.")}.rate
            else decimal(row.fx,6)
        require(rate.signum()>0 && (unit!="XAF" || rate.compareTo(BigDecimal.ONE)==0)){
            tr("Taux positif requis. En XAF, utilisez 1.","Use a positive rate. For XAF use 1.")
        }
        fun converted(value:BigDecimal)=(value*rate).roundFor(0)
        when(row.kind){
            RevenueKind.FORECAST->{
                plans[id]=unit
                if(current)forecast+=converted(amount)
            }
            RevenueKind.SUBSCRIPTION->{
                recurring[id]=amount*rate*(if(row.annual)BigDecimal.ONE else BigDecimal("12"))
            }
            RevenueKind.INVOICE->{
                require(link.isEmpty() || plans.remove(link)==unit){
                    tr("Prévision absente, déjà facturée ou devise différente.","Missing forecast, already invoiced or currency mismatch.")
                }
                val tax=decimal(row.tax,4)
                require(tax<=BigDecimal("100")){tr("Taxe de 0 à 100 %.","Tax must be 0–100%.")}
                val bill=RevenueBill(unit,rate,tax,amount,decimal(row.cost,scale))
                bills[id]=bill
                if(current){
                    billed+=bill.value(amount)
                    taxes+=bill.value(bill.gross)-bill.value(amount)
                    costs+=bill.value(bill.cost)
                }
            }
            RevenueKind.CREDIT,RevenueKind.RECEIPT,RevenueKind.REFUND->{
                val bill=requireNotNull(bills[link]){tr("Facture introuvable.","Invoice not found.")}
                require(unit==bill.currency){tr("Reprenez la devise de la facture.","Use the invoice currency.")}
                if(row.kind==RevenueKind.CREDIT){
                    val reversal=decimal(row.cost,scale)
                    require(amount<=bill.base && reversal<=bill.cost){
                        tr("L’avoir dépasse le solde HT ou le coût.","Credit exceeds remaining net amount or cost.")
                    }
                    val initial=bill.value(bill.base)
                    val gross=bill.value(bill.gross)
                    val cost=bill.value(bill.cost)
                    bill.base-=amount
                    bill.cost-=reversal
                    if(current){
                        val adjustment=bill.value(bill.base)-initial
                        billed+=adjustment
                        taxes+=bill.value(bill.gross)-gross-adjustment
                        costs+=bill.value(bill.cost)-cost
                    }
                }else{
                    val payment=if(row.kind==RevenueKind.RECEIPT)amount else -amount
                    val due=bill.gross-bill.paid
                    require(if(payment.signum()>0)payment<=due else payment>=due){
                        tr("Le règlement dépasse le montant dû ou à rembourser.","Amount exceeds the outstanding balance or refund due.")
                    }
                    val previousPaid=bill.value(bill.paid)
                    bill.paid+=payment
                    if(current){
                        collected+=converted(payment)
                        fxDifference+=converted(payment)-(bill.value(bill.paid)-previousPaid)
                    }
                }
            }
            RevenueKind.STOP->error("Unreachable")
        }
    }
    return RevenueReport(forecast,billed,taxes,collected,costs,fxDifference,
        recurring.values.fold(zero,BigDecimal::add),recurring.size,
        bills.map{(id,bill)->bill.balance(id)},count)
}
