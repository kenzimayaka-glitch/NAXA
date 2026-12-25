package cm.naxa.naxahotel
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.semantics.*
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.room.Room
import cm.naxa.duo.offline.*
import kotlinx.coroutines.launch
import java.util.UUID

class MainActivity: ComponentActivity() {
    private val db by lazy { Room.databaseBuilder(applicationContext,ScopedOutboxDb::class.java,"duo_synthetic_outbox_v1.db").build() }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Synthetic validation only. No real account or business payload can enter this screen.
        val scope=OutboxScope("naxa-hotel","00000000-0000-4000-8000-000000000001","00000000-0000-4000-8000-000000000002","00000000-0000-4000-8000-000000000003","00000000-0000-4000-8000-000000000004")
        val outbox=ScopedOutbox(db.outbox(),scope)
        setContent { MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) { Surface(Modifier.fillMaxSize()) {
            // Save only navigation. The host must check the live session after recreation.
            var connected by rememberSaveable { mutableStateOf(false) }
            BackHandler(enabled = connected) { connected = false }
            if(connected) NativeBusinessWorkspaceScreen("naxa-hotel",(application as? NativeWorkspaceHostProvider)?.workspaceHost("naxa-hotel")) { connected=false }
            else {
            var count by remember { mutableIntStateOf(0) }
            var ready by remember { mutableStateOf(false) }
            var busy by remember { mutableStateOf(false) }
            var failed by remember { mutableStateOf(false) }
            val coroutine=rememberCoroutineScope()
            LaunchedEffect(Unit) {
                try { count=outbox.list().count { it.state=="queued" };ready=true }
                catch(e:kotlinx.coroutines.CancellationException){throw e}
                catch(e:Exception){failed=true}
            }
            Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
                Text("SUITE by Naxa", modifier=Modifier.semantics { heading() },style=MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.duo_demo_notice))
                OutlinedButton(onClick={connected=true}) { Text(if (androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language == "en") "Open professional workspace" else "Ouvrir l’espace professionnel") }
                Text(stringResource(R.string.duo_queue_count,count),modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite },style=MaterialTheme.typography.titleLarge)
                Button(enabled=ready&&!busy,onClick={
                    busy=true;failed=false
                    coroutine.launch {
                        try {
                            outbox.enqueue(OutboxIntent(UUID.randomUUID().toString(),scope,"booking_review",UUID.randomUUID().toString(),System.currentTimeMillis()))
                            count=outbox.list().count { it.state=="queued" }
                        } catch(e:kotlinx.coroutines.CancellationException){throw e}
                        catch(e:Exception){failed=true}
                        finally {busy=false}
                    }
                }) {Text(stringResource(R.string.duo_enqueue))}
                Text(stringResource(R.string.duo_pending))
                if(failed)Text(stringResource(R.string.duo_error),color=MaterialTheme.colorScheme.error)
            }
        }}}}
    }
}
