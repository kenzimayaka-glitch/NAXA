package cm.naxa.naxa360

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.*

internal typealias JournalReader=(LocalDate)->PersonalDay

@Composable private fun PerformanceField(tag:String,label:String,text:String,number:Boolean=false,update:(String)->Unit){
    OutlinedTextField(text,{if(it.length<=120)update(it)},singleLine=true,label={Text(label)},
        keyboardOptions=KeyboardOptions(keyboardType=if(number)KeyboardType.Number else KeyboardType.Text),
        modifier=Modifier.fillMaxWidth().testTag(tag))
}
@Composable private fun <T:Any> VerifiedCalculation(
    english:Boolean,read:JournalReader,disconnect:()->Unit,
    calculate:(JournalReader)->T,invalid:String,content:@Composable (T)->Unit
){
    var value by remember{mutableStateOf<T?>(null)}
    var warning by remember{mutableStateOf("")}
    LaunchedEffect(Unit){
        try{
            value=withContext(Dispatchers.IO){
                val job=currentCoroutineContext()
                calculate{day->job.ensureActive();read(day)}
            }
        }catch(e:CancellationException){throw e}
        catch(_:PersonalRefused){
            warning=if(english)"Access revoked." else "Accès retiré."
            disconnect()
        }
        catch(_:PersonalConflict){warning=if(english)"Data changed. Reload the day." else "Données modifiées. Relisez le jour."}
        catch(_:IllegalArgumentException){warning=invalid}
        catch(_:Exception){warning=if(english)"Journal unavailable. Retry." else "Journal indisponible. Réessayez."}
    }
    val current=value
    if(current!=null)content(current)
    else if(warning.isEmpty())LinearProgressIndicator(Modifier.fillMaxWidth())
    else Text(warning,Modifier.testTag("performance-error").semantics{liveRegion=LiveRegionMode.Polite},color=MaterialTheme.colorScheme.error)
}

