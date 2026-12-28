package cm.naxa.naxa360

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal enum class OverviewFilter { ALL, ACTION, INCOMPLETE }

internal class OverviewSelection {
    var active by mutableStateOf(OverviewFilter.ALL)
        private set
    var saved by mutableStateOf<OverviewFilter?>(null)
        private set
    fun choose(next: OverviewFilter) { active = next }
    fun pin() { saved = active }
    fun forget() { saved = null }
    fun restore() { active = saved ?: OverviewFilter.ALL }
    fun clear() { forget(); restore() }
}

internal data class OverviewRow(val index:Int,val type:CockpitReadState.Type,val state:CockpitReadState) {
    val attention=state.details?.met==false || (type==CockpitReadState.Type.LIFECYCLE &&
        state.value in setOf("dormant","inactive"))
    val unavailable=state.status in setOf(CockpitReadState.Status.SERVICE_UNAVAILABLE,
        CockpitReadState.Status.CONFIGURATION_REQUIRED,CockpitReadState.Status.DATA_UNAVAILABLE,
        CockpitReadState.Status.NOT_CONFIGURED)
}
internal sealed interface OverviewResult {
    data object Denied:OverviewResult
    data class Report(val rows:List<OverviewRow>):OverviewResult {
        fun select(filter:OverviewFilter)=when(filter){
            OverviewFilter.ALL->rows
            OverviewFilter.ACTION->rows.filter{it.attention}
            OverviewFilter.INCOMPLETE->rows.filter{it.unavailable}
        }
    }
}

// Reuse only the original request objects authorised by the binding. Requests
// are independent. Do not combine percentages, add estimates or cache a batch.
internal suspend fun loadOverview(binding:CockpitBinding):OverviewResult {
    if(binding.request.tenant!=binding.tenant || binding.indicators.size !in 1..4)return OverviewResult.Denied
    val rows=mutableListOf<OverviewRow>()
    for((index,request) in binding.indicators.withIndex()){
        currentCoroutineContext().ensureActive()
        val state=CockpitPreviewRead.load(binding.port,binding.tenant,request)
        if(state.status==CockpitReadState.Status.ACCESS_DENIED)return OverviewResult.Denied
        val safe=if(state.status==CockpitReadState.Status.VALIDATED_PREVIEW && state.details==null)
            CockpitReadState.project(request.type,503,null) else state
        rows.add(OverviewRow(index,request.type,safe))
    }
    return OverviewResult.Report(rows.toList())
}

