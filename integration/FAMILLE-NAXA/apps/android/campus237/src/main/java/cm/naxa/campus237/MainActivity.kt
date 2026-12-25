package cm.naxa.campus237
import android.os.Bundle
import androidx.compose.ui.platform.testTag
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
    private val demoScope by lazy { OutboxScope("campus237","00000000-0000-4000-8000-000000000001","00000000-0000-4000-8000-000000000002","00000000-0000-4000-8000-000000000003","00000000-0000-4000-8000-000000000004") }
    private fun demoOutbox(): ScopedOutbox {
        check(BuildConfig.DEBUG)
        return ScopedOutbox(db.outbox(),demoScope)
    }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { CampusTheme { Surface(Modifier.fillMaxSize(), color=MaterialTheme.colorScheme.background) { Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            val portal=remember{(application as? CampusPortalProvider)?.campusPortal}
            var showPortal by rememberSaveable{mutableStateOf(false)}
            var connected by rememberSaveable { mutableStateOf(false) }
            var books by rememberSaveable { mutableStateOf(false) }
            var library by rememberSaveable { mutableStateOf(false) }
            val libraryHost = remember { (application as? CampusLibraryHostProvider)?.campusLibraryHost() }
            BackHandler(enabled=books||connected||library) {
                if(library) library=false else if(books) books=false else connected=false
            }
            if(showPortal && portal!=null) CampusPortal(portal){showPortal=false}
            else if(library) CampusPhysicalLibraryScreen(libraryHost) { library=false }
            else if(books) BookExchangeNativeScreen(remember { resolveBookNativeHost(application) }) {books=false}
            else if(connected) NativeBusinessWorkspaceScreen("campus237",(application as? NativeWorkspaceHostProvider)?.workspaceHost("campus237")) { connected=false }
            else {
            var lab by rememberSaveable { mutableStateOf(false) }
            val french = androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language == "fr"
            BackHandler(enabled=lab) { lab=false }
            var count by remember { mutableIntStateOf(0) }
            var ready by remember { mutableStateOf(false) }
            var busy by remember { mutableStateOf(false) }
            var failed by remember { mutableStateOf(false) }
            val coroutine=rememberCoroutineScope()
            var retry by remember { mutableIntStateOf(0) }
            LaunchedEffect(lab,retry) {
                if (!lab || !BuildConfig.DEBUG) return@LaunchedEffect
                val outbox = demoOutbox()
                failed=false
                try { count=outbox.list().count { it.state=="queued" };ready=true }
                catch(e:kotlinx.coroutines.CancellationException){throw e}
                catch(e:Exception){failed=true}
            }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
                CampusHeading("NAXA Edu")
                CampusSection(stringResource(R.string.campus_spaces))
                if(portal!=null)CampusDestination(if(french)"Mon école" else "My school",
                    if(french)"Accéder aux publications de mon espace" else "Open my school updates"){showPortal=true}
                CampusDestination(stringResource(R.string.campus_books_title), stringResource(R.string.campus_books_detail)) { books=true }
                if (libraryHost != null) CampusDestination(stringResource(R.string.campus_library_title), stringResource(R.string.campus_library_detail)) { library=true }
                CampusDestination(stringResource(R.string.campus_professional_title), stringResource(R.string.campus_professional_detail)) { connected=true }
                if(BuildConfig.DEBUG) {
                OutlinedButton(onClick={lab=!lab},modifier=Modifier.fillMaxWidth().testTag("edu-lab-toggle")) {
                    Text(if(lab) { if(french) "Fermer la démonstration" else "Close demo" }
                         else { if(french) "Essayer le mode hors connexion" else "Try offline mode" })
                }
                if(lab) {
                CampusSection(stringResource(R.string.campus_validation_title))
                CampusStatus(stringResource(R.string.duo_demo_notice))
                Text(stringResource(R.string.duo_queue_count,count),style=MaterialTheme.typography.titleMedium)
                Button(enabled=ready&&!busy,modifier=Modifier.testTag("edu-demo-add"),onClick={
                    busy=true;failed=false
                    coroutine.launch {
                        try {
                            val outbox=demoOutbox()
                            outbox.enqueue(OutboxIntent(UUID.randomUUID().toString(),demoScope,"fee_allocation_review",UUID.randomUUID().toString(),System.currentTimeMillis()))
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
                }
            }
        }}}}}
    }
}
