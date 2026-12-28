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
import kotlinx.coroutines.*

@Composable
internal fun WeekdayPanel(
    anchor:PersonalDay,english:Boolean,read:(LocalDate)->PersonalDay,disconnect:()->Unit
) {
    if(anchor.latest==null || anchor.day<LocalDate.of(1,3,12) || anchor.day>anchor.today.plusDays(7))return
    fun tr(fr:String,en:String)=if(english)en else fr
    var open by remember(anchor){mutableStateOf(false)}
    OutlinedButton(onClick={open=!open},modifier=Modifier.testTag("season-open")){
        Text(if(open)tr("Fermer la prévision","Close forecast") else tr("Prévoir par jour de semaine","Forecast by weekday"))
    }
    if(!open)return
    var model by remember(anchor){mutableStateOf<WeekdayForecast?>(null)}
    var notice by remember(anchor){mutableStateOf("")}
    LaunchedEffect(anchor){
        try{
            model=withContext(Dispatchers.IO){
                val job=currentCoroutineContext()
                weekdayForecast(anchor){date->job.ensureActive();read(date)}
            }
        }catch(e:CancellationException){throw e}
         catch(_:PersonalRefused){ open=false;disconnect() }
         catch(_:PersonalConflict){
            notice=tr("Le journal a changé. Relisez le jour choisi avant de recommencer.",
                "The journal changed. Reload the selected day before trying again.")
         }
         catch(_:Exception){
            notice=tr("Historique indisponible. Fermez la prévision puis réessayez.",
                "History unavailable. Close the forecast and try again.")
         }
    }
    val result=model
    when{
        notice.isNotEmpty()->Text(notice,Modifier.testTag("season-error").semantics{liveRegion=LiveRegionMode.Polite})
        result==null->{
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(tr("Vérification des huit semaines précédentes…","Checking the preceding eight weeks…"))
        }
        else->ForecastSummary(result,english)
    }
}

@Composable
private fun ForecastSummary(model:WeekdayForecast,english:Boolean){
    fun tr(fr:String,en:String)=if(english)en else fr
    val unit=" "+model.goal.unit
    var details by remember(model){mutableStateOf(false)}
    ElevatedCard(modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Text(model.goal.label+" · "+model.date,style=MaterialTheme.typography.titleMedium,
                modifier=Modifier.semantics{heading()})
            Text(tr("Même jour de semaine · ","Same weekday · ")+model.observed+tr(" sur 8 comparables"," of 8 comparable"),
                Modifier.testTag("season-coverage").semantics{liveRegion=LiveRegionMode.Polite})
            val band=model.band
            if(band==null)Text(tr(
                "Prévision indisponible. Il faut huit résultats de même libellé et unité. Les journées incomplètes sont exclues.",
                "Forecast unavailable. Eight matching results with the same name and unit are required. Unfinished days are excluded."))
            else{
                if(model.vintages==null)Text(tr(
                    "Simulation rétrospective uniquement. Certaines versions manquent à la date voulue. Les calculs utilisent les dernières données, corrections incluses.",
                    "Retrospective simulation only. Some versions were unavailable at the cutoffs. Calculations use the latest data including corrections."),
                    Modifier.testTag("season-simulation"))
                else Text(tr(
                    "Contrôle à date. Chaque prévision utilise les versions disponibles avant minuit à Douala au début de la journée visée. Résultats évalués avant le ",
                    "As-of check. Each forecast uses versions available before midnight in Douala at the start of its day. Outcomes evaluated before ")+model.date,
                    Modifier.testTag("season-asof"))
                Text(tr("Estimation · ","Estimate · ")+band.estimate+unit,style=MaterialTheme.typography.headlineSmall,
                    modifier=Modifier.testTag("season-estimate"))
                Text(tr("Médiane des trois dernières semaines. Fourchette indicative · ",
                    "Median of the last three weeks. Indicative range · ")+band.low+" – "+band.high+unit)
                Text(tr("Erreur absolue moyenne sur cinq prévisions rétrospectives · ",
                    "Mean absolute error across five historical predictions · ")+
                    (if(english)band.meanError.toPlainString() else band.meanError.toPlainString().replace('.',','))+unit,
                    Modifier.testTag("season-backtests"))
                Text(tr("La plus grande erreur observée détermine la fourchette. Aucun niveau de confiance garanti.",
                    "The largest observed error sets the range. No confidence level is guaranteed."))
                Text(when{
                    band.high<model.goal.target->tr("La cible dépasse le haut de la fourchette. Examinez les opportunités ouvertes.",
                        "The target exceeds the upper range. Review open opportunities.")
                    band.low>=model.goal.target->tr("La fourchette atteint la cible même à sa borne basse.",
                        "Even the lower range reaches the target.")
                    else->tr("La cible se situe dans la fourchette. Surveillez les prochains résultats.",
                        "The target is within range. Monitor upcoming results.")
                })
            }
            TextButton(onClick={details=!details},modifier=Modifier.testTag("season-detail")){
                Text(if(details)tr("Masquer les sources","Hide details") else tr("Vérifier les calculs","Inspect calculations"))
            }
            if(details){
                for(point in model.samples){
                    val evaluation=band?.checks?.firstOrNull{it.day==point.day}
                    val title=point.day.toString()+" · "+if(point.value==null)
                        tr("Absent ou non comparable","Missing or not comparable")
                    else point.value.toString()+unit+" · v"+point.revision
                    Text(title+if(evaluation==null)"" else
                        tr(" · prévu "," · predicted ")+evaluation.estimate+tr(" · erreur "," · error ")+evaluation.error)
                    if(evaluation!=null)Text(tr("Sources · ","Inputs · ")+evaluation.inputs.joinToString(" / "){
                        it.day.toString()+" v"+it.revision+" = "+it.value
                    },Modifier.testTag("season-inputs-"+point.day))
                }
            }
            HorizontalDivider()
            OpportunityPanel(model,english)
        }
    }
}

