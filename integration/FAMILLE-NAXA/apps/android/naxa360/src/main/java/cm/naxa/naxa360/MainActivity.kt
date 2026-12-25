package cm.naxa.naxa360

import android.os.Bundle
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.StateFlow
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
    alternatives: List<CockpitPreviewRead.Request> = emptyList()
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
internal fun BoundCockpit(binding: CockpitBinding?) {
    if (binding == null) {
        ReadScreen(CockpitPreviewRead.load(null, null, null))
        return
    }
    if (binding.request.tenant != binding.tenant || binding.indicators.isEmpty()) {
        ReadScreen(CockpitReadState.project(null, 403, null))
        return
    }
    // One privacy choice for every indicator, including retries and rotation.
    val privacy = androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    key(binding) {
        var selected by remember { mutableIntStateOf(0) }
        val request = binding.indicators[selected]
        key(request) {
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
                Text(if (androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language == "en")
                    "Loading indicators…" else "Chargement des indicateurs…",
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        } else ReadScreen(current, privacy = privacy, picker = {
            if (binding.indicators.size > 1 && current.status != CockpitReadState.Status.ACCESS_DENIED) {
                val english = androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language == "en"
                var expanded by remember { mutableStateOf(false) }
                fun title(type: CockpitReadState.Type): String = when (type) {
                    CockpitReadState.Type.SCORE -> "Score"
                    CockpitReadState.Type.COMMISSION -> "Commission"
                    CockpitReadState.Type.TARGET -> if (english) "Target" else "Objectif"
                    CockpitReadState.Type.LIFECYCLE -> if (english) "Lifecycle" else "Cycle de vie"
                }
                androidx.compose.foundation.layout.Box {
                    androidx.compose.material3.OutlinedButton(
                        onClick = { expanded = true }, modifier = Modifier.testTag("choose-indicator")
                    ) { Text(title(request.type)) }
                    androidx.compose.material3.DropdownMenu(expanded, { expanded = false }) {
                        binding.indicators.forEachIndexed { index, option ->
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(title(option.type)) },
                                modifier = Modifier.testTag("indicator-" + option.type.name),
                                onClick = { expanded = false; selected = index }
                            )
                        }
                    }
                }
            }
        }) { result = null; attempt++ }
        }
    }
}

class MainActivity : ComponentActivity() {
    private val visible = mutableStateOf(false)
    override fun onStart() { super.onStart(); visible.value = true }
    override fun onStop() { visible.value = false; super.onStop() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val colors = if (isSystemInDarkTheme()) darkColorScheme(primary = Color(0xFFA7CDC2))
            else lightColorScheme(primary = Color(0xFF185448))
            MaterialTheme(colorScheme = colors) {
                if (visible.value) {
                    val host = application as? CockpitHost
                    if (host == null) BoundCockpit(null)
                    else BoundCockpit(host.cockpit.collectAsState().value)
                }
            }
        }
    }
}

@Composable
internal fun ReadScreen(state: CockpitReadState, privacy: MutableState<Boolean>? = null, picker: @Composable () -> Unit = {}, onRetry: (() -> Unit)? = null) {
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
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium)
            HorizontalDivider()
            Text(stringResource(R.string.kicker), color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge)
            Text(stringResource(R.string.heading), Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineMedium)
            picker()
            Text(
                stringResource(message),
                Modifier.testTag("cockpit-read-status").semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyLarge
            )
            if (state.status == CockpitReadState.Status.SERVICE_UNAVAILABLE && onRetry != null) {
                Button(onClick = onRetry, modifier = Modifier.testTag("cockpit-read-retry")) {
                    Text(stringResource(R.string.retry))
                }
            }
            if (state.status == CockpitReadState.Status.VALIDATED_PREVIEW) {
                verifiedValue?.let { value ->
                    val localPrivacy = remember { mutableStateOf(false) }
                    val masking = privacy ?: localPrivacy
                    val hidden = masking.value
                    if (!hidden) Text(value, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.titleLarge)
                    androidx.compose.material3.TextButton(onClick = { masking.value = !hidden },
                        modifier = Modifier.testTag("cockpit-privacy")) {
                        Text(if (hidden) {
                            if (english) "Show value" else "Afficher la valeur"
                        } else if (english) "Hide value" else "Masquer la valeur")
                    }
                }
            }
        }
    }
}
