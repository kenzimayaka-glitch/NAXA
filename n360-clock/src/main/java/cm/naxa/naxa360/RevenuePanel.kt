package cm.naxa.naxa360

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import java.time.YearMonth
import java.time.ZoneId

@Composable
internal fun RevenuePanel(english:Boolean){
    fun tr(fr:String,en:String)=if(english)en else fr
    var open by remember{mutableStateOf(false)}
    OutlinedButton(onClick={open=!open},modifier=Modifier.testTag("revenue-open")){
        Text(if(open)tr("Fermer la simulation de revenus","Close revenue simulation")
            else tr("Revenus et rentabilité","Revenue and profitability"))
    }
    if(!open)return
    val entries=remember{mutableStateListOf<RevenueEntry>()}
    var period by remember{mutableStateOf(YearMonth.now(ZoneId.of("Africa/Douala")).toString())}
    val month=runCatching{YearMonth.parse(period).also{require(it.year in 1..9999)}}.getOrNull()
    var kind by remember{mutableStateOf(RevenueKind.FORECAST)}
    var error by remember{mutableStateOf("")}
    var show by remember{mutableStateOf(false)}
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(10.dp)){
        Text(tr("Scénario personnel temporaire. La fermeture efface les données. Aucun paiement, facture officielle ou envoi.",
            "Temporary personal scenario. Closing clears the data. No payment, official invoice or transmission."))
        RevenueField("month",tr("Mois étudié · AAAA-MM","Reporting month · YYYY-MM"),period){
            period=it.take(7);error=""
        }
        if(month==null)Text(tr("Mois invalide.","Invalid month."),color=MaterialTheme.colorScheme.error)
        else {
            val report=revenueReport(entries,month,english)
            if(report.events==0 && report.invoices.isEmpty() && report.active==0)
                Text(tr("Aucune opération sur ce périmètre.","No entries in scope."),Modifier.testTag("revenue-empty"))
            else RevenueSummary(report,english)
        }
        if(entries.isNotEmpty()){
            TextButton(onClick={show=!show},modifier=Modifier.testTag("revenue-details")){
                Text(tr("Journal du scénario","Scenario journal")+" · "+entries.size)
            }
            if(show){
                for(row in entries){
                    val title=if(english)row.kind.en else row.kind.fr
                    Text(row.day+" · "+title+" "+row.id+" "+row.link)
                    if(row.kind!=RevenueKind.STOP){
                        val rate=if(row.kind==RevenueKind.CREDIT)tr("cours de la facture","invoice FX")
                            else "FX "+row.fx
                        Text(row.amount+" "+row.currency+" · "+rate)
                        if(row.kind==RevenueKind.INVOICE)Text(tr("Taxe ","Tax ")+row.tax+" %")
                        if(row.kind==RevenueKind.INVOICE || row.kind==RevenueKind.CREDIT)
                            Text(tr("Coût ","Cost ")+row.cost+" "+row.currency)
                        if(row.kind==RevenueKind.SUBSCRIPTION)
                            Text(if(row.annual)tr("Annuel","Annual") else tr("Mensuel","Monthly"))
                    }
                }
                OutlinedButton(onClick={entries.removeAt(entries.lastIndex);error="";if(entries.isEmpty())show=false},
                    modifier=Modifier.testTag("revenue-undo")){
                    Text(tr("Retirer la dernière opération","Remove last entry"))
                }
            }
        }
        HorizontalDivider()
        Text(tr("Ajouter par ordre chronologique","Add in date order"),
            style=MaterialTheme.typography.titleMedium,modifier=Modifier.semantics{heading()})
        for(pair in RevenueKind.entries.chunked(2)){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                for(option in pair)FilterChip(selected=kind==option,onClick={kind=option;error=""},
                    label={Text(if(english)option.en else option.fr)},
                    modifier=Modifier.weight(1f).testTag("revenue-kind-"+option.name))
            }
        }
        key(kind){
            var id by remember{mutableStateOf("")}
            var day by remember{mutableStateOf("")}
            var link by remember{mutableStateOf("")}
            var amount by remember{mutableStateOf("")}
            var currency by remember{mutableStateOf("XAF")}
            var fx by remember{mutableStateOf("1")}
            var tax by remember{mutableStateOf("0")}
            var cost by remember{mutableStateOf("")}
            var annual by remember{mutableStateOf(false)}
            val credit=kind==RevenueKind.CREDIT
            val invoice=kind==RevenueKind.INVOICE
            val cash=kind==RevenueKind.RECEIPT || kind==RevenueKind.REFUND
            RevenueField("id",tr("Référence unique","Unique reference"),id){id=it;error=""}
            RevenueField("day",tr("Date · AAAA-MM-JJ","Date · YYYY-MM-DD"),day){day=it;error=""}
            if(credit || invoice || cash || kind==RevenueKind.STOP){
                RevenueField("link",when(kind){
                    RevenueKind.STOP->tr("Abonnement à arrêter","Subscription to end")
                    RevenueKind.INVOICE->tr("Prévision liée, facultatif","Linked forecast, optional")
                    else->tr("Facture d’origine","Source invoice")
                },link){link=it;error=""}
            }
            if(kind!=RevenueKind.STOP){
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    for(unit in listOf("XAF","EUR","USD"))FilterChip(selected=currency==unit,
                        modifier=Modifier.testTag("revenue-"+unit),onClick={
                            if(currency!=unit){currency=unit;fx=if(unit=="XAF")"1" else "";error=""}
                        },label={Text(unit)})
                }
                if(credit)Text(tr("L’avoir reprend le taux de change et la taxe de la facture.",
                    "The credit note uses the original invoice tax and exchange rate."))
                else if(currency!="XAF")RevenueField("fx",tr("Cours déclaré en XAF pour 1 ","Quoted XAF per 1 ")+currency,fx){fx=it;error=""}
                if(kind==RevenueKind.SUBSCRIPTION){
                    FilterChip(selected=annual,onClick={annual=!annual},modifier=Modifier.testTag("revenue-annual"),
                        label={Text(if(annual)tr("Montant annuel","Annual amount") else tr("Montant mensuel","Monthly amount"))})
                }
                RevenueField("amount",(if(cash)tr("Montant TTC","Gross amount") else tr("Montant HT","Net amount"))+" · "+currency,amount){
                    amount=it;error=""
                }
                if(invoice)RevenueField("tax",tr("Taxe simulée (%)","Simulated tax (%)"),tax){tax=it;error=""}
                if(invoice || credit)RevenueField("cost",(if(credit)tr("Coût repris","Cost reversed")
                    else tr("Coût direct HT","Direct net cost"))+" · "+currency,cost){cost=it;error=""}
            }
            if(error.isNotEmpty())Text(error,Modifier.testTag("revenue-error").semantics{liveRegion=LiveRegionMode.Polite},
                color=MaterialTheme.colorScheme.error)
            Button(enabled=month!=null,onClick={
                val entry=RevenueEntry(kind,id.trim(),day,amount,currency,fx,tax,cost,link.trim(),annual)
                try{
                    val selected=requireNotNull(month)
                    val date=runCatching{calendarDay(day)}.getOrNull()
                    require(date!=null && YearMonth.from(date)==selected){
                        tr("Choisissez une date du mois étudié.","Choose a date within the reporting month.")
                    }
                    revenueReport(entries+entry,selected,english)
                    entries.add(entry)
                    id="";day="";amount="";cost="";link="";error=""
                }catch(e:IllegalArgumentException){error=e.message?:tr("Vérifiez la saisie.","Check your inputs.")}
            },modifier=Modifier.testTag("revenue-add")){Text(tr("Ajouter au scénario","Add to scenario"))}
        }
    }
}

