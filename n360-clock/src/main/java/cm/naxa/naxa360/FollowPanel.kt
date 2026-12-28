package cm.naxa.naxa360

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import java.time.LocalDate

private val Health.title get() = when(this) {
    Health.UNKNOWN -> R.string.follow_unknown
    Health.ACTIVE -> R.string.follow_active
    Health.AT_RISK -> R.string.follow_risk
    Health.DORMANT -> R.string.follow_dormant
    Health.INACTIVE -> R.string.follow_inactive
}
private val ContactEvidence.label get() = when(this) {
    ContactEvidence.VISIT -> R.string.follow_visit
    ContactEvidence.REPLY -> R.string.follow_reply
    ContactEvidence.RENEWAL -> R.string.follow_renew
}

@Composable internal fun FollowPanel(ledger: FollowLedger, owner: BookKey) {
    var refresh by remember { mutableIntStateOf(0) }
    LaunchedEffect(owner) {
        while (true) {
            kotlinx.coroutines.delay(60000)
            refresh++
        }
    }
    val snapshot = key(refresh) { ledger.snapshot(owner) }
    if (snapshot != null) key(owner) { FollowContent(ledger, snapshot) }
}

@Composable private fun FollowContent(ledger: FollowLedger, snap: FollowSnapshot) {
    val owner = snap.owner
    var feedback by remember { mutableStateOf<Int?>(null) }
    var open by remember { mutableStateOf(false) }
    val rule = snap.rule
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        FollowStatus(snap)
        if(snap.status in listOf(Health.AT_RISK,Health.DORMANT,Health.INACTIVE)) {
            if (ledger.reviewed(snap)) Text(stringResource(R.string.follow_reviewed))
            else OutlinedButton({feedback=if(ledger.acknowledge(snap)) null else R.string.follow_invalid},
                Modifier.testTag("follow-ack")) { Text(stringResource(R.string.follow_ack)) }
        }
        AddConfirmation(ledger, owner) { feedback = it }
        feedback?.let { Text(stringResource(it),Modifier.semantics { liveRegion=LiveRegionMode.Polite }) }
        TextButton({open=!open},Modifier.testTag("follow-settings")) {
            Text(stringResource(R.string.follow_policy)+" · v"+rule.version)
        }
        if (open) key(rule.version) { RuleEditor(ledger, rule) { open = false } }
        ledger.reviews.filter { it.snapshot.owner===owner }.asReversed().take(5).forEach {
            Text(it.day.toString()+" · "+stringResource(it.snapshot.status.title)+" · v"+it.snapshot.rule.version,
                style=MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable private fun FollowStatus(snap: FollowSnapshot) {
        Text(stringResource(R.string.follow_title),Modifier.semantics { heading() },
            style=MaterialTheme.typography.titleLarge)
        Text(stringResource(snap.status.title),Modifier.testTag("follow-state"),
            style=MaterialTheme.typography.titleMedium,
            color=if(snap.status==Health.INACTIVE) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.follow_scope),style=MaterialTheme.typography.bodySmall)
        snap.touch?.let {
            Text(stringResource(it.source.label)+" · "+it.day)
            Text(stringResource(R.string.follow_dormant)+" · "+snap.dormantOn)
            Text(stringResource(R.string.follow_inactive)+" · "+snap.inactiveOn)
        }
        if (!snap.canContact) Text(stringResource(R.string.follow_stop))
}

@Composable private fun AddConfirmation(ledger: FollowLedger, owner: BookKey, message: (Int) -> Unit) {
    var date by remember { mutableStateOf("") }
        OutlinedTextField(date,{if(it.length<=10)date=it},Modifier.fillMaxWidth().testTag("follow-date"),
            label={Text(stringResource(R.string.follow_date))},singleLine=true)
        listOf(ContactEvidence.REPLY,ContactEvidence.RENEWAL).forEach { source ->
            OutlinedButton({
                val day = runCatching { LocalDate.parse(date) }.getOrNull()
                if(day!=null && ledger.record(Touch(owner,day,source))) {
                    date=""
                    message(R.string.follow_saved)
                } else message(R.string.follow_invalid)
            },Modifier.fillMaxWidth().testTag("follow-"+source.name)) {Text(stringResource(source.label))}
        }
}

@Composable private fun RuleEditor(ledger: FollowLedger, rule: FollowRule, close: () -> Unit) {
            var months by remember { mutableStateOf(rule.months) }
            var risk by remember { mutableStateOf(rule.riskDays.toString()) }
            var dormant by remember { mutableStateOf(rule.dormancy.toString()) }
            var inactive by remember { mutableStateOf(rule.inactive.toString()) }
            var invalid by remember { mutableStateOf(false) }
            Text(stringResource(R.string.follow_rule_scope))
            FilterChip(months,{months=true},{Text(stringResource(R.string.follow_months))})
            FilterChip(!months,{months=false},{Text(stringResource(R.string.follow_days))})
            val unit = stringResource(if(months) R.string.follow_months else R.string.follow_days)
            RuleNumber(risk,stringResource(R.string.follow_risk)+" · "+stringResource(R.string.follow_days)){risk=it}
            RuleNumber(dormant,stringResource(R.string.follow_dormant)+" · "+unit){dormant=it}
            RuleNumber(inactive,stringResource(R.string.follow_inactive)+" · "+unit){inactive=it}
            if(invalid) Text(stringResource(R.string.follow_bad_rule),color=MaterialTheme.colorScheme.error)
            Button({
                invalid=!ledger.configure(months,risk.toIntOrNull()?:0,dormant.toIntOrNull()?:0,inactive.toIntOrNull()?:0)
                if(!invalid) close()
            }) { Text(stringResource(R.string.follow_apply)) }
}

@Composable private fun RuleNumber(value:String,label:String,update:(String)->Unit) {
                OutlinedTextField(value,{if(it.length<=4 && it.all(Char::isDigit))update(it)},
                    Modifier.fillMaxWidth(),label={Text(label)},singleLine=true)
            }
