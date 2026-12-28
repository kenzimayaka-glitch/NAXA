package cm.naxa.naxa360

import android.os.Bundle
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.StateFlow
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Only the authenticated application host can supply a verified tenant and transport. */
internal class CockpitBinding(
    val tenant: String, val request: CockpitPreviewRead.Request, val port: CockpitPreviewRead.Port,
    alternatives: List<CockpitPreviewRead.Request> = emptyList(),
    val workspace:WorkspaceSource?=null
) {
    // Only expose indicators explicitly supplied for this exact actor, period and unit.
    val indicators = (listOf(request) + alternatives).filter {
        it.tenant == request.tenant && it.subjectId == request.subjectId &&
            it.asOf == request.asOf && it.scope == request.scope && it.type != null
    }.distinctBy { it.type }
}
internal interface CockpitHost {
    // Emit null on logout or revocation. Use a new binding for each scope change.
    val cockpit: StateFlow<CockpitBinding?>
}

@Composable
internal fun BoundCockpit(binding: CockpitBinding?, masking: MutableState<Boolean>? = null) {
    val privacy = masking ?: androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    if (binding == null) {
        ReadScreen(CockpitPreviewRead.load(null, null, null))
        return
    }
    if (binding.request.tenant != binding.tenant || binding.indicators.isEmpty()) {
        ReadScreen(CockpitReadState.project(null, 403, null))
        return
    }
    key(binding) {
        var selected by remember { mutableIntStateOf(0) }
        var overview by remember { mutableStateOf(false) }
        val request = binding.indicators[selected]
        val overviewSelection = remember(binding) { OverviewSelection() }
        if (privacy.value) LaunchedEffect(binding) { overviewSelection.clear() }
        if(overview) {
            IndicatorOverview(binding,privacy,selection=overviewSelection,onBack={overview=false},open={index->
                overviewSelection.restore()
                selected=index
                overview=false
            })
        } else key(request) {
        var attempt by remember { mutableIntStateOf(0) }
        var result by remember { mutableStateOf<CockpitReadState?>(null) }
        LaunchedEffect(attempt) {
            result = withContext(Dispatchers.IO) {
                CockpitPreviewRead.load(binding.port, binding.tenant, request)
            }
        }
        val current = result
        if (current == null) {
            Column(Modifier.safeDrawingPadding().padding(24.dp)) {
                androidx.compose.material3.LinearProgressIndicator()
                Text(stringResource(R.string.cockpit_loading),
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        } else ReadScreen(current, privacy = privacy, type = request.type, picker = {
            fun title(type: CockpitReadState.Type): Int = when (type) {
                CockpitReadState.Type.SCORE -> R.string.cockpit_score
                CockpitReadState.Type.COMMISSION -> R.string.cockpit_commission
                CockpitReadState.Type.TARGET -> R.string.cockpit_target
                CockpitReadState.Type.LIFECYCLE -> R.string.cockpit_lifecycle
            }
            if (binding.indicators.size == 1 && current.status == CockpitReadState.Status.VALIDATED_PREVIEW) {
                Text(stringResource(title(request.type)),Modifier.testTag("cockpit-indicator"),
                    style=MaterialTheme.typography.titleMedium)
            } else if (binding.indicators.size > 1 && current.status != CockpitReadState.Status.ACCESS_DENIED) {
                var expanded by remember { mutableStateOf(false) }
                androidx.compose.foundation.layout.Box {
                    androidx.compose.material3.OutlinedButton(
                        onClick = { expanded = true }, modifier = Modifier.testTag("choose-indicator")
                    ) { Text(stringResource(title(request.type))) }
                    androidx.compose.material3.DropdownMenu(expanded, { expanded = false }) {
                        binding.indicators.forEachIndexed { index, option ->
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(stringResource(title(option.type))) },
                                modifier = Modifier.testTag("indicator-" + option.type.name),
                                onClick = { expanded = false; selected = index }
                            )
                        }
                    }
                }
                androidx.compose.material3.TextButton(onClick={overview=true},modifier=Modifier.testTag("cockpit-overview")){
                    Text(stringResource(R.string.overview_title))
                }
            }
        }) { result = null; attempt++ }
        }
    }
}

class MainActivity : ComponentActivity() {
    // A stopped activity can miss frames. Require a fresh read on every
    // start, even when Compose never observed the intervening stop.
    private val foreground = mutableStateOf<Any?>(null)
    override fun onStart() { super.onStart(); (application as? SessionApplication)?.expireOnResume(); foreground.value = Any() }
    override fun onStop() { foreground.value = null; super.onStop() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        setContent {
            NaxaTheme {
                // The masking choice survives stop/start and recreation.
                // No identity or calculated value is kept outside the key.
                val privacy = androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                val cycle = foreground.value
                if (cycle != null) key(cycle) {
                    val host = application as? CockpitHost
                    val binding = if (host == null) null else host.cockpit.collectAsState().value
                    val provider = (host as? SessionApplication)?.issuer
                    if (binding == null && host is SessionApplication && provider != null && BuildConfig.API_ORIGIN.startsWith("https://"))
                        ActivationEntry(host, provider)
                    else if (host is SessionApplication && (orgConfigured() || binding?.workspace!=null))
                            OrganizationGate(host, binding != null) {
                                val source=binding?.workspace
                                if(source==null) BoundCockpit(binding,privacy)
                                else key(source) { WorkspaceGate(source) { BoundCockpit(binding,privacy) } }
                            }
                        else BoundCockpit(binding, privacy)
                }
            }
        }
    }
}