@Composable
internal fun IndicatorOverview(binding:CockpitBinding,privacy:MutableState<Boolean>,
    onBack:()->Unit,open:(Int)->Unit, selection: OverviewSelection = remember(binding) { OverviewSelection() }) {
    BackHandler { onBack() }
    var revision by remember(binding){mutableIntStateOf(0)}
    val hidden=privacy.value
    val locale=LocalConfiguration.current.locales[0]
    key(binding,revision,hidden){
        var state by remember{mutableStateOf<OverviewResult?>(null)}
        val filter = selection.active
        LaunchedEffect(Unit){
            if (hidden) selection.clear() else {
                val result=withContext(Dispatchers.IO){loadOverview(binding)}
                if (result == OverviewResult.Denied) selection.clear()
                state=result
            }
        }
        val current=state
        Surface(Modifier.fillMaxSize()){
            Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement=Arrangement.spacedBy(12.dp)){
                TextButton(onClick=onBack,modifier=Modifier.testTag("overview-back")){
                    Text(stringResource(R.string.overview_back))
                }
                Text(stringResource(R.string.overview_title),Modifier.semantics{heading()},
                    style=MaterialTheme.typography.headlineMedium)
                if(current!=OverviewResult.Denied) {
                    OutlinedButton(onClick={privacy.value=!hidden},modifier=Modifier.testTag("overview-privacy")){
                        Text(stringResource(if(hidden)R.string.overview_show else R.string.overview_hide))
                    }
                }
                if(!hidden)when(current){
                    null -> Text(stringResource(R.string.cockpit_loading))
                    OverviewResult.Denied -> Text(stringResource(R.string.access_denied),
                        Modifier.testTag("overview-denied").semantics{liveRegion=LiveRegionMode.Polite})
                    is OverviewResult.Report -> {
                        val date=DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withLocale(locale)
                            .withZone(ZoneOffset.UTC).format(Instant.parse(binding.request.asOf))
                        Text(stringResource(R.string.cockpit_asof,date))
                        Text(stringResource(R.string.overview_independent),style=MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.overview_counts,current.rows.size,
                            current.select(OverviewFilter.ACTION).size,current.select(OverviewFilter.INCOMPLETE).size),
                            Modifier.testTag("overview-counts").semantics{liveRegion=LiveRegionMode.Polite},
                            style=MaterialTheme.typography.titleMedium)
                        Column {
                            OverviewFilter.entries.forEach { candidate->
                                FilterChip(selected=candidate==filter,onClick={selection.choose(candidate)},
                                    modifier=Modifier.testTag("overview-filter-"+candidate.name),label={
                                        Text(stringResource(when(candidate){
                                            OverviewFilter.ALL->R.string.overview_all
                                            OverviewFilter.ACTION->R.string.overview_action
                                            OverviewFilter.INCOMPLETE->R.string.overview_incomplete
                                        }))
                                    })
                            }
                        }
                        if(selection.saved != filter) {
                            TextButton(onClick=selection::pin,modifier=Modifier.testTag("overview-pin")) {
                                Text(stringResource(R.string.overview_pin))
                            }
                        }
                        if(selection.saved != null) {
                            if(selection.saved != filter) {
                                TextButton(onClick=selection::restore,modifier=Modifier.testTag("overview-restore")) {
                                    Text(stringResource(R.string.overview_restore))
                                }
                            }
                            TextButton(onClick=selection::forget,modifier=Modifier.testTag("overview-forget")) {
                                Text(stringResource(R.string.overview_forget))
                            }
                        }
                        OutlinedButton(onClick={revision++},modifier=Modifier.testTag("overview-refresh")){
                            Text(stringResource(R.string.overview_refresh))
                        }
                        val visible=current.select(filter)
                        if(visible.isEmpty())Text(stringResource(R.string.overview_empty))
                        visible.forEach { row->OverviewItem(row){open(row.index)} }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewItem(row:OverviewRow,open:()->Unit){
    val state=row.state
    val language=LocalConfiguration.current.locales[0].language
    val title=when(row.type){
        CockpitReadState.Type.TARGET->R.string.cockpit_target
        CockpitReadState.Type.SCORE->R.string.cockpit_score
        CockpitReadState.Type.LIFECYCLE->R.string.cockpit_lifecycle
        CockpitReadState.Type.COMMISSION->R.string.cockpit_commission
    }
    val colors=MaterialTheme.colorScheme
    val background=when{
        row.attention->colors.tertiaryContainer
        row.unavailable->colors.surfaceVariant
        else->colors.surface
    }
    Surface(Modifier.fillMaxWidth().testTag("overview-row-"+row.type.name),shape=MaterialTheme.shapes.medium,
        color=background,border=androidx.compose.foundation.BorderStroke(1.dp,colors.outlineVariant)){
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text(stringResource(title),Modifier.semantics{heading()},style=MaterialTheme.typography.titleMedium)
            val raw=state.value
            val value=when(state.status){
                CockpitReadState.Status.DATA_UNAVAILABLE->stringResource(R.string.data_unavailable)
                CockpitReadState.Status.CONFIGURATION_REQUIRED->stringResource(R.string.configuration_required)
                CockpitReadState.Status.NOT_APPLICABLE->stringResource(R.string.not_applicable)
                CockpitReadState.Status.VALIDATED_PREVIEW->when(raw){
                    "dormant"->stringResource(R.string.dormant)
                    "inactive"->stringResource(R.string.inactive)
                    "active"->stringResource(R.string.active)
                    else->if(language=="en" && raw.endsWith(" %")) raw.removeSuffix(" %").replace(',','.')+"%" else raw
                }
                else->stringResource(R.string.service_unavailable)
            }
            Text(value,style=MaterialTheme.typography.titleLarge)
            state.details?.let { details->
                if(row.type==CockpitReadState.Type.COMMISSION)Text(stringResource(R.string.cockpit_minor_units))
                if(details.met==true)Text(stringResource(R.string.cockpit_goal_done))
                if(details.met==false)Text(stringResource(when(details.direction){
                    "higher"->R.string.cockpit_gap_up
                    "lower"->R.string.cockpit_gap_down
                    else->R.string.cockpit_gap_review
                },requireNotNull(details.remaining)))
                if(row.type==CockpitReadState.Type.LIFECYCLE && row.attention)
                    Text(stringResource(if(raw=="inactive")R.string.cockpit_reactivate else R.string.cockpit_follow_up,
                        requireNotNull(details.elapsedDays)))
                Text(stringResource(R.string.cockpit_inputs,details.factCount,details.policyVersion),
                    style=MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick=open,modifier=Modifier.testTag("overview-open-"+row.type.name)){
                Text(stringResource(R.string.overview_open,stringResource(title)))
            }
        }
    }
}
