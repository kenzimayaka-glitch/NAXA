package cm.naxa.naxahotel
import android.os.Bundle
import androidx.compose.ui.platform.testTag
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.Color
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

private val SuiteLight = lightColorScheme(
    primary = Color(0xFF2058F4), onPrimary = Color.White,
    primaryContainer = Color(0xFFE5ECFF), onPrimaryContainer = Color(0xFF153AA8),
    secondary = Color(0xFF153AA8), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFDA601), onSecondaryContainer = Color(0xFF111111),
    tertiary = Color(0xFF197A33), onTertiary = Color.White,
    background = Color.White, onBackground = Color(0xFF111111),
    surface = Color.White, onSurface = Color(0xFF111111),
    surfaceVariant = Color(0xFFF1F5FF), onSurfaceVariant = Color(0xFF526171),
    outline = Color(0xFF526171), error = Color(0xFFC62828)
)

private val SuiteDark = darkColorScheme(
    primary = Color(0xFFB9CBFF), onPrimary = Color(0xFF0B1B4D),
    primaryContainer = Color(0xFF153AA8), onPrimaryContainer = Color.White,
    secondary = Color(0xFFFDA601), onSecondary = Color(0xFF111111),
    secondaryContainer = Color(0xFFFDA601), onSecondaryContainer = Color(0xFF111111),
    tertiary = Color(0xFF8EE4A2), onTertiary = Color(0xFF111111),
    background = Color(0xFF0B1B4D), onBackground = Color.White,
    surface = Color(0xFF0B1B4D), onSurface = Color.White,
    surfaceVariant = Color(0xFF15296E), onSurfaceVariant = Color(0xFFDFE7FF),
    outline = Color(0xFFB9CBFF)
)

class MainActivity: ComponentActivity() {
    private val db by lazy { Room.databaseBuilder(applicationContext,ScopedOutboxDb::class.java,"duo_synthetic_outbox_v1.db").build() }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Synthetic validation only. No real account or business payload can enter this screen.
        val scope=OutboxScope("naxa-hotel","00000000-0000-4000-8000-000000000001","00000000-0000-4000-8000-000000000002","00000000-0000-4000-8000-000000000003","00000000-0000-4000-8000-000000000004")
        val outbox=ScopedOutbox(db.outbox(),scope)
        setContent { MaterialTheme(colorScheme = if (isSystemInDarkTheme()) SuiteDark else SuiteLight) { Surface(Modifier.fillMaxSize()) {
            val desk by ReservationSession.desk.collectAsState()
            if (desk!=null) {
                val authorized=requireNotNull(desk)
                key(authorized){ ReservationScreen(authorized) }
            } else {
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
            Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
                Text("SUITE by Naxa", modifier=Modifier.semantics { heading() },style=MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.duo_demo_notice))
                OutlinedButton(onClick={connected=true}) { Text(if (androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language == "en") "Open professional workspace" else "Ouvrir l’espace professionnel") }
                StayEstimate()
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
        }}}}}
    }
}

@Composable
private fun StayEstimate() {
    val en = androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language == "en"
    var open by rememberSaveable { mutableStateOf(false) }
    var start by rememberSaveable { mutableStateOf("") }
    var end by rememberSaveable { mutableStateOf("") }
    var rooms by rememberSaveable { mutableStateOf("1") }
    var rate by rememberSaveable { mutableStateOf("") }
    OutlinedButton(onClick = { open = !open }, modifier = Modifier.testTag("stay-open")) {
        Text(if (open) { if (en) "Close estimate" else "Fermer l’estimation" }
            else if (en) "Estimate a stay" else "Estimer un séjour")
    }
    if (!open) return
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (en) "Room only · no booking" else "Chambre seule · sans réservation",
                Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(start, { start = it.trim() }, singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("stay-start"),
                label = { Text(if (en) "Arrival (YYYY-MM-DD)" else "Arrivée (AAAA-MM-JJ)") })
            OutlinedTextField(end, { end = it.trim() }, singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("stay-end"),
                label = { Text(if (en) "Departure (YYYY-MM-DD)" else "Départ (AAAA-MM-JJ)") })
            OutlinedTextField(rate, { rate = it.trim() }, singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("stay-price"),
                label = { Text(if (en) "Nightly rate (FCFA)" else "Prix par nuit (FCFA)") })
            OutlinedTextField(rooms, { rooms = it.trim() }, singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("stay-rooms"),
                label = { Text(if (en) "Rooms at this rate" else "Chambres à ce tarif") })
            val quantity = rooms.takeIf { it.matches(Regex("[0-9]+")) }?.toLongOrNull()
            val nights = runCatching {
                require(start.length == 10 && end.length == 10)
                ChronoUnit.DAYS.between(LocalDate.parse(start), LocalDate.parse(end))
            }.getOrNull()
            val price = rate.takeIf { it.matches(Regex("[0-9]{1,18}")) }?.toLongOrNull()
            val total = if (nights != null && nights > 0 && price != null && price > 0 && quantity != null && quantity > 0)
                runCatching { Math.multiplyExact(Math.multiplyExact(nights, price), quantity) }.getOrNull() else null
            val message = when {
                start.isBlank() || end.isBlank() || rate.isBlank() ->
                    if (en) "Enter dates and nightly rate." else "Renseignez les dates et le prix."
                nights == null -> if (en) "Check both dates." else "Vérifiez les deux dates."
                nights <= 0 -> if (en) "Departure must follow arrival." else "Le départ doit suivre l’arrivée."
                quantity == null || quantity <= 0 -> if (en) "Enter a positive room count." else "Nombre de chambres invalide."
                total == null -> if (en) "Check the rate and room count." else "Vérifiez le tarif et le nombre de chambres."
                else -> (if (en) "Nights: " else "Nuitées : ") + nights +
                    (if (quantity == 1L) "" else if (en) " · Rooms: $quantity" else " · Chambres : $quantity") + " · " +
                    total.toString().reversed().chunked(3).joinToString(" ").reversed() + " FCFA"
            }
            Text(message, Modifier.testTag("stay-result").semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.titleMedium)
            Text(if (en) "Excludes taxes and extras. Availability has not been checked."
                else "Hors taxes et suppléments. Disponibilité non vérifiée.")
            TextButton(onClick = { start = ""; end = ""; rate = ""; rooms = "1" }, modifier = Modifier.testTag("stay-reset")) {
                Text(if (en) "Clear estimate" else "Effacer l’estimation")
            }
        }
    }
}
