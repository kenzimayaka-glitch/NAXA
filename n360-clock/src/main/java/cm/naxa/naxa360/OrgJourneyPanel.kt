package cm.naxa.naxa360

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable internal fun journeyText(fr:String,en:String,ar:String)=
    when(LocalConfiguration.current.locales[0].language) { "en"->en; "ar"->ar; else->fr }

@Composable internal fun JourneyAction(tag:String,label:String,enabled:Boolean=true,run:()->Unit) {
    OutlinedButton(run,Modifier.fillMaxWidth().testTag(tag),enabled=enabled) { Text(label) }
}

@Composable internal fun JourneyHeading(label:String) {
    Text(label,Modifier.fillMaxWidth().wrapContentHeight().semantics { heading() },style=MaterialTheme.typography.titleLarge)
}

@Composable internal fun JourneyDenied() {
    Text(journeyText("Accès indisponible","Access unavailable","الوصول غير متاح"),
        Modifier.testTag("journey-denied").semantics { liveRegion=LiveRegionMode.Polite },
        color=MaterialTheme.colorScheme.error)
}

// The host supplies one current mandate. No account picker or default authorization.
@Composable internal fun OrgJourneyPanel(office:OrgOffice,mandate:OrgMandate?) {
    if(mandate==null) { JourneyDenied(); return }
    key(office,mandate) {
        var revision by remember { mutableStateOf(0) }
        var expired by remember { mutableStateOf(false) }
        var invalid by remember { mutableStateOf(false) }
        LaunchedEffect(office,mandate) {
            while(!expired) {
                delay(1000)
                if(!office.live(mandate)) expired=true
            }
        }
        if(expired || !office.live(mandate)) {
            JourneyDenied()
        } else {
            val execute: (()->Unit)->Unit = { command ->
                try {
                    command()
                    invalid=false
                    revision++
                } catch(_:OrgDenied) { expired=true }
                catch(_:IllegalArgumentException) { invalid=true }
            }
            Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Text(journeyText("Espace de travail local","Local workspace","مساحة عمل محلية"),
                    style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
                if(invalid) Text(journeyText("Vérifiez les données et les droits.","Check data and permissions.",
                    "تحقق من البيانات والصلاحيات."),Modifier.testTag("journey-invalid"),color=MaterialTheme.colorScheme.error)
                when {
                    mandate.permits(OrgRight.ROUTE) -> SellerDay(office,mandate,revision,execute)
                    mandate.permits(OrgRight.PORTAL) -> CustomerDay(office,mandate,revision,execute)
                    mandate.permits(OrgRight.AUDIT) -> {
                        val logs=remember(revision) { runCatching { office.audit(mandate) }.getOrNull() }
                        if(logs==null) JourneyDenied() else {
                            JourneyHeading(journeyText("Journal d’audit","Audit log","سجل التدقيق"))
                            Text(journeyText("Mandat de lecture","Read-only mandate","تفويض للقراءة فقط"),
                                Modifier.testTag("org-auditor"))
                            Text(journeyText("Actions contrôlées","Checked actions","الإجراءات المفحوصة")+" · "+logs.size)
                            Text(journeyText("Refus","Denied","المرفوضة")+" · "+logs.count { !it.accepted })
                        }
                    }
                    else -> JourneyDenied()
                }
                JourneyAction("org-refresh",journeyText("Actualiser","Refresh","تحديث")) { revision++ }
            }
        }
    }
}

@Composable private fun SellerDay(office:OrgOffice,m:OrgMandate,revision:Int,execute:(()->Unit)->Unit) {
    val day=remember(revision) { runCatching { office.routeDay(m) }.getOrNull() }
    if(day==null) { JourneyDenied(); return }
    JourneyHeading(journeyText("Tournée du jour","Today’s route","جولة اليوم"))
    Text(day.day.toString(),style=MaterialTheme.typography.labelLarge)
    var draft by remember(day) { mutableStateOf(day.plan) }
    if(day.leads.isEmpty()) Text(journeyText("Aucun prospect affecté.","No assigned leads.","لا توجد فرص مخصصة."))
    for((i,lead) in day.leads.withIndex()) {
        val position=draft.indexOf(lead)
        FilterChip(position>=0,{draft=if(position<0) draft+lead else draft-lead},
            {Text(if(position<0) lead else (position+1).toString()+" · "+lead)},
            Modifier.testTag("org-lead-"+i))
    }
    if(day.leads.isNotEmpty()) JourneyAction("org-prepare",
        journeyText("Préparer la tournée","Prepare route","إعداد الجولة"),draft.isNotEmpty() && draft!=day.plan) {
        execute { office.prepare(m,draft) }
    }
    for((i,lead) in day.plan.withIndex()) key(day.day,lead) {
        val existing=day.reports.find { it.lead==lead }
        if(existing==null || existing.status==OrgReview.RETURNED) {
            HorizontalDivider()
            Text((i+1).toString()+" · "+lead,style=MaterialTheme.typography.titleMedium)
            if(existing!=null) Text(existing.reason.orEmpty())
            var outcome by remember(existing) { mutableStateOf(existing?.outcome.orEmpty()) }
            var note by remember(existing) { mutableStateOf(existing?.reflection.orEmpty()) }
            OutlinedTextField(outcome,{if(it.length<=500) outcome=it},Modifier.fillMaxWidth().testTag("org-result-"+i),
                label={Text(journeyText("Résultat","Outcome","النتيجة"))})
            OutlinedTextField(note,{if(it.length<=500) note=it},Modifier.fillMaxWidth().testTag("org-reflect-"+i),
                label={Text(journeyText("Autoévaluation","Self-assessment","التقييم الذاتي"))})
            JourneyAction("org-report-"+i,journeyText("Consigner le résultat","Record outcome","حفظ النتيجة"),
                outcome.isNotBlank() && note.isNotBlank()) {
                execute { office.report(m,lead,outcome,note) }
            }
        }
    }
    if(day.reports.isNotEmpty()) JourneyHeading(journeyText("Mes rapports","My reports","تقاريري"))
    day.reports.forEachIndexed { i,report ->
        OutlinedCard(Modifier.fillMaxWidth().testTag("org-saved-"+i)) {
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                Text(report.lead,style=MaterialTheme.typography.titleMedium)
                Text(report.outcome)
                Text(report.reflection)
            }
        }
    }
}

