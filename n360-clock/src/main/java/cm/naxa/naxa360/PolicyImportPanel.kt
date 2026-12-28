package cm.naxa.naxa360

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.text.NumberFormat

// A host with an administrative mandate supplies the office and the effective scope.
// The personal cockpit and the indicator-reader credential must never grant this role.
@Composable
internal fun PolicyImportPanel(office:PolicyOffice,session:String,scope:PolicyScope,date:LocalDate,
    expected:Int,priority:Int,events:List<PolicyFact>,asOf:Instant,epoch:Long) =
    key(office,session,scope,date,epoch,expected,priority,events,asOf) {
        val locale=LocalConfiguration.current.locales[0]
        fun t(fr:String,en:String,ar:String)=when(locale.language) { "en"->en;"ar"->ar;else->fr }
        val access=runCatching {
            check(office.studio(session,scope).allows(StudioGrant.IMPORT))
            office.resolve(session,scope,date)
        }
        if(access.isFailure) {
            Text(t("Accès refusé","Access denied","تم رفض الوصول"),Modifier.testTag("policy-denied"))
        } else {
            val base=access.getOrNull()
            var raw by remember { mutableStateOf("") }
            var reason by remember { mutableStateOf("") }
            var draft by remember { mutableStateOf<PolicyVersion?>(null) }
            var failed by remember { mutableStateOf(false) }
            val proposed=remember(raw) { runCatching {
                val parts=raw.split('|',limit=4)
                require(parts.size==4 && parts[0]=="N360/1" && policyCode(parts[1]) && parts[2].toInt()>0)
                PolicyProfile.parse(parts[3])
            }.getOrNull() }
            val percent=NumberFormat.getPercentInstance(locale).apply { maximumFractionDigits=2 }
            fun pct(v:Long?)=v?.let { percent.format(it.toBigDecimal().movePointLeft(4)) }?:"—"
            Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Text(t("Importer une politique","Import a policy","استيراد سياسة"),Modifier.semantics { heading() },
                    style=MaterialTheme.typography.titleLarge)
                Text(scope.fields.filterNotNull().joinToString(" / ")+" · "+date)
                Text(if(base==null) t("Aucune règle active","No active rule","لا توجد قاعدة سارية") else
                    t("Origine","Origin","المصدر")+" · "+base.scope.fields.filterNotNull().joinToString(" / ")+
                        " · "+base.id+" v"+base.version+" · "+base.profile.target.amount,Modifier.testTag("policy-origin"))
                if(draft==null) {
                    OutlinedTextField(raw,{ raw=it.take(1201);failed=false },Modifier.fillMaxWidth().testTag("policy-text"),
                        maxLines=4,label={ Text(t("Profil sectoriel N360/1","N360/1 sector profile","ملف القطاع N360/1")) },
                        isError=raw.isNotEmpty() && proposed==null)
                    if(proposed!=null) {
                        Text(proposed.sector+" · "+proposed.currency+" · "+proposed.zone)
                        Text(t("Cible","Target","الهدف")+" · "+proposed.target.amount+"  /  "+
                            t("Commission","Commission","العمولة")+" · "+pct(proposed.commission.amount))
                        OutlinedTextField(reason,{ reason=it.take(240);failed=false },Modifier.fillMaxWidth().testTag("policy-reason"),
                            label={ Text(t("Motif","Reason","السبب")) })
                    }
                    Button(onClick={
                        runCatching {
                            proposed!!.calculate(scope.tenant,events,asOf,null,null,true)
                            val v=office.importDraft(session,scope,raw,date,priority,expected,reason)
                            office.simulate(session,v,events,asOf)
                        }.onSuccess { draft=it;raw="";reason="" }.onFailure { failed=true }
                    },enabled=proposed!=null && reason.isNotBlank(),modifier=Modifier.testTag("policy-simulate")) {
                        Text(t("Simuler sans publier","Preview without publishing","محاكاة دون نشر"))
                    }
                    if(failed) Text(t("Vérifiez la version, les faits et les droits.",
                        "Check the version, facts and permissions.","تحقق من الإصدار والبيانات والصلاحيات."),Modifier.testTag("policy-invalid"))
                }
                draft?.let { v ->
                    val prior=base?.profile?.let { runCatching { it.calculate(scope.tenant,events,asOf,null,null,true) }.getOrNull() }
                    Text(v.id+" v"+v.version+" · "+pct(prior?.ratioBps)+" → "+pct(v.preview?.ratioBps),
                        Modifier.testTag("policy-impact").semantics { liveRegion=LiveRegionMode.Polite },
                        style=MaterialTheme.typography.headlineSmall)
                    Text(t("Simulation enregistrée. Deux validations restent requises.",
                        "Preview saved. Two approvals are required.","حُفظت المحاكاة. يلزم اعتمادان."))
                }
            }
        }
    }
