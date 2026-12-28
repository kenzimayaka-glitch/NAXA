package cm.naxa.naxa360

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

// Only projects a pre-authorized quote. No credential, quote editing or external
// issuance is exposed here. The host must discard the panel when the session ends.
@Composable internal fun CrmDealPanel(deal:CrmDeal,next:()->CrmProof?) {
    key(deal) {
        var revision by remember { mutableStateOf(0) }
        var failure by remember { mutableStateOf(false) }
        val view=remember(revision) { runCatching { deal.view() }.getOrNull() }
        if(view==null) JourneyDenied() else {
            val offer=view.offer
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement=Arrangement.spacedBy(14.dp)) {
                JourneyHeading(journeyText("Suivi du devis","Quote tracking","متابعة عرض السعر"))
                Text(offer.reference+" · v"+offer.version,Modifier.testTag("crm-version"))
                Text(offer.product,style=MaterialTheme.typography.titleMedium)
                Text(journeyText("Remise","Discount","الخصم")+" · "+offer.discountMinor)
                Text(journeyText("Net en unités mineures","Net in minor units","الصافي بالوحدات الصغرى")+
                    " · "+offer.netMinor+" "+offer.currency,Modifier.testTag("crm-total"))
                HorizontalDivider()
                val waiting=journeyText("En attente","Pending","قيد الانتظار")
                Text(journeyText("Signature","Signature","التوقيع")+" · "+(view.signature?:waiting),
                    Modifier.testTag("crm-signature"))
                Text(journeyText("Vente à crédit","Credit sale","البيع الآجل")+" · "+(view.creditSale?:waiting),
                    Modifier.testTag("crm-sale"))
                Text(journeyText("Facture","Invoice","الفاتورة")+" · "+(view.invoice?:waiting),
                    Modifier.testTag("crm-invoice"))
                val service=when(view.service) {
                    CrmService.ACTIVE -> journeyText("Service actif","Service active","الخدمة نشطة")
                    CrmService.SUSPENDED -> journeyText("Service suspendu","Service suspended","الخدمة معلقة")
                    CrmService.NOT_ACTIVE -> journeyText("Service non activé","Service not activated","لم تُفعّل الخدمة")
                }
                Text(service,Modifier.testTag("crm-service-"+view.service.name),style=MaterialTheme.typography.titleMedium)
                Text(journeyText("Consultation des confirmations reçues. Aucune opération externe.",
                    "View incoming confirmations. No external operations.",
                    "عرض التأكيدات الواردة دون أي إجراء خارجي."),style=MaterialTheme.typography.bodySmall)
                if(failure) Text(journeyText("Confirmation absente ou refusée.","Confirmation missing or rejected.",
                    "التأكيد غير متاح أو مرفوض."),Modifier.testTag("crm-rejected").semantics { liveRegion=LiveRegionMode.Polite },
                    color=MaterialTheme.colorScheme.error)
                JourneyAction("crm-receive",journeyText("Vérifier la confirmation","Check confirmation","التحقق من التأكيد")) {
                    failure=runCatching { deal.accept(requireNotNull(next())) }.isFailure
                    revision++
                }
            }
        }
    }
}

internal class CrmAudienceQuery(val id:String,val product:String,val channel:CrmChannel,
    val currency:String,targets:Set<CrmKey>) {
    val contacts=targets.toSet()
    init { require(currency.matches(Regex("[A-Z]{3}"))) }
}

@Composable internal fun CrmCampaignPanel(workspace:CrmWorkspace,who:CrmIdentity,
    query:CrmAudienceQuery,batch:()->List<CrmEvent>) {
    key(workspace,who,query) {
        var imported by remember { mutableStateOf<Int?>(null) }
        var revision by remember { mutableStateOf(0) }
        var failure by remember { mutableStateOf(false) }
        val result=remember(revision) {
            runCatching { workspace.campaign(who,query.id,query.product,query.channel,query.contacts) }.getOrNull()
        }
        if(result==null) JourneyDenied() else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement=Arrangement.spacedBy(12.dp)) {
                JourneyHeading(journeyText("Audience et attribution","Audience and attribution","الجمهور والإسناد"))
                Text(journeyText("Calcul local sans envoi.","Local calculation only. No messages sent.",
                    "حساب محلي دون إرسال."),style=MaterialTheme.typography.bodySmall)
                Text(journeyText("Contacts autorisés","Consenting contacts","جهات الاتصال الموافقة")+
                    " · "+result.audience.size,Modifier.testTag("crm-audience"))
                Text(journeyText("Coûts en unités mineures","Costs in minor units","التكاليف بالوحدات الصغرى")+
                    " · "+result.incurredMinor+" "+query.currency,Modifier.testTag("crm-cost"))
                Text(journeyText("Conversions attribuées","Attributed conversions","التحويلات المنسوبة")+
                    " · "+result.attribution.size,Modifier.testTag("crm-conversions"))
                for((channel,count) in result.attribution.values.groupingBy { it }.eachCount()) {
                    val label=when(channel) {
                        CrmChannel.CALL -> journeyText("Appels","Calls","المكالمات")
                        CrmChannel.EMAIL -> journeyText("Courriels","Email","البريد الإلكتروني")
                        CrmChannel.SMS -> journeyText("SMS","SMS","الرسائل النصية")
                        CrmChannel.VISIT -> journeyText("Visites","Visits","الزيارات")
                        CrmChannel.INVOICE -> journeyText("Factures","Invoices","الفواتير")
                    }
                    Text(label+" · "+count,Modifier.testTag("crm-channel-"+channel.name))
                }
                imported?.let { n ->
                    Text(journeyText("Nouvelles activités","New activities","الأنشطة الجديدة")+
                        " · "+n,Modifier.testTag("crm-imported"))
                }
                if(failure) Text(journeyText("Import refusé.","Import rejected.","رُفض الاستيراد."),
                    Modifier.testTag("crm-import-denied"),color=MaterialTheme.colorScheme.error)
                JourneyAction("crm-import",journeyText("Intégrer les activités reçues","Import received activities",
                    "استيراد الأنشطة الواردة")) {
                    imported=runCatching { workspace.ingest(who,batch()) }.getOrNull()
                    failure=imported==null
                    revision++
                }
            }
        }
    }
}
