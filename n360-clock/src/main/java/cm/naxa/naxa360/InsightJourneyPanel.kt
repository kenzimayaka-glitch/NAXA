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
import java.time.Instant
import kotlinx.coroutines.delay

@Composable private fun insightLabel(kind:Insight)=when(kind) {
    Insight.SALES -> journeyText("Objectifs de vente","Sales targets","أهداف المبيعات")
    Insight.FIELD -> journeyText("Tournées","Routes","الجولات")
    Insight.CUSTOMER -> journeyText("Historique client","Customer history","سجل العميل")
    Insight.RETENTION -> journeyText("Consentements","Consent","الموافقات")
    Insight.REVENUE -> journeyText("Rapprochement financier","Statement reconciliation","المطابقة المالية")
    Insight.COMPLIANCE -> journeyText("Habilitations","Permissions","الصلاحيات")
    Insight.SUPPORT -> journeyText("File de support","Support queue","قائمة الدعم")
    Insight.EXECUTIVE -> journeyText("Allocation","Allocation","التوزيع")
}

// Facts and session references come from the authenticated host. Only the
// whitelisted metric, date, citation, coverage and suppressed-field count are shown.
@Composable internal fun InsightJourneyPanel(
    desk:InsightDesk,session:String,source:(Insight)->Pair<InsightFact,Long>?,
    cohorts:()->List<InsightSample> = { emptyList() }
) {
    key(desk,session) {
        var note by remember { mutableStateOf<Long?>(null) }
        var revision by remember { mutableStateOf(0) }
        var denied by remember { mutableStateOf(false) }
        var rejected by remember { mutableStateOf(false) }
        var proposal by remember { mutableStateOf("") }
        val allowed=supportRead(revision) { desk.history(session).size }
        val proposals=supportRead(revision) { desk.proposals(session) }
        if(allowed==null) JourneyDenied() else SupportColumn {
            JourneyHeading(journeyText("Aides à la décision","Decision support","دعم القرار"))
            Text(journeyText("Règles locales explicables. Aucune action automatique.",
                "Explainable local rules. No automatic action.","قواعد محلية قابلة للتفسير. لا إجراءات تلقائية."))
            for(kind in Insight.entries) {
                JourneyAction("insight-"+kind.name,insightLabel(kind)) {
                    note=null
                    rejected=false
                    denied=runCatching {
                        val (fact,threshold)=requireNotNull(source(kind))
                        note=desk.inspect(session,kind,fact,threshold).id
                    }.isFailure
                    revision++
                }
            }
            if(denied) SupportNotice("insight-denied",journeyText("Donnée indisponible, accès refusé ou quota atteint.",
                "Data unavailable, access denied or quota reached.","البيانات غير متاحة أو الوصول مرفوض أو تم بلوغ الحد."))
            if(rejected) SupportNotice("insight-rejected",journeyText("Rejet consigné.","Rejection recorded.","تم تسجيل الرفض."))
            val id=note
            if(id!=null) {
                val item=supportRead(revision) { desk.visible(session,id) }
                if(item==null) JourneyDenied() else {
                    HorizontalDivider()
                    JourneyHeading(insightLabel(item.kind))
                    Text(item.source+" · "+item.at,Modifier.testTag("insight-citation"))
                    Text(journeyText("Valeur / seuil","Value / threshold","القيمة / العتبة")+" · "+item.observed+" / "+item.threshold)
                    Text(journeyText("Couverture des données","Data coverage","تغطية البيانات")+" · "+
                        item.coverage.movePointRight(2).stripTrailingZeros().toPlainString()+" %",Modifier.testTag("insight-coverage"))
                    Text(journeyText("Champs masqués","Hidden fields","الحقول المحجوبة")+" · "+item.redacted,
                        Modifier.testTag("insight-masked"))
                    if(item.review!=null) {
                        Text(journeyText("À vérifier","Review","للمراجعة")+" · "+insightLabel(item.kind))
                        JourneyAction("insight-reject",journeyText("Rejeter cette suggestion","Reject suggestion","رفض الاقتراح")) {
                            denied=runCatching { desk.reject(session,id);note=null;rejected=true }.isFailure
                            revision++
                        }
                    } else Text(journeyText("Seuil non atteint.","Below threshold.","لم تُبلغ العتبة."))
                }
            }
            if(proposals!=null) {
                HorizontalDivider()
                JourneyHeading(journeyText("Revue des seuils","Threshold review","مراجعة العتبات"))
                OutlinedTextField(proposal,{ raw ->
                    if(raw.length<=15 && raw.all { it.isDigit() }) proposal=raw.map { it.digitToInt().digitToChar() }.joinToString("")
                },Modifier.fillMaxWidth().testTag("insight-threshold"),singleLine=true,
                    label={Text(journeyText("Seuil proposé","Proposed threshold","العتبة المقترحة"))})
                JourneyAction("insight-submit",journeyText("Soumettre à revue locale","Submit for local review","طلب مراجعة محلية"),
                    proposal.toLongOrNull()!=null) {
                    denied=runCatching { desk.propose(session,cohorts(),proposal.toLong()) }.isFailure
                    revision++
                }
                if(proposals.isNotEmpty()) SupportNotice("insight-pending",
                    journeyText("En revue, sans publication.","Under review, not published.","قيد المراجعة دون نشر."))
                proposals.forEachIndexed { index,row ->
                    fun percent(n:java.math.BigDecimal?)=n?.let { it.movePointRight(2).stripTrailingZeros().toPlainString()+" %" }?:"—"
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                            Text(row.cohort+" · "+row.proposed,Modifier.testTag("insight-group-"+index))
                            Text(journeyText("Précision","Precision","الدقة")+" · "+percent(row.precision),Modifier.testTag("insight-precision-"+index))
                            Text(journeyText("Faux positifs","False-positive rate","الإيجابيات الكاذبة")+" · "+percent(row.falsePositiveRate),
                                Modifier.testTag("insight-fp-"+index))
                            Text(journeyText("Couverture","Coverage","التغطية")+" · "+percent(row.coverage),Modifier.testTag("insight-cover-"+index))
                            Text(journeyText("Coût en micro-unités","Cost in micro-units","الكلفة بوحدات دقيقة")+" · "+row.costMicros,
                                Modifier.testTag("insight-cost-"+index))
                        }
                    }
                }
            }
        }
    }
}
