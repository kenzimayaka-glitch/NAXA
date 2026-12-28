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
    private val schoolClient by lazy { CampusSchoolClient.configured(applicationContext) }
    override fun attachBaseContext(base:android.content.Context) {
        super.attachBaseContext(CampusAppearance.attach(base))
    }
    override fun onStop() {
        schoolClient?.backgroundStop()
        super.onStop()
    }

    private val db by lazy { Room.databaseBuilder(applicationContext,ScopedOutboxDb::class.java,"duo_synthetic_outbox_v1.db").build() }
    private val demoScope by lazy { OutboxScope("campus237","00000000-0000-4000-8000-000000000001","00000000-0000-4000-8000-000000000002","00000000-0000-4000-8000-000000000003","00000000-0000-4000-8000-000000000004") }
    private fun demoOutbox(): ScopedOutbox {
        check(BuildConfig.DEBUG)
        return ScopedOutbox(db.outbox(),demoScope)
    }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        if (!BuildConfig.DEBUG) window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        setContent {
            val dark=when(CampusAppearance.theme(this)) {
                "light"->false
                "dark"->true
                else->androidx.compose.foundation.isSystemInDarkTheme()
            }
            SideEffect{
                val bars=androidx.core.view.WindowCompat.getInsetsController(window,window.decorView)
                bars.isAppearanceLightStatusBars=!dark
                bars.isAppearanceLightNavigationBars=!dark
            }
            CampusTheme(dark) { Surface(Modifier.fillMaxSize(), color=MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize()) {
            val portal=remember{(application as? CampusPortalProvider)?.campusPortal
                ?: CampusPortalSession.campusPortal}
            val currentPortal by portal.collectAsState()
            var tour by remember { mutableStateOf(false) }
            LaunchedEffect(currentPortal) { if(currentPortal != null) tour=false }
            var showPortal by rememberSaveable{mutableStateOf(false)}
            var connected by rememberSaveable { mutableStateOf(false) }
            var prices by rememberSaveable { mutableStateOf(false) }
            var books by rememberSaveable { mutableStateOf(false) }
            var library by rememberSaveable { mutableStateOf(false) }
            val libraryHost = remember { (application as? CampusLibraryHostProvider)?.campusLibraryHost() }
            BackHandler(enabled=books||connected||library) {
                if(library) library=false else if(books) books=false else connected=false
            }
            val homeScroll=rememberScrollState()
            if(prices||tour||showPortal||library||books||connected)Box(if(showPortal && !tour && !prices) Modifier.fillMaxSize() else Modifier.fillMaxSize().safeDrawingPadding()) {
            if(prices) {
                BackHandler { prices=false }
                PriceGuide { prices=false }
            } else if(tour && currentPortal == null) CampusTour { tour=false }
            else if(showPortal) CampusSchoolEntry(portal,schoolClient) {
                schoolClient?.clear()
                showPortal=false
            }
            else if(library) CampusPhysicalLibraryScreen(libraryHost) { library=false }
            else if(books){
                val host=remember{resolveBookNativeHost(application)}
                if(host!=null)BookExchangeNativeScreen(host){books=false}
                else AccessInformation(true,{books=false},{books=false;showPortal=true})
            } else if(connected){
                val host=remember{(application as? NativeWorkspaceHostProvider)?.workspaceHost("campus237")}
                if(host!=null)NativeBusinessWorkspaceScreen("campus237",host){connected=false}
                else AccessInformation(false,{connected=false},{connected=false;showPortal=true})
            }
            } else {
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
            val drawer=rememberDrawerState(DrawerValue.Closed)
            var settings by remember {mutableStateOf(false)}
            if(settings)DisplaySettings(this@MainActivity){settings=false}
            ModalNavigationDrawer(drawerState=drawer,drawerContent={
                ModalDrawerSheet {
                    if(drawer.isOpen || drawer.targetValue==DrawerValue.Open)Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp)){
                        CampusHeading("NAXA Edu")
                        fun navigate(target:()->Unit){coroutine.launch {drawer.close();target()}}
                        NavigationDrawerItem(label={Text(stringResource(R.string.edu_auth_submit))},selected=false,onClick={navigate{showPortal=true}})
                        NavigationDrawerItem(label={Text(stringResource(R.string.campus_books_title))},selected=false,onClick={navigate{books=true}})
                        NavigationDrawerItem(label={Text(stringResource(R.string.edu18_appearance))},selected=false,onClick={navigate{settings=true}})
                    }
                }
            }) {
            Column(Modifier.fillMaxSize().verticalScroll(homeScroll).safeDrawingPadding().padding(horizontal=20.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                HomeHeader(open={coroutine.launch{drawer.open()}},settings={settings=true})
                var wake by remember {mutableStateOf(CampusWake.active(applicationContext))}
                if(wake)TextButton(onClick={CampusWake.cancel(applicationContext);wake=false}){
                    Text(stringResource(R.string.edu18_stop_background))
                }
                CampusWelcome(currentPortal!=null) { showPortal=true }
                CampusSection(stringResource(R.string.campus_spaces))
                if(currentPortal == null) CampusDestination(stringResource(R.string.tour_title),stringResource(R.string.tour_note)) { tour=true }
                CampusDestination(stringResource(R.string.campus_books_title), stringResource(R.string.campus_books_detail)) { books=true }
                if (libraryHost != null) CampusDestination(stringResource(R.string.campus_library_title), stringResource(R.string.campus_library_detail)) { library=true }
                CampusDestination(stringResource(R.string.campus_professional_title), stringResource(R.string.campus_professional_detail)) { connected=true }
                CampusDestination(stringResource(R.string.edu_quote_title),stringResource(R.string.edu_quote_description)) { prices=true }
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
        }}}}}}
    }
}

@Composable
private fun AccessInformation(books:Boolean,back:()->Unit,school:()->Unit){
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement=Arrangement.spacedBy(16.dp)
    ){
        TextButton(onClick=back,modifier=Modifier.heightIn(min=48.dp).testTag("access-back")){
            Text(stringResource(R.string.edu_exit))
        }
        CampusHeading(stringResource(if(books) R.string.campus_books_title else R.string.edu_staff_area))
        if(books)BookCheck()
        CampusStatus(stringResource(if(books) R.string.edu_books_access else R.string.edu_staff_access))
        Button(onClick=school,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp).testTag("access-school")){
            Text(stringResource(R.string.edu_school))
        }
    }
}
