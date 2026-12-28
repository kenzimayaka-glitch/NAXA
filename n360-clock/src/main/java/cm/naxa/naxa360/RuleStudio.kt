package cm.naxa.naxa360

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException

// Session and template are injected by the authenticated host. No role picker or local defaults.
@Composable
internal fun RuleStudio(ledger:RuleLedger,template:PolicyProfile,facts:List<PolicyFact>,
    asOf:Instant,day:LocalDate,epoch:Long) {
    key(ledger,template,facts,asOf,day,epoch) {
        var history by remember { mutableStateOf<RuleHistory?>(null) }
        var request by remember { mutableStateOf<RuleRequest?>(null) }
        var attempt by remember { mutableIntStateOf(0) }
        var failed by remember { mutableIntStateOf(0) }
        var busy by remember { mutableStateOf(true) }
        val locale=LocalConfiguration.current.locales[0]
        fun t(fr:String,en:String,ar:String)=when(locale.language){"en"->en;"ar"->ar;else->fr}
        fun pct(value:Long?)=value?.let { NumberFormat.getPercentInstance(locale).apply { maximumFractionDigits=2 }.format(it.toBigDecimal().movePointLeft(4)) }?:"—"
        LaunchedEffect(attempt) {
            val current=request
            try {
                val answer=withContext(Dispatchers.IO){ if(current==null) ledger.read() else ledger.execute(current) }
                history=answer
                failed=0
                request=null
            } catch(cancel:CancellationException){ throw cancel }
            catch(ex:Exception) {
                history=null
                failed=(ex as? RuleStatus)?.code?:-1
                if(failed in 400..499)request=null
            } finally { busy=false }
        }
        fun submit(next:RuleRequest?) {
            busy=true
            failed=0
            request=next
            history=null
            attempt++
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text(t("Politiques","Policies","السياسات"),Modifier.semantics { heading() },style=MaterialTheme.typography.headlineMedium)
            if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
            if(failed!=0) {
                Text(when(failed) {
                    401,403->t("Accès refusé","Access denied","تم رفض الوصول")
                    409->t("La version a changé","Version changed","تغير الإصدار")
                    422->t("Politique non conforme","Invalid policy","سياسة غير صالحة")
                    else->t("Vérification interrompue","Verification interrupted","توقف التحقق")
                },Modifier.testTag("rules-error").semantics { liveRegion=LiveRegionMode.Polite })
                OutlinedButton({submit(request)},Modifier.testTag("rules-retry")) {
                    Text(t("Réessayer","Try again","إعادة المحاولة"))
                }
            }
            history?.let { h ->
                val base=h.active(day)
                val last=h.entries.lastOrNull()
                val editing=h.right==PolicyRight.EDIT && h.permitsAction
                var origin by remember(h) { mutableIntStateOf(0) }
                val prior=h.entries.firstOrNull { it.number==origin && it.stage==PolicyStage.PUBLISHED }
                var imported by remember(h) { mutableStateOf<PolicyProfile?>(null) }
                var importText by remember(h) { mutableStateOf("") }
                var importVersion by remember(h) { mutableStateOf("") }
                var importOpen by remember(h) { mutableStateOf(false) }
                val model=prior?.profile ?: imported ?: last?.profile ?: template
                fun impact(p:PolicyProfile)=p.calculate(h.tenant,facts,asOf,null,null,true).ratioBps
                Text(h.tenant+" · "+h.actor,Modifier.testTag("rules-ready"),style=MaterialTheme.typography.labelLarge)
                Text(t("En vigueur","In force","السارية")+" · "+(base?.let { "v"+it.number+" · "+pct(impact(it.profile)) }?:"—"))
                if(editing) {
                    if(origin==0 && h.catalog.allows(StudioGrant.IMPORT)) {
                        TextButton({importOpen=!importOpen;importText=""},Modifier.testTag("rule-import")) {
                            Text(t("Importer un profil","Import profile","استيراد ملف"))
                        }
                        if(importOpen) {
                            OutlinedTextField(importText,{importText=it.take(1201)},Modifier.fillMaxWidth().testTag("rule-archive"),
                                label={Text(t("Export versionné","Versioned export","تصدير بإصدار")+" · N360/1")},maxLines=4)
                            val source=remember(importText) { runCatching {
                                val fields=importText.split('|',limit=4)
                                require(importText.length<=1200 && fields.size==4 && fields[0]=="N360/1" && policyCode(fields[1]))
                                require(fields[2].toInt()>0 && fields[2]==fields[2].toInt().toString())
                                val candidate=PolicyProfile.parse(fields[3])
                                require(candidate.currency==template.currency && candidate.target.amount>0)
                                Pair(fields[1]+" v"+fields[2],candidate)
                            }.getOrNull() }
                            if(source!=null)Text(source.first+" · "+source.second.sector+" · "+source.second.currency)
                            OutlinedButton({
                                val selected=requireNotNull(source)
                                imported=selected.second
                                importVersion=selected.first
                                importText=""
                                importOpen=false
                            },Modifier.testTag("rule-apply-import"),enabled=source!=null) {
                                Text(t("Préparer le brouillon","Prepare draft","إعداد المسودة"))
                            }
                        }
                        if(imported!=null) {
                            Text(t("Modèle importé","Imported template","القالب المستورد")+" · "+importVersion,Modifier.testTag("rule-imported"))
                            TextButton({imported=null;importVersion=""}){Text(t("Retirer le modèle","Clear template","إزالة القالب"))}
                        }
                    }
                    h.entries.filter { h.catalog.allows(StudioGrant.PROFILE) && it.stage==PolicyStage.PUBLISHED }.forEach { version ->
                        TextButton({importOpen=false;origin=if(origin==version.number)0 else version.number},Modifier.testTag("restore-"+version.number)) {
                            Text((if(origin==version.number)t("Annuler","Cancel","إلغاء") else t("Restaurer","Restore","استعادة"))+" v"+version.number)
                        }
                    }
                    key(origin,model,importVersion) {
                        var values by remember { mutableStateOf(model.export().split('|')) }
                        var effective by remember { mutableStateOf(maxOf(day,last?.effective?.plusDays(1)?:day).toString()) }
                        var why by remember { mutableStateOf("") }
                        val labels=listOf(
                            3 to t("Objectif","Target","الهدف"),5 to t("Durée","Duration","المدة"),
                            7 to t("Poids principal (pb)","Primary weight (bps)","الوزن الأساسي"),
                            9 to t("Commission (pb)","Commission (bps)","العمولة"),
                            15 to t("Seuil (pb)","Threshold (bps)","الحد"))
                        Text(model.sector+" · "+model.currency+" · "+model.zone)
                        labels.forEach { (i,label) ->
                            OutlinedTextField(values[i],{ raw ->
                                if(raw.length<=13 && raw.all { it.isDigit() })values=values.toMutableList().also { next ->
                                    next[i]=raw.map { it.digitToInt() }.joinToString("")
                                    if(i==7)next[8]=(10000-(next[i].toIntOrNull()?:0)).toString()
                                }
                            },Modifier.fillMaxWidth().testTag("rule-"+i),enabled=origin==0 && h.catalog.allows(StudioGrant.PROFILE),label={Text(label)},singleLine=true,
                                keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
                            if(i==5) {
                                val options=listOf("DAYS" to t("Jours","Days","أيام"),"MONTHS" to t("Mois","Months","أشهر"),
                                    "WORKDAYS" to t("Jours ouvrés","Workdays","أيام العمل"),"HOURS" to t("Heures","Hours","ساعات"))
                                var menu by remember { mutableStateOf(false) }
                                Box {
                                    OutlinedButton({menu=true},Modifier.testTag("rule-unit"),enabled=origin==0 && h.catalog.allows(StudioGrant.PROFILE)) {
                                        Text(options.first { it.first==values[6] }.second)
                                    }
                                    DropdownMenu(menu,{menu=false}) {
                                        options.forEach { (code,name) ->
                                            DropdownMenuItem({Text(name)},{values=values.toMutableList().also { it[6]=code };menu=false},
                                                Modifier.testTag("unit-"+code))
                                        }
                                    }
                                }
                            }
                        }
                        OutlinedTextField(effective,{effective=it.take(10)},Modifier.fillMaxWidth().testTag("rule-date"),singleLine=true,
                            label={Text(t("Date d’effet","Effective date","تاريخ السريان")+" · YYYY-MM-DD")})
                        OutlinedTextField(why,{why=it.take(240)},Modifier.fillMaxWidth().testTag("rule-reason"),
                            label={Text(t("Motif","Reason","السبب"))})
                        val draft=runCatching { PolicyProfile.parse(values.joinToString("|")) }.getOrNull()?.takeIf { it.target.amount>0 }
                        val date=runCatching { LocalDate.parse(effective) }.getOrNull()?.takeIf { it>=day && (last==null || it>last.effective) }
                        val score=draft?.let { impact(it) }
                        Text(if(score==null || date==null)t("Vérifier les valeurs et la date","Check values and date","تحقق من القيم والتاريخ")
                            else pct(base?.let { impact(it.profile) })+" → "+pct(score)+" · "+date,
                            Modifier.testTag("rule-impact").semantics { liveRegion=LiveRegionMode.Polite },style=MaterialTheme.typography.titleLarge)
                        val inherited=(prior?:last)?.limits
                        var enabledLimits by remember { mutableStateOf(h.catalog.mandatory || inherited!=null) }
                        var parts by remember { mutableStateOf(inherited?.wire()?.split('|')?:listOf("L1","","","","","","","")) }
                        if(origin==0 && h.catalog.allows(StudioGrant.LIMITS)) {
                            if(!h.catalog.mandatory && inherited==null)TextButton({enabledLimits=!enabledLimits},Modifier.testTag("limit-toggle")) {
                                Text(journeyText("Configurer les limites","Configure limits","تحديد الحدود"))
                            }
                            if(enabledLimits)LimitEditor(parts){parts=it}
                        }
                        val limits=if(!enabledLimits || draft==null)null else runCatching {
                            readLimits(parts.joinToString("|"),h.tenant,(last?.number?:0)+1,draft)
                        }.getOrNull()
                        if(enabledLimits && limits==null)Text(journeyText("Vérifiez les limites et le taux initial.",
                            "Check limits and the initial rate.","تحقق من الحدود والنسبة الأولية."),Modifier.testTag("limit-invalid"))
                        val motive=if(imported!=null && origin==0)"["+importVersion+"] "+why else why
                        Button({submit(ledger.prepare(h,draft,date,motive,origin,score,limits))},Modifier.testTag("rules-submit"),
                            enabled=(!enabledLimits || limits!=null) && motive.length<=240 && !importOpen && score!=null && date!=null && why.isNotBlank()) {
                            Text(t("Soumettre la simulation","Submit preview","إرسال المحاكاة"))
                        }
                    }
                } else if(h.permitsAction && last!=null) {
                    Text(pct(base?.let { impact(it.profile) })+" → "+pct(impact(last.profile))+" · "+last.effective)
                    Text(last.reason)
                    last.limits?.let { LimitSummary(it.wire(),"rule-reviewed-limits") }
                    Button({submit(ledger.prepare(h))},Modifier.testTag("rules-approve")) {
                        Text(if(h.right==PolicyRight.REVIEW)t("Approuver","Approve","اعتماد") else t("Publier","Publish","نشر"))
                    }
                }
                Text(t("Historique","History","السجل"),Modifier.semantics { heading() },style=MaterialTheme.typography.titleMedium)
                h.entries.asReversed().forEach { event ->
                    val state=when(event.stage) {
                        PolicyStage.SIMULATED->t("Simulation","Preview","محاكاة")
                        PolicyStage.REVIEWED->t("Premier avis","First review","مراجعة أولى")
                        PolicyStage.APPROVED->t("Approuvée","Approved","معتمدة")
                        PolicyStage.PUBLISHED->t("Publiée","Published","منشورة")
                        else->"—"
                    }
                    HorizontalDivider()
                    Text("v"+event.number+" · "+state+" · "+event.actor,Modifier.testTag("rule-log"),style=MaterialTheme.typography.titleSmall)
                    event.limits?.let { LimitSummary(it.wire(),"rule-saved-limits") }
                    Text(event.effective.toString()+" · "+event.reason+" · "+pct(impact(event.profile)))
                }
                OutlinedButton({submit(null)},Modifier.testTag("rules-refresh")) { Text(t("Actualiser","Refresh","تحديث")) }
            }
        }
    }
}