@Composable
private fun OpportunityPanel(model:WeekdayForecast,english:Boolean){
    fun tr(fr:String,en:String)=if(english)en else fr
    val unit=" "+model.goal.unit
    val rows=remember(model){mutableStateListOf<Opportunity>()}
    var reference by remember(model){mutableStateOf("")}
    var amount by remember(model){mutableStateOf("")}
    var chance by remember(model){mutableStateOf("")}
    Text(tr("Opportunités en cours","Open opportunities"),style=MaterialTheme.typography.titleMedium,
        modifier=Modifier.semantics{heading()})
    Text(tr("Pour le ","For ")+model.date+tr(", saisissez seulement les montants encore possibles, en ",
        ", enter only pending amounts in ")+model.goal.unit+tr(". Simulation effacée à la fermeture.",
        ". This simulation is cleared when closed."))
    OutlinedTextField(reference,{if(it.length<=40)reference=it},singleLine=true,
        label={Text(tr("Référence unique","Unique reference"))},
        modifier=Modifier.fillMaxWidth().testTag("pipeline-ref"))
    OutlinedTextField(amount,{if(it.length<=12)amount=it},singleLine=true,
        keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),
        label={Text(tr("Valeur en ","Value in ")+model.goal.unit)},
        modifier=Modifier.fillMaxWidth().testTag("pipeline-amount"))
    OutlinedTextField(chance,{if(it.length<=3)chance=it},singleLine=true,
        keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),
        label={Text(tr("Probabilité de succès (%)","Win probability (%)"))},
        modifier=Modifier.fillMaxWidth().testTag("pipeline-chance"))
    val candidate=runCatching{
        require(amount.matches(Regex("[0-9]{1,12}")) && chance.matches(Regex("[0-9]{1,3}")))
        Opportunity(reference.trim(),model.date,model.goal.unit,amount.toLong(),chance.toInt()).also{
            model.project(rows+it)
        }
    }.getOrNull()
    if(rows.size>=20)Text(tr("Limite de 20 opportunités atteinte.","Limit of 20 opportunities reached."))
    else if(rows.any{it.reference.equals(reference.trim(),ignoreCase=true)})Text(
        tr("Référence déjà utilisée.","Reference already used."),Modifier.testTag("pipeline-duplicate"),color=MaterialTheme.colorScheme.error)
    else if(reference.isNotEmpty() && amount.isNotEmpty() && chance.isNotEmpty() && candidate==null)
        Text(tr("Vérifiez la référence, le montant positif et la probabilité de 0 à 100.",
            "Check the reference, positive amount and probability from 0 to 100."),color=MaterialTheme.colorScheme.error)
    Button(enabled=candidate!=null,onClick={
        if(candidate!=null && runCatching{model.project(rows+candidate)}.isSuccess){
            rows.add(candidate);reference="";amount="";chance=""
        }
    },modifier=Modifier.testTag("pipeline-add")){Text(tr("Ajouter au scénario","Add to scenario"))}
    for(row in rows){
        Text(row.reference+" · "+row.amount+" × "+row.probability+" % = "+weightedUnits(row.weight,english)+unit)
        TextButton(onClick={rows.remove(row)},modifier=Modifier.testTag("pipeline-remove-"+row.reference)){
            Text(tr("Retirer ","Remove ")+row.reference)
        }
    }
    if(rows.isNotEmpty()){
        val outcome=model.project(rows)
        Text(tr("Total pondéré · ","Weighted total · ")+weightedUnits(outcome.expected,english)+" / "+outcome.possible+unit,
            Modifier.testTag("pipeline-total").semantics{liveRegion=LiveRegionMode.Polite},style=MaterialTheme.typography.titleMedium)
        if(outcome.gap==null)Text(tr("Réalisation inconnue. Écart à la cible indisponible.",
            "Current result unknown. Target gap unavailable."))
        else Text(tr("Reste après réalisation et opportunités pondérées · ",
            "Remaining after actuals and weighted opportunities · ")+weightedUnits(outcome.gap,english)+unit,
            Modifier.testTag("pipeline-gap"))
        outcome.scenarios?.let{totals->
            Text(tr("Réalisation incluse · aucune vente supplémentaire, scénario pondéré, toutes les ventes · ",
                "Including actuals · no extra sales, weighted scenario, all sales · ")+
                totals.joinToString(" / "){weightedUnits(it,english)}+unit,Modifier.testTag("pipeline-scenarios"))
        }
        Text(tr("La prévision historique est indépendante. Les probabilités saisies ne confirment aucune vente.",
            "The historical forecast is separate. The supplied probabilities do not confirm any sale."))
    }
}
