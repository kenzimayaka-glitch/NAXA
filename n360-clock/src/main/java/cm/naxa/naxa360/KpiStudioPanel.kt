package cm.naxa.naxa360

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import java.time.LocalDate

@Composable internal fun KpiStudioPanel(english:Boolean,owner:PersonalConnection,anchor:PersonalDay,disconnect:()->Unit){
    if(anchor.latest==null || anchor.day>anchor.today || anchor.day.year<=1)return
    var expanded by remember(owner,anchor){mutableStateOf(false)}
    OutlinedButton(onClick={expanded=!expanded},modifier=Modifier.testTag("studio-toggle")){
        Text(if(english)if(expanded)"Close indicators" else "Explore my indicators"
            else if(expanded)"Fermer les indicateurs" else "Explorer mes indicateurs")
    }
    if(expanded)KpiStudioView(anchor,english,{owner.load(it)},disconnect)
}

@Composable internal fun KpiStudioView(anchor:PersonalDay,english:Boolean,read:(LocalDate)->PersonalDay,disconnect:()->Unit){
    fun tr(fr:String,en:String)=if(english)en else fr
    var horizon by remember(anchor){mutableStateOf(7)}
    var minimise by remember(anchor){mutableStateOf(false)}
    var pick by remember(anchor){mutableStateOf(KpiMeasure.DAILY)}
    var seq by remember(anchor){mutableStateOf(0)}
    var data by remember(anchor,horizon,seq){mutableStateOf<KpiSeries?>(null)}
    var failed by remember(anchor,horizon,seq){mutableStateOf(false)}
    LaunchedEffect(anchor,horizon,seq){
        try {
            data=withContext(Dispatchers.IO){
                val job=currentCoroutineContext()
                readKpiSeries(anchor,horizon){job.ensureActive();read(it)}
            }
        }catch(e:CancellationException){throw e}
        catch(_:PersonalRefused){data=null;failed=true;disconnect()}
        catch(_:Exception){data=null;failed=true}
    }
    Text(tr("Source · journal personnel, jours clos avant le ","Source · personal journal, completed days before ")+anchor.day)
    Row(horizontalArrangement=Arrangement.spacedBy(2.dp)){
        for(n in listOf(1,7,14,28)){
            FilterChip(selected=horizon==n,onClick={horizon=n},label={Text("$n "+tr("j","d"))},modifier=Modifier.testTag("studio-days-"+n))
        }
    }
    TextButton(onClick={seq++},modifier=Modifier.testTag("studio-refresh")){Text(tr("Relire le journal","Refresh journal"))}
    val report=data
    when {
        failed->Text(tr("Données indisponibles ou modifiées. Relisez le journal.","Source unavailable or changed. Refresh journal."),Modifier.testTag("studio-failed"))
        report==null->LinearProgressIndicator()
        else->{
            Text(report.caption+" · "+report.rows.size+" / "+horizon+tr(" jours mesurés"," observed days"),Modifier.testTag("studio-count"))
            if(report.ignored>0)Text(tr("Jours absents, incomplets ou non comparables exclus.","Missing, incomplete or incompatible days excluded."))
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                FilterChip(!minimise,{minimise=false},{Text(tr("Augmenter","Increase"))},Modifier.testTag("studio-up"))
                FilterChip(minimise,{minimise=true},{Text(tr("Réduire","Reduce"))},Modifier.testTag("studio-down"))
            }
            Text(tr("x = réalisé, t = cible, n = jours mesurés, s = sens choisi (+1 ou −1).",
                "x = actual, t = target, n = observed days, s = direction (+1 or −1)."))
            for(k in KpiMeasure.values()){
                val label=if(english)k.en else k.fr
                val units=when(k.kind){'%'->"%";'d'->tr("jours","days");'a'->report.unit+tr("/jour","/day");else->report.unit}
                val raw=report.result(k,minimise)?.toPlainString()
                val amount=if(raw==null)"—" else (if(english)raw else raw.replace('.',','))+" "+units
                TextButton(onClick={pick=k},modifier=Modifier.fillMaxWidth().testTag("studio-"+k.name)){
                    Text("$label · $amount")
                }
            }
            Text((if(english)pick.en else pick.fr)+" · "+pick.formula,Modifier.testTag("studio-formula"),style=MaterialTheme.typography.titleMedium)
            for(row in report.rows){
                Text(row.day.toString()+" · "+row.value.actual+" / "+row.value.target+" "+report.unit+" · v"+row.revision+"\n"+row.id,
                    Modifier.testTag("studio-source-"+row.day),style=MaterialTheme.typography.bodySmall)
            }
        }
    }
}
