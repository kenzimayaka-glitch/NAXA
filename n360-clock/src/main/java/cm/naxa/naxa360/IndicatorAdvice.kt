package cm.naxa.naxa360

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

internal data class GapPlan(val regularDays:Int,val units:Long,val extraDays:Int)

// Only divide the server-confirmed gap. The user supplies the horizon.
// No inferred attendance, exchange rates, forecasts or changes to a target.
internal fun gapPlan(gap:Long,days:String):GapPlan? {
    if(gap !in 1L..9_007_199_254_740_991L || days.length !in 1..4 ||
        days.any { !it.isDigit() })return null
    val count=days.toIntOrNull()?.takeIf { it in 1..3660 } ?: return null
    val extra=(gap%count).toInt()
    return GapPlan(count-extra,gap/count,extra)
}

@Composable
internal fun IndicatorAdvice(details:CockpitReadState.Details,value:String?) {
    val met=details.met
    val days=details.elapsedDays
    val remaining=details.remaining
    val message=when {
        met==true -> stringResource(R.string.cockpit_goal_done)
        met==false && remaining!=null -> stringResource(when(details.direction) {
            "higher" -> R.string.cockpit_gap_up
            "lower" -> R.string.cockpit_gap_down
            else -> R.string.cockpit_gap_review
        },remaining)
        days!=null && value=="dormant" -> stringResource(R.string.cockpit_follow_up,days)
        days!=null && value=="inactive" -> stringResource(R.string.cockpit_reactivate,days)
        else -> return
    }
    val bg=if(met==true)MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer
    Surface(color=bg,shape=MaterialTheme.shapes.medium,modifier=Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text(message,Modifier.testTag("cockpit-alert").semantics{ liveRegion=LiveRegionMode.Polite },
                style=MaterialTheme.typography.titleMedium)
            if(met==false && remaining!=null && details.direction!=null) {
                var expanded by remember(details){ mutableStateOf(false) }
                TextButton(onClick={expanded=!expanded},modifier=Modifier.testTag("cockpit-plan")) {
                    Text(stringResource(if(expanded) R.string.cockpit_plan_close else R.string.cockpit_plan_open))
                }
                if(expanded) {
                    var input by remember(details){ mutableStateOf("") }
                    val plan=gapPlan(remaining,input)
                    Text(stringResource(R.string.cockpit_plan_notice))
                    OutlinedTextField(value=input,onValueChange={input=it.take(12)},singleLine=true,
                        label={Text(stringResource(R.string.cockpit_days))},
                        keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),
                        isError=input.isNotEmpty() && plan==null,
                        modifier=Modifier.fillMaxWidth().testTag("cockpit-days"))
                    if(plan==null && input.isNotEmpty())Text(stringResource(R.string.cockpit_invalid_days))
                    if(plan!=null) {
                        Column(Modifier.testTag("cockpit-breakdown").semantics{ liveRegion=LiveRegionMode.Polite }) {
                            if(plan.extraDays>0)Text(stringResource(R.string.cockpit_distribution,plan.extraDays,plan.units+1))
                            if(plan.regularDays>0)Text(stringResource(R.string.cockpit_distribution,plan.regularDays,plan.units))
                        }
                    }
                }
            }
        }
    }
}
