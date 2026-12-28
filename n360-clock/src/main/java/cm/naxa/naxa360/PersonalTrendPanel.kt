package cm.naxa.naxa360

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import kotlinx.coroutines.*

@Composable
internal fun PersonalTrendPanel(
    anchor:PersonalDay,english:Boolean,read:(LocalDate)->PersonalDay,disconnect:()->Unit
){
    if(anchor.latest==null || anchor.day>anchor.today || anchor.day<LocalDate.of(1,1,8))return
    fun tr(fr:String,en:String)=if(english)en else fr
    var open by remember(anchor){mutableStateOf(false)}
    OutlinedButton(onClick={open=!open},modifier=Modifier.testTag("trend-open")){
        Text(if(open)tr("Fermer la comparaison","Close comparison")
            else tr("Comparer aux 7 jours précédents","Compare with the previous 7 days"))
    }
    if(!open)return
    var report by remember(anchor){mutableStateOf<PersonalTrend?>(null)}
    var error by remember(anchor){mutableStateOf("")}
    LaunchedEffect(anchor){
        try {
            report=withContext(Dispatchers.IO){
                val context=currentCoroutineContext()
                personalTrend(anchor){ date -> context.ensureActive(); read(date) }
            }
        } catch(e:CancellationException){throw e}
          catch(_:PersonalRefused){disconnect()}
          catch(_:PersonalConflict){
            error=tr("Le journal a changé. Relisez la journée avant de comparer.",
                "Your log changed. Reload this day before comparing.")
          } catch(_:Exception){
            error=tr("Comparaison indisponible. Fermez la comparaison puis réessayez.",
                "Comparison unavailable. Close the comparison and try again.")
          }
    }
    val result=report
    when {
        error.isNotEmpty()->Text(error,Modifier.testTag("trend-error").semantics{liveRegion=LiveRegionMode.Polite})
        result==null->LinearProgressIndicator(Modifier.fillMaxWidth())
        else->TrendCard(result,english)
    }
}

@Composable private fun TrendCard(result:PersonalTrend,english:Boolean) {
    fun tr(fr:String,en:String)=if(english)en else fr
    val unit=" "+result.goal.unit
    ElevatedCard(Modifier.fillMaxWidth()){
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(tr("Bilan des 7 jours précédents","Previous 7 days"),style=MaterialTheme.typography.titleMedium,
                modifier=Modifier.semantics{heading()})
            Text(result.count.toString()+tr(" sur 7 · même libellé et même unité, avec réalisation.",
                " of 7 · matching name and unit with a recorded result."),
                Modifier.testTag("trend-count").semantics{liveRegion=LiveRegionMode.Polite})
            result.metrics?.let { stats ->
                Text(result.amount.toString()+" / "+result.target+unit+" · "+stats.percent(english),
                    Modifier.testTag("trend-total"),style=MaterialTheme.typography.titleLarge)
            }
            val estimate=result.estimate
            if(estimate==null){
                Text(tr("Estimation indisponible. Il faut sept journées comparables et renseignées.",
                    "Estimate unavailable. All seven days must have comparable results."))
            } else {
                Text(tr("Estimation pour le ","Estimate for ")+result.day+" · "+estimate.median+unit,
                    Modifier.testTag("trend-estimate"),style=MaterialTheme.typography.titleMedium)
                Text(tr("Médiane des sept réalisations. Valeurs observées de ","Median of seven results. Observed values from ")+
                    estimate.low+tr(" à "," to ")+estimate.high+unit+".")
                Text(tr("Écart absolu de la veille par rapport à la médiane des cinq jours précédents · ",
                    "Yesterday’s absolute difference from the median of the five preceding days · ")+estimate.lastError+unit)
                val difference=(result.goal.actual?:estimate.median)-result.goal.target
                val qualifier=if(result.goal.actual==null)tr("Selon cette estimation, ","Based on this estimate, ")
                    else tr("Selon votre déclaration, ","Based on your recorded result, ")
                Text(qualifier+when {
                    difference<0->tr("il reste ","you still need ")+(-difference)+unit+"."
                    difference>0->tr("la cible est dépassée de ","you exceed the target by ")+difference+unit+"."
                    else->tr("la cible est atteinte.","you meet the target.")
                })
            }
            HorizontalDivider()
            Text(tr("Déclarations relues séparément, heure de Douala.","Individual readings in Douala time."))
            val maximum = result.plotMaximum()
            if (maximum != null) TrendLegend()
            result.history.asReversed().forEach { point ->
                val record=point.record
                val detail=when {
                    record==null->tr("Aucun objectif","No goal")
                    !result.comparable(record)->tr("Autre objectif ou unité","Different goal or unit")
                    record.values.actual==null->tr("Réalisation inconnue","Unknown result")
                    else->record.values.actual.toString()+" / "+record.values.target+unit+" · v"+record.revision
                }
                Text(point.day.toString()+" · "+detail)
                val values = record?.takeIf { result.comparable(it) }?.values
                if (values != null && maximum != null) {
                    values.actual?.let { TrendMeasure(it, values.target, maximum, point.day.toString()) }
                }
            }
        }
    }
}
