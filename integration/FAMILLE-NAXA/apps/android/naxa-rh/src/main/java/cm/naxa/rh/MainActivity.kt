package cm.naxa.rh

import android.os.Bundle
import androidx.compose.runtime.*
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.testTag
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

/** Supplied by an authenticated host. A new binding is required on every session change. */
internal class DirectoryBinding(
    val scope: DirectoryScope,
    val granted: Boolean,
    val fetch: suspend (DirectoryRequest) -> DirectoryResponse
)
internal interface DirectoryHost {
    val directorySession: StateFlow<DirectoryBinding?>
}

@Composable
internal fun BoundDirectory(binding: DirectoryBinding?) {
    if (binding == null) {
        HrDirectoryScreen(DirectoryState.NotConnected)
        return
    }
    key(binding) {
        val reader = remember {
            DirectoryReadLifecycle().apply {
                val scope = binding.scope
                replaceSession(scope, binding.granted && scope.organization.isNotBlank() &&
                    scope.site.isNotBlank() && scope.member.isNotBlank())
            }
        }
        var attempt by remember { mutableIntStateOf(0) }
        var page by remember { mutableStateOf(reader.state) }
        LaunchedEffect(attempt) {
            val request = reader.startRead() ?: return@LaunchedEffect
            val response = try {
                withContext(Dispatchers.IO) { binding.fetch(request) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                DirectoryResponse.Unavailable
            }
            reader.acceptResponse(request, response)
            page = reader.state
        }
        HrDirectoryScreen(page) { page = DirectoryState.Loading; attempt++ }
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
            val scheme = if (isSystemInDarkTheme()) {
                darkColorScheme(primary = Color(0xFF9BD0C8), secondary = Color(0xFFFFDF00))
            } else {
                lightColorScheme(primary = Color(0xFF064E47), secondary = Color(0xFF5C4700))
            }
            MaterialTheme(colorScheme = scheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    if (visible.value) {
                        val host = application as? DirectoryHost
                        if (host == null) BoundDirectory(null)
                        else BoundDirectory(host.directorySession.collectAsState().value)
                    }
                }
            }
        }
    }
}

private val accents = Regex("\\p{M}+")
private fun String.searchKey() = java.text.Normalizer.normalize(this, java.text.Normalizer.Form.NFD)
    .replace(accents, "").lowercase(java.util.Locale.ROOT)

@Composable
internal fun HrDirectoryScreen(state: DirectoryState, retry: (() -> Unit)? = null) {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as? SessionApplication
    // Do not persist employee names or searches in saved instance state.
    val query = remember(state) { mutableStateOf("") }
    val filtered = remember(state, query.value) {
        val terms = query.value.searchKey().split(Regex("\\s+")).filter { it.isNotEmpty() }
        (state as? DirectoryState.Ready)?.entries.orEmpty().filter {
            val name = it.displayName.searchKey()
            terms.all { part -> name.contains(part) }
        }
    }
    LazyColumn(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("NAXA RH", style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary)
        }
        item { Text(stringResource(R.string.hr_directory_title), style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() }) }
        if (retry != null && (state is DirectoryState.Ready || state == DirectoryState.Empty)) item {
            androidx.compose.material3.OutlinedButton(
                onClick = retry, modifier = Modifier.testTag("directory-refresh")
            ) {
                Text(if (androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language == "en")
                    "Refresh directory" else "Actualiser l’annuaire")
            }
        }
        if (app != null && retry != null) item {
            androidx.compose.material3.TextButton(
                onClick = { app.disconnect() }, modifier = Modifier.testTag("directory-signout")
            ) {
                Text(if (androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language == "en")
                    "Sign out" else "Déconnexion")
            }
        }
        when (state) {
            is DirectoryState.Ready -> {
                item { OutlinedTextField(
                    value = query.value, onValueChange = { query.value = it.take(120) },
                    singleLine = true, modifier = Modifier.fillMaxWidth().testTag("directory-search"),
                    label = { Text(stringResource(R.string.hr_search)) },
                    trailingIcon = {
                        if (query.value.isNotEmpty()) {
                            androidx.compose.material3.TextButton(
                                onClick = { query.value = "" },
                                modifier = Modifier.testTag("directory-clear")
                            ) {
                                Text(if (androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language == "en") "Clear" else "Effacer")
                            }
                        }
                    }
                ) }
                if (filtered.isNotEmpty() && query.value.isNotBlank()) item {
                    val en = androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language == "en"
                    val label = if (en) "Results" else "Résultats"
                    Text("$label · ${filtered.size}", Modifier.testTag("directory-count")
                        .semantics { liveRegion = LiveRegionMode.Polite })
                }
                items(filtered, key = { it.id }) { entry ->
                    Text(entry.displayName, style = MaterialTheme.typography.bodyLarge)
                }
                if (filtered.isEmpty()) item {
                    Text(stringResource(R.string.hr_no_match), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
            }
            else -> item { Text(stringResource(when (state) {
                DirectoryState.NotConnected -> R.string.hr_not_connected
                DirectoryState.Denied -> R.string.hr_denied
                DirectoryState.Loading -> R.string.hr_loading
                DirectoryState.Unavailable -> R.string.hr_unavailable
                DirectoryState.Empty -> R.string.hr_empty
                is DirectoryState.Ready -> error("Rendered as a list")
            }), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
        }
        if (state == DirectoryState.Unavailable && retry != null) item {
            androidx.compose.material3.Button(onClick = retry, modifier = Modifier.testTag("directory-retry")) {
                Text(if (androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language == "en") "Try again" else "Réessayer")
            }
        }
    }
}