@Composable private fun CustomerDay(office:OrgOffice,m:OrgMandate,revision:Int,execute:(()->Unit)->Unit) {
    val data=remember(revision) {
        runCatching { Triple(office.bills(m),office.rated(m),office.withdrawal(m)) }.getOrNull()
    }
    if(data==null) { JourneyDenied(); return }
    val (bills,rated,withdrawal)=data
    JourneyHeading(journeyText("Mes factures","My invoices","فواتيري"))
    if(bills.isEmpty()) Text(journeyText("Aucune facture.","No invoices.","لا توجد فواتير."))
    bills.forEachIndexed { index,bill ->
        key(bill.reference) {
            OutlinedCard(Modifier.fillMaxWidth().testTag("org-bill-"+index)) {
                Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text(bill.reference,style=MaterialTheme.typography.titleMedium)
                    Text(journeyText("Solde en unités mineures","Balance in minor units","الرصيد بالوحدات النقدية الصغرى")+
                        " · "+bill.dueMinor+" "+office.currency)
                    if(bill.reference in rated) Text(journeyText("Avis enregistré","Rating recorded","حُفظ التقييم"),
                        Modifier.testTag("org-rated-"+index))
                    else if(withdrawal==null) {
                        var score by remember { mutableStateOf(0) }
                        Text(journeyText("Satisfaction sur 5","Satisfaction out of 5","الرضا من 5"))
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                            for(n in 1..5) FilterChip(score==n,{score=n},{Text(n.toString())},
                                Modifier.testTag("org-rate-"+index+"-"+n).weight(1f))
                        }
                        JourneyAction("org-submit-rating-"+index,journeyText("Valider l’avis","Submit rating","تأكيد التقييم"),score>0) {
                            execute { office.survey(m,bill.reference,score) }
                        }
                    }
                }
            }
        }
    }
    HorizontalDivider()
    JourneyHeading(journeyText("Consentement aux enquêtes","Survey consent","الموافقة على الاستبيانات"))
    if(withdrawal==null) {
        var confirm by remember { mutableStateOf(false) }
        JourneyAction("org-withdraw",journeyText("Retirer mon accord","Withdraw consent","سحب موافقتي")) { confirm=true }
        if(confirm) AlertDialog(onDismissRequest={confirm=false},
            text={Text(journeyText("Les enquêtes seront bloquées localement dès la confirmation.",
                "Confirmation immediately blocks local surveys.","سيؤدي التأكيد إلى إيقاف الاستبيانات محليًا."))},
            confirmButton={
                TextButton({ confirm=false;execute { office.withdraw(m) } },Modifier.testTag("org-confirm-withdraw")) {
                    Text(journeyText("Confirmer","Confirm","تأكيد"))
                }
            },dismissButton={TextButton({confirm=false}) { Text(journeyText("Annuler","Cancel","إلغاء")) }})
    } else {
        Text(withdrawal.request,style=MaterialTheme.typography.bodySmall)
        val receipt=withdrawal.receipt
        if(receipt==null) Text(journeyText("Retrait local enregistré. Accusé de traitement en attente.",
            "Withdrawal recorded locally. Processing receipt pending.","سُجل السحب محليًا. بانتظار إيصال المعالجة."),
            Modifier.testTag("org-pending"))
        else Text(journeyText("Accusé de traitement","Processing receipt","إيصال المعالجة")+" · "+receipt,
            Modifier.testTag("org-receipt"))
    }
}