@Composable internal fun ConversionPanel(anchor:PersonalDay,english:Boolean,read:JournalReader,
    disconnect:()->Unit,save:(PersonalEdit)->Unit){
    if(anchor.day>anchor.today || anchor.day<LocalDate.of(1,1,8))return
    val original=runCatching{anchor.intakeOrNull()}
    if(original.isFailure){
        Text(if(english)"Invalid cohort record. Check the original values." else "Cohorte incohérente. Vérifiez la saisie d’origine.")
        return
    }
    val old=original.getOrNull()
    if(anchor.latest!=null && old==null)return
    fun tr(fr:String,en:String)=if(english)en else fr
    var expanded by remember(anchor){mutableStateOf(false)}
    OutlinedButton(onClick={expanded=!expanded},modifier=Modifier.testTag("cohort-open")){
        Text(if(expanded)tr("Fermer les cohortes","Close cohorts") else tr("Conversions à sept jours","Seven-day conversions"))
    }
    if(!expanded)return
    key(anchor){
        var group by remember{mutableStateOf(old?.name.orEmpty())}
        var all by remember{mutableStateOf(old?.entrants?.joinToString(",").orEmpty())}
        var wins by remember{mutableStateOf(old?.won?.joinToString(",")?.ifEmpty{"-"}?:if(old==null)"" else "?")}
        var reason by remember{mutableStateOf("")}
        var run by remember{mutableIntStateOf(0)}
        Text(tr("Cette cohorte occupe la journée du journal. La cible est le nombre d’entrants uniques et le réalisé compte ceux convertis dans les sept jours, jour d’entrée compris.",
            "This cohort uses the daily journal slot. The target counts unique entrants. The actual counts those converted within seven days including entry day."))
        Text(tr("Codes anonymes de 1 à 12 caractères, sans noms ni coordonnées. Séparez les codes par une virgule. Inscrivez ? si inconnu ou - si aucun. Bilan possible à partir du ",
            "Use anonymous codes of 1–12 characters, without names or contact details. Separate codes with commas. Use ? if unknown or - for none. Report outcomes from ")+anchor.day.plusDays(7))
        PerformanceField("cohort-name",tr("Code de campagne","Campaign code"),group){group=it;run=0}
        PerformanceField("cohort-members",tr("Codes des entrants","Entrant codes"),all){all=it;run=0}
        PerformanceField("cohort-won",tr("Codes convertis","Converted codes"),wins){wins=it;run=0}
        if(old!=null)PerformanceField("cohort-reason",tr("Motif de la correction","Correction reason"),reason){reason=it;run=0}
        val candidate=runCatching{intake(anchor.day,anchor.today,group,all,wins)}.getOrNull()
        val edit=runCatching{
            requireNotNull(candidate).edit(reason).also{it.values(anchor.day,anchor.today,anchor.latest?.values)}
        }.getOrNull()
        if(candidate==null && wins.isNotBlank())Text(tr(
            "Vérifiez le délai, les doublons, l’appartenance et la longueur totale du libellé CV7 (60 caractères).",
            "Check elapsed days, duplicates, membership and total CV7 label length (60 characters)."))
        if(candidate!=null)Text(candidate.edit("").label)
        Button(enabled=edit!=null,onClick={if(edit!=null)save(edit)},modifier=Modifier.testTag("cohort-save")){
            Text(tr("Enregistrer la cohorte et relire","Save cohort and verify"))
        }
        if(old!=null){
            val unchanged=candidate==old && reason.isBlank()
            OutlinedButton(enabled=unchanged,onClick={run++},modifier=Modifier.testTag("cohort-read")){
                Text(tr("Comparer les sept dernières cohortes journalières","Compare the last seven intake dates"))
            }
            if(run>0 && unchanged)key(run){
                VerifiedCalculation(english,read,disconnect,{conversions(anchor,it)},
                    tr("Cohortes incohérentes ou code présent plusieurs jours.","Inconsistent cohorts or an entrant repeated across days.")){study->
                    Text(study.name+tr(" · jours renseignés · "," · days recorded · ")+study.matches.size+" / 7"+
                        tr(" · bilans connus · "," · known outcomes · ")+study.known.size,
                        Modifier.testTag("cohort-coverage").semantics{liveRegion=LiveRegionMode.Polite})
                    val interval=study.interval
                    if(interval==null)Text(tr("Aucun bilan disponible.","No outcomes available."),Modifier.testTag("cohort-unknown"))
                    else{
                        val pct=requireNotNull(study.percent)
                        Text(study.conversions.toString()+" / "+study.leads+" · "+(if(english)pct else pct.replace('.',','))+" %",
                            Modifier.testTag("cohort-total"),style=MaterialTheme.typography.headlineSmall)
                        val locale=if(english)Locale.US else Locale.FRANCE
                        Text(String.format(locale,"Wilson 95 %% · %.2f – %.2f %%",interval.first,interval.second),Modifier.testTag("cohort-interval"))
                        Text(tr("Intervalle indicatif si les observations sont indépendantes. Il ne vérifie ni les déclarations, ni les dates manquantes.",
                            "Indicative range assuming independent observations. It cannot verify declarations or account for missing dates."))
                    }
                    Text(tr("Journal personnel relu · seuls les bilans connus de cette campagne entrent dans le taux.",
                        "Verified personal journal · only known outcomes from this campaign enter the rate."))
                    for((day,cohort) in study.matches){
                        val source=requireNotNull(day.latest)
                        Text(day.day.toString()+" · "+(cohort.won?.size?.toString()?:"?")+" / "+cohort.entrants.size+
                            " · v"+source.revision+" · "+source.at+"\n"+source.values.label+"\n"+source.id,Modifier.testTag("cohort-source-"+day.day))
                    }
                }
            }
        }
    }
}