@Composable
private fun RevenueField(tag:String,label:String,value:String,onChange:(String)->Unit){
    OutlinedTextField(value,{if(it.length<=40)onChange(it)},singleLine=true,label={Text(label)},
        modifier=Modifier.fillMaxWidth().testTag("revenue-"+tag))
}

@Composable
private fun RevenueSummary(report:RevenueReport,english:Boolean){
    fun tr(fr:String,en:String)=if(english)en else fr
    fun amount(value:BigDecimal)=value.revenueText(english)+" XAF"
    ElevatedCard(Modifier.fillMaxWidth()){
        Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(tr("Flux du mois · ","Monthly flows · ")+report.events,style=MaterialTheme.typography.titleMedium,
                modifier=Modifier.semantics{heading()})
            Text(tr("Prévu HT","Forecast net")+" · "+amount(report.forecast),Modifier.testTag("revenue-forecast"))
            Text(tr("Facturé HT après avoirs","Net invoiced after credits")+" · "+amount(report.billed),Modifier.testTag("revenue-billed"))
            Text(tr("Taxes","Tax")+" · "+amount(report.taxes)+" · "+tr("TTC","Gross")+" "+amount(report.gross),
                Modifier.testTag("revenue-taxes"))
            Text(tr("Encaissé après remboursements","Collected less refunds")+" · "+amount(report.collected),
                Modifier.testTag("revenue-collected"))
            Text(tr("Écart de change réalisé","Realised FX difference")+" · "+amount(report.fxDifference),Modifier.testTag("revenue-fx-delta"))
            Text(tr("Coûts directs","Direct costs")+" · "+amount(report.costs))
            val rate=report.marginPercent?.revenueText(english)?.plus(" %")?:tr("taux indisponible","rate unavailable")
            Text(tr("Marge brute","Gross margin")+" · "+amount(report.margin)+" · "+rate,
                Modifier.testTag("revenue-margin").semantics{liveRegion=LiveRegionMode.Polite})
            HorizontalDivider()
            Text(tr("Soldes à fin de mois","Month-end balances"),style=MaterialTheme.typography.titleMedium)
            Text(tr("À recevoir","Receivables")+" · "+amount(report.due),Modifier.testTag("revenue-due"))
            Text(tr("À rembourser","Refunds due")+" · "+amount(report.refundable),Modifier.testTag("revenue-refunds"))
            for(bill in report.invoices)Text(bill.reference+" · "+tr("TTC − encaissé","Gross − collected")+" · "+
                bill.gross.revenueText(english)+" − "+bill.collected.revenueText(english)+" = "+
                bill.balance.revenueText(english)+" "+bill.currency+" · "+amount(bill.inXaf))
            Text(tr("Abonnements actifs","Active subscriptions")+" · "+report.active)
            Text("MRR · "+amount(report.monthly)+"\nARR · "+amount(report.annual),Modifier.testTag("revenue-recurring"))
            Text(tr("Les flux sont séparés. La marge déduit les coûts du facturé HT. Les soldes utilisent le cours initial. Les encaissements utilisent le cours du jour saisi. Les taxes sont arrondies dans la devise de facture, puis les montants au franc le plus proche.",
                "Flows are separate. Margin deducts costs from net invoices. Balances use invoice FX and collections use the entered daily FX. Tax rounds in invoice currency, then amounts round to whole francs."),
                style=MaterialTheme.typography.bodySmall)
            Text(tr("Les abonnements actifs annualisés donnent l’ARR. Le MRR correspond au douzième, sans ajout aux factures.",
                "Annualised active subscriptions give ARR. MRR is one twelfth. Neither is added to invoices."),
                style=MaterialTheme.typography.bodySmall)
        }
    }
}