@Composable
internal fun ReadScreen(state: CockpitReadState, privacy: MutableState<Boolean>? = null,
    type: CockpitReadState.Type? = null, picker: @Composable () -> Unit = {}, onRetry: (() -> Unit)? = null) {
    val english = androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language == "en"
    val verifiedValue = state.value?.takeIf { it.isNotBlank() }?.let { raw ->
        when {
            english && raw.endsWith(" %") -> raw.removeSuffix(" %").replace(',', '.') + "%"
            raw == "active" -> stringResource(R.string.active)
            raw == "inactive" -> stringResource(R.string.inactive)
            raw == "dormant" -> stringResource(R.string.dormant)
            else -> raw
        }
    }
    val message = when (state.status) {
        CockpitReadState.Status.NOT_CONFIGURED -> R.string.not_configured
        CockpitReadState.Status.ACCESS_DENIED -> R.string.access_denied
        CockpitReadState.Status.DATA_UNAVAILABLE -> R.string.data_unavailable
        CockpitReadState.Status.CONFIGURATION_REQUIRED -> R.string.configuration_required
        CockpitReadState.Status.NOT_APPLICABLE -> R.string.not_applicable
        CockpitReadState.Status.SERVICE_UNAVAILABLE -> R.string.service_unavailable
        CockpitReadState.Status.VALIDATED_PREVIEW -> if (verifiedValue == null) R.string.data_unavailable else R.string.verified_scope
        else -> R.string.service_unavailable
    }
    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            NaxaWordmark(compact = true)
            HorizontalDivider()
            Text(stringResource(R.string.kicker), color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge)
            Text(stringResource(R.string.heading), Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineMedium)
            picker()
            val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as? SessionApplication
            if (app != null && app.issuer != null && app.cockpit.value != null) {
                androidx.compose.material3.TextButton(onClick = { app.disconnect() },
                    modifier = Modifier.testTag("cockpit-signout")) {
                    val language = androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language
                    Text(when(language) { "en" -> "Sign out"; "ar" -> "تسجيل الخروج"; else -> "Déconnexion" })
                }
            }
            Text(
                stringResource(message),
                Modifier.testTag("cockpit-read-status").semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyLarge
            )
            if (state.status == CockpitReadState.Status.CONFIGURATION_REQUIRED)
                Text(stringResource(R.string.cockpit_check_policy))
            if (state.status == CockpitReadState.Status.DATA_UNAVAILABLE)
                Text(stringResource(R.string.cockpit_check_source))
            if (onRetry != null && state.status in listOf(CockpitReadState.Status.SERVICE_UNAVAILABLE,
                    CockpitReadState.Status.CONFIGURATION_REQUIRED,CockpitReadState.Status.DATA_UNAVAILABLE)) {
                Button(onClick = onRetry, modifier = Modifier.testTag("cockpit-read-retry")) {
                    Text(stringResource(R.string.retry))
                }
            }
            if (state.status == CockpitReadState.Status.VALIDATED_PREVIEW) {
                verifiedValue?.let { value ->
                    val localPrivacy = remember { mutableStateOf(false) }
                    val masking = privacy ?: localPrivacy
                    val hidden = masking.value
                    if (!hidden) {
                        val direction = if (value.firstOrNull()?.isDigit() == true)
                            androidx.compose.ui.text.style.TextDirection.Ltr
                        else androidx.compose.ui.text.style.TextDirection.Content
                        Text(value, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            style = MaterialTheme.typography.titleLarge.copy(textDirection = direction))
                        if (type == CockpitReadState.Type.COMMISSION) {
                            Text(stringResource(R.string.cockpit_minor_units), Modifier.testTag("cockpit-minor-units"),
                                style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    androidx.compose.material3.TextButton(onClick = { masking.value = !hidden },
                        modifier = Modifier.testTag("cockpit-privacy")) {
                        Text(stringResource(if (hidden) R.string.cockpit_show else R.string.cockpit_hide))
                    }
                    if (!hidden) state.details?.let {
                        IndicatorAdvice(it,state.value)
                        IndicatorDetails(it)
                    }
                    if (onRetry!=null) androidx.compose.material3.OutlinedButton(
                        onClick=onRetry, modifier=Modifier.testTag("cockpit-refresh")
                    ) { Text(stringResource(R.string.cockpit_refresh)) }
                }
            }
        }
    }
}

@Composable
private fun IndicatorDetails(details:CockpitReadState.Details) {
    var expanded by remember(details) { mutableStateOf(false) }
    androidx.compose.material3.TextButton(onClick={expanded=!expanded},modifier=Modifier.testTag("cockpit-details")) {
        Text(stringResource(if(expanded) R.string.cockpit_less else R.string.cockpit_more))
    }
    if(!expanded)return
    val locale=androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val date=java.time.format.DateTimeFormatter.ofLocalizedDateTime(java.time.format.FormatStyle.MEDIUM)
        .withLocale(locale).withZone(java.time.ZoneOffset.UTC).format(java.time.Instant.parse(details.asOf))
    Column(Modifier.testTag("cockpit-source"),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.cockpit_asof,date),style=MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.cockpit_inputs,details.factCount,details.policyVersion))
        details.met?.let { Text(stringResource(if(it) R.string.cockpit_met else R.string.cockpit_unmet)) }
        details.remaining?.let { Text(stringResource(R.string.cockpit_remaining,it)) }
        details.elapsedDays?.let { Text(stringResource(R.string.cockpit_elapsed,it)) }
    }
}
