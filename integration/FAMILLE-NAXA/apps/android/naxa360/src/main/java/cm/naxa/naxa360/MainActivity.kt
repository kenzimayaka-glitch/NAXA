package cm.naxa.naxa360

import android.os.Bundle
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val colors = if (isSystemInDarkTheme()) darkColorScheme(primary = Color(0xFFA7CDC2))
            else lightColorScheme(primary = Color(0xFF185448))
            MaterialTheme(colorScheme = colors) {
                ReadScreen(CockpitPreviewRead.load(null, null, null))
            }
        }
    }
}

@Composable
internal fun ReadScreen(state: CockpitReadState, onRetry: (() -> Unit)? = null) {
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
                verifiedValue?.let { Text(it, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleLarge) }
            }
        }
    }
}
