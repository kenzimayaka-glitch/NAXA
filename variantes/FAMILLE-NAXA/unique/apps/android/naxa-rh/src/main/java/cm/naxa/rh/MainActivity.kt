package cm.naxa.rh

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val scheme = if (isSystemInDarkTheme()) {
                darkColorScheme(primary = Color(0xFF9BD0C8), secondary = Color(0xFFFFDF00))
            } else {
                lightColorScheme(primary = Color(0xFF064E47), secondary = Color(0xFF5C4700))
            }
            MaterialTheme(colorScheme = scheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    // No identity adapter has been qualified yet. Never load staff data from this build.
                    HrDirectoryScreen(DirectoryState.NotConnected)
                }
            }
        }
    }
}

@Composable
internal fun HrDirectoryScreen(state: DirectoryState) {
    Column(Modifier.safeDrawingPadding().padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.hr_directory_title), style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() })
        when (state) {
            is DirectoryState.Ready -> LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.entries) { entry -> Text(entry.displayName, style = MaterialTheme.typography.bodyLarge) }
            }
            else -> Text(stringResource(when (state) {
                DirectoryState.NotConnected -> R.string.hr_not_connected
                DirectoryState.Denied -> R.string.hr_denied
                DirectoryState.Loading -> R.string.hr_loading
                DirectoryState.Unavailable -> R.string.hr_unavailable
                DirectoryState.Empty -> R.string.hr_empty
                is DirectoryState.Ready -> error("Rendered as a list")
            }), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
    }
}
