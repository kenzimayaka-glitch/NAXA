package cm.naxa.campus237

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Same application-owned injection pattern as the professional workspace. No default fixture. */
internal interface CampusLibraryHostProvider {
    fun campusLibraryHost(): CampusLibraryHost?
}
internal interface CampusLibraryHost {
    suspend fun load(): CampusLibraryCase?
    suspend fun submit(request: PhysicalLibraryReservation.Entry)
    suspend fun read(id: String): PhysicalLibraryReservation.Entry?
}
internal data class CampusLibraryCase(
    val session: String,
    val actor: PhysicalLibraryReservation.Actor,
    val title: PhysicalLibraryReservation.Title,
    val pupil: PhysicalLibraryReservation.Pupil,
    val request: PhysicalLibraryReservation.Entry,
    val queue: List<PhysicalLibraryReservation.Entry>,
    val now: Long,
)
internal enum class CampusLibraryOutcome { DENIED, PENDING, CONFIRMED }

internal suspend fun reserveCampusBook(host: CampusLibraryHost, displayed: CampusLibraryCase): CampusLibraryOutcome {
    val fresh = host.load()
    if (displayed.session.isBlank() || fresh == null || fresh.copy(now = displayed.now) != displayed ||
        PhysicalLibraryReservation.prepare(displayed.title, displayed.pupil, displayed.actor,
            displayed.request, fresh.queue, fresh.now) !is PhysicalLibraryReservation.ReadyForServerQueue
    ) return CampusLibraryOutcome.DENIED
    try {
        host.submit(displayed.request)
        val row = host.read(displayed.request.id)
        val current = host.load()
        if (current != null && current.session == displayed.session && current.actor == displayed.actor &&
            current.title.school == displayed.title.school && row == displayed.request
        ) return CampusLibraryOutcome.CONFIRMED
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        // No optimistic confirmation or automatic second write.
    }
    return CampusLibraryOutcome.PENDING
}

@Composable
internal fun CampusPhysicalLibraryScreen(host: CampusLibraryHost?, leave: () -> Unit) {
    var loaded by remember(host) { mutableStateOf<CampusLibraryCase?>(null) }
    var loading by remember(host) { mutableStateOf(true) }
    var busy by remember(host) { mutableStateOf(false) }
    var result by remember(host) { mutableStateOf<CampusLibraryOutcome?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(host) {
        try { loaded = host?.load() }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { loaded = null }
        finally { loading = false }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TextButton(onClick = leave) { Text("Fermer") }
        CampusHeading("Bibliothèque de l’établissement")
        val snapshot = loaded
        if (loading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            CampusStatus("Chargement de la réservation")
        } else if (host == null || snapshot == null) {
            CampusStatus("La réservation n’est pas disponible.", warning = true)
        } else {
            CampusSection("Ouvrage à réserver")
            CampusStatus("Référence de l’ouvrage")
            Text(snapshot.title.id, style = MaterialTheme.typography.titleMedium)
            if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Button(modifier = Modifier.fillMaxWidth(), enabled = !busy && result == null, onClick = {
                busy = true
                scope.launch {
                    try { result = reserveCampusBook(host, snapshot) }
                    catch (e: CancellationException) { throw e }
                    catch (_: Exception) { result = CampusLibraryOutcome.PENDING }
                    finally { busy = false }
                }
            }) { Text("Réserver cet ouvrage") }
            when (result) {
                CampusLibraryOutcome.CONFIRMED -> Text("Réservation enregistrée", style=MaterialTheme.typography.titleMedium)
                CampusLibraryOutcome.DENIED -> CampusStatus("Réservation non autorisée", warning=true)
                CampusLibraryOutcome.PENDING -> CampusStatus("Réservation à vérifier avant tout nouvel envoi", warning=true)
                null -> Unit
            }
        }
    }
}
