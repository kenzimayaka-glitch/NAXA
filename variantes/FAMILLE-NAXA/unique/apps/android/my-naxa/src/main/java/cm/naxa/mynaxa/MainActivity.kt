package cm.naxa.mynaxa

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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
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
                ReadScreen(StaffWorkspaceRead.load(null, null, System::currentTimeMillis))
            }
        }
    }
}

@Composable
internal fun ReadScreen(state: StaffReadState) {
    val message = when (state.view) {
        StaffReadState.View.CHECKING -> R.string.checking_scope
        StaffReadState.View.ACCESS_NOT_CONFIGURED -> R.string.not_configured
        StaffReadState.View.SIGN_IN_REQUIRED -> R.string.sign_in_required
        StaffReadState.View.ACCESS_DENIED -> R.string.access_denied
        StaffReadState.View.SERVICE_UNAVAILABLE -> R.string.service_unavailable
        StaffReadState.View.VERIFIED_SCOPE -> R.string.verified_scope
        else -> R.string.access_denied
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
            Text(stringResource(message), style = MaterialTheme.typography.bodyLarge)
        }
    }
}
