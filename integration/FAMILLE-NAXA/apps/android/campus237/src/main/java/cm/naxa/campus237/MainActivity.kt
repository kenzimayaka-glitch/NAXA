package cm.naxa.campus237
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
        val scope=OutboxScope("campus237","00000000-0000-4000-8000-000000000001","00000000-0000-4000-8000-000000000002","00000000-0000-4000-8000-000000000003","00000000-0000-4000-8000-000000000004")
        val outbox=ScopedOutbox(db.outbox(),scope)
        setContent { CampusTheme { Surface(Modifier.fillMaxSize(), color=MaterialTheme.colorScheme.background) { Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            var connected by rememberSaveable { mutableStateOf(false) }
            var books by rememberSaveable { mutableStateOf(false) }
            var library by rememberSaveable { mutableStateOf(false) }
            val libraryHost = remember { (application as? CampusLibraryHostProvider)?.campusLibraryHost() }
            BackHandler(enabled=books||connected||library) {
                if(library) library=false else if(books) books=false else connected=false
            }
            if(library) CampusPhysicalLibraryScreen(libraryHost) { library=false }
            else if(books) BookExchangeNativeScreen(remember { resolveBookNativeHost(application) }) {books=false}
            else if(connected) NativeBusinessWorkspaceScreen("campus237",(application as? NativeWorkspaceHostProvider)?.workspaceHost("campus237")) { connected=false }
            else {
            var count by remember { mutableIntStateOf(0) }
            var ready by remember { mutableStateOf(false) }
            var busy by remember { mutableStateOf(false) }
            var failed by remember { mutableStateOf(false) }
            val coroutine=rememberCoroutineScope()
            var retry by remember { mutableIntStateOf(0) }
            LaunchedEffect(retry) {
                failed=false
                try { count=outbox.list().count { it.state=="queued" };ready=true }
                catch(e:kotlinx.coroutines.CancellationException){throw e}
                catch(e:Exception){failed=true}
            }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
                CampusHeading("NAXA Edu")
                CampusSection(stringResource(R.string.campus_spaces))
                CampusDestination(stringResource(R.string.campus_books_title), stringResource(R.string.campus_books_detail)) { books=true }
                if (libraryHost != null) CampusDestination(stringResource(R.string.campus_library_title), stringResource(R.string.campus_library_detail)) { library=true }
                CampusDestination(stringResource(R.string.campus_professional_title), stringResource(R.string.campus_professional_detail)) { connected=true }
                CampusSection(stringResource(R.string.campus_validation_title))
                CampusStatus(stringResource(R.string.duo_demo_notice))
                Text(stringResource(R.string.duo_queue_count,count),style=MaterialTheme.typography.titleMedium)
                Button(enabled=ready&&!busy,onClick={
                    busy=true;failed=false
                    coroutine.launch {
                        try {
                            outbox.enqueue(OutboxIntent(UUID.randomUUID().toString(),scope,"fee_allocation_review",UUID.randomUUID().toString(),System.currentTimeMillis()))
                            count=outbox.list().count { it.state=="queued" }
                        } catch(e:kotlinx.coroutines.CancellationException){throw e}
                        catch(e:Exception){failed=true}
                        finally {busy=false}
                    }
                }) {Text(stringResource(R.string.duo_enqueue))}
                CampusStatus(stringResource(R.string.duo_pending))
                if(failed) {
                    CampusStatus(stringResource(R.string.duo_error), warning=true)
                    TextButton(onClick={retry++}) { Text(stringResource(R.string.edu_reload_queue)) }
                }
            }
        }}}}}
    }
}