@Composable internal fun CapacityPanel(anchor:PersonalDay,english:Boolean,read:JournalReader,disconnect:()->Unit){
    val base=anchor.latest?.values?:return
    if(anchor.day<LocalDate.of(1,1,8) || (base.label.startsWith("CV7:") && base.unit=="prospects"))return
    fun tr(fr:String,en:String)=if(english)en else fr
    var expanded by remember(anchor){mutableStateOf(false)}
    OutlinedButton(onClick={expanded=!expanded},modifier=Modifier.testTag("capacity-open")){
        Text(if(expanded)tr("Fermer la répartition","Close allocation") else tr("Répartir selon la capacité","Allocate by capacity"))
    }
    if(!expanded)return
    key(anchor){
        var rows by remember{mutableStateOf(emptyList<StaffSegment>())}
        var inputs by remember{mutableStateOf(List(7){""})}
        var run by remember{mutableIntStateOf(0)}
        Text(base.label+" · "+anchor.day.minusDays(7)+" — "+anchor.day.minusDays(1))
        Text(tr("Simulation privée sur les sept objectifs précédents, à libellé et unité identiques. Aucun changement d’affectation. Les hypothèses disparaissent à la fermeture.",
            "Private simulation using the previous seven targets with matching names and units. No assignment changes. Closing clears the assumptions."))
        Text(tr("Pour chaque personne, couvrez les jours 1 à 7 sans doublon. En cas de mutation, ajoutez un segment par équipe. Utilisez uniquement des codes anonymes.",
            "Cover days 1–7 exactly once per person. Add a segment per team for transfers. Use anonymous codes only."))
        val fields=listOf("person" to tr("Code personne","Person code"),"team" to tr("Code équipe","Team code"),
            "first" to tr("Premier jour (1–7)","First day (1–7)"),"last" to tr("Dernier jour inclus (1–7)","Last day inclusive (1–7)"),
            "minutes" to tr("Minutes planifiées par jour","Planned minutes per day"),
            "away" to tr("Minutes absentes sur le segment","Minutes absent across segment"),
            "weight" to tr("Potentiel en % (0–300)","Potential in % (0–300)"))
        fields.forEachIndexed{i,(key,title)->
            PerformanceField("capacity-"+key,title,inputs[i],i>=2){text->
                inputs=inputs.toMutableList().apply{set(i,text)};run=0
            }
        }
        val candidate=runCatching{staffSegment(inputs).also{validateRoster(rows+it,false)}}.getOrNull()
        if(candidate==null && inputs.all{it.isNotBlank()})Text(tr("Vérifiez les codes, jours, chevauchements, minutes et potentiel.",
            "Check codes, dates, overlaps, minutes and potential."),Modifier.testTag("capacity-invalid"))
        Button(enabled=candidate!=null,onClick={
            if(candidate!=null && runCatching{validateRoster(rows+candidate,false)}.isSuccess){
                rows=rows+candidate;inputs=List(7){""};run=0
            }
        },modifier=Modifier.testTag("capacity-add")){Text(tr("Ajouter le segment","Add segment"))}
        rows.forEach{s->
            Text(s.person+" · "+s.team+" · "+anchor.day.minusDays(8L-s.first)+" — "+anchor.day.minusDays(8L-s.last)+
                " · "+s.minutes+" × "+(s.last-s.first+1)+" − "+s.away+" = "+s.available+" min × "+s.potential+" %")
            TextButton(onClick={rows=rows-s;run=0},modifier=Modifier.testTag("capacity-remove-"+s.person+"-"+s.first)){
                Text(tr("Retirer le segment","Remove segment"))
            }
        }
        val ready=runCatching{validateRoster(rows,true)}.isSuccess && rows.any{it.weight>0} && inputs.all{it.isBlank()}
        if(!ready && rows.isNotEmpty())Text(tr("Complétez les sept jours et vérifiez que la capacité pondérée est positive.",
            "Complete the seven days and check for positive weighted capacity."))
        Button(enabled=ready,onClick={run++},modifier=Modifier.testTag("capacity-calculate")){
            Text(tr("Relire et répartir","Verify and allocate"))
        }
        if(run>0 && ready)key(run,rows){
            val snapshot=rows
            VerifiedCalculation(english,read,disconnect,{capacityPlan(anchor,snapshot,it)},
                tr("Objectif manquant ou non comparable.","Missing or incompatible target.")){plan->
                val unit=" "+base.unit
                Text(tr("Objectifs répartis · ","Allocated targets · ")+plan.total+unit,
                    Modifier.testTag("capacity-total").semantics{liveRegion=LiveRegionMode.Polite},style=MaterialTheme.typography.headlineSmall)
                Text(tr("Prorata des minutes disponibles pondérées. Les unités restantes vont aux plus forts restes, puis au code personne et au premier jour.",
                    "Shares use weighted available minutes. Spare units go to the largest remainders, then person code and first day."))
                for((segment,amount) in plan.parts)Text(segment.person+" · "+segment.team+" · "+segment.first+"–"+segment.last+" · "+amount+unit)
                Text(tr("Par personne","By person"),style=MaterialTheme.typography.titleMedium)
                for((id,amount) in plan.people)Text(id+" · "+amount+unit,Modifier.testTag("capacity-agent-"+id))
                Text(tr("Par équipe","By team"),style=MaterialTheme.typography.titleMedium)
                for((id,amount) in plan.teams)Text(id+" · "+amount+unit,Modifier.testTag("capacity-team-"+id))
                Text(tr("Objectifs du journal personnel relu","Verified personal journal targets"),style=MaterialTheme.typography.titleMedium)
                for(day in plan.days){
                    val row=requireNotNull(day.latest)
                    Text(day.day.toString()+" · "+row.values.target+unit+" · v"+row.revision+" · "+row.at+"\n"+row.id)
                }
            }
        }
    }
}
