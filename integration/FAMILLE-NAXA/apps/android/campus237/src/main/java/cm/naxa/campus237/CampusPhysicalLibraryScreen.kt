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

private fun CampusLibraryCase.permitted():Boolean =
    session.isNotBlank() && actor.role=="librarian" && actor.id.isNotBlank() &&
    title.active && title.school.isNotBlank() && title.id.isNotBlank() &&
    actor.school==title.school && pupil.school==title.school && pupil.active && pupil.eligible &&
    pupil.id.isNotBlank() && request.school==title.school && request.id.isNotBlank() &&
    request.state=="waiting" && request.title==title.id && request.pupil==pupil.id

private fun CampusLibraryCase.sameGrant(other:CampusLibraryCase?):Boolean =
    permitted() && other!=null && other.permitted() && session==other.session &&
    actor==other.actor && title==other.title && pupil==other.pupil

/** Recovery is read-only. Changes of school, member, title or eligibility invalidate the display. */
internal suspend fun verifyCampusBook(host:CampusLibraryHost,displayed:CampusLibraryCase):CampusLibraryOutcome {
    return try {
        if(!displayed.sameGrant(host.load()))return CampusLibraryOutcome.DENIED
        val row=host.read(displayed.request.id)
        when {
            !displayed.sameGrant(host.load()) -> CampusLibraryOutcome.DENIED
            row==displayed.request -> CampusLibraryOutcome.CONFIRMED
            else -> CampusLibraryOutcome.PENDING
        }
    } catch(e:CancellationException){throw e}
      catch(_:Exception){CampusLibraryOutcome.PENDING}
}

internal suspend fun reserveCampusBook(host: CampusLibraryHost, displayed: CampusLibraryCase): CampusLibraryOutcome {
    val fresh = host.load()
    if (!displayed.permitted() || fresh == null || fresh.copy(now = displayed.now) != displayed ||
        PhysicalLibraryReservation.prepare(displayed.title, displayed.pupil, displayed.actor,
            displayed.request, fresh.queue, fresh.now) !is PhysicalLibraryReservation.ReadyForServerQueue
    ) return CampusLibraryOutcome.DENIED
    try {
        host.submit(displayed.request)
        // A changed session after a write leaves the outcome unknown to the old account.
        if(verifyCampusBook(host,displayed)==CampusLibraryOutcome.CONFIRMED)return CampusLibraryOutcome.CONFIRMED
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        // No optimistic confirmation or automatic second write.
    }
    return CampusLibraryOutcome.PENDING
}

@Composable
internal fun CampusPhysicalLibraryScreen(host: CampusLibraryHost?, leave: () -> Unit) {
    val french=androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language=="fr"
    fun tr(fr:String,en:String)=if(french)fr else en
    var loaded by remember(host) { mutableStateOf<CampusLibraryCase?>(null) }
    var loading by remember(host) { mutableStateOf(true) }
    var busy by remember(host) { mutableStateOf(false) }
    var result by remember(host) { mutableStateOf<CampusLibraryOutcome?>(null) }
    val scope = rememberCoroutineScope()
    var revision by remember(host){mutableIntStateOf(0)}
    LaunchedEffect(host,revision) {
        loading=true
        loaded=null
        try { loaded = host?.load()?.takeIf{it.permitted()} }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { loaded = null }
        finally { loading = false }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TextButton(onClick = leave) { Text(tr("Fermer","Close")) }
        CampusHeading(tr("Bibliothèque de l’établissement","School library"))
        val snapshot = loaded
        if (loading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            CampusStatus(tr("Chargement de la réservation","Loading your reservation"))
        } else if (host == null || snapshot == null) {
            CampusStatus(tr("La réservation n’est pas disponible.","Reservation unavailable."), warning = true)
            if(host!=null && result==null)TextButton(onClick={revision++}){Text(tr("Actualiser","Refresh"))}
        } else {
            CampusSection(tr("Ouvrage à réserver","Book reservation"))
            CampusStatus(tr("Référence de l’ouvrage","Book reference"))
            Text(snapshot.title.id, style = MaterialTheme.typography.titleMedium)
            val candidate=PhysicalLibraryReservation.prepare(snapshot.title,snapshot.pupil,snapshot.actor,snapshot.request,snapshot.queue,snapshot.now)
            if(result==null){
                if(candidate is PhysicalLibraryReservation.ReadyForServerQueue){
                    val rank=candidate.indicativePosition
                    Text(tr("Rang indicatif dans la file · $rank","Estimated queue position · $rank"))
                    Text(tr("Aucun exemplaire attribué à ce stade.","No copy has been assigned yet."))
                }else CampusStatus(tr("Réservation indisponible ou déjà active.","Reservation unavailable or already active."),warning=true)
            }
            if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Button(modifier = Modifier.fillMaxWidth(), enabled = !busy && result == null && candidate is PhysicalLibraryReservation.ReadyForServerQueue, onClick = {
                busy = true
                scope.launch {
                    try { result = reserveCampusBook(host, snapshot) }
                    catch (e: CancellationException) { throw e }
                    catch (_: Exception) { result = CampusLibraryOutcome.PENDING }
                    finally { busy = false }
                }
            }) { Text(tr("Réserver cet ouvrage","Reserve this book")) }
            when (result) {
                CampusLibraryOutcome.CONFIRMED -> Text(tr("Réservation enregistrée","Reservation registered"), style=MaterialTheme.typography.titleMedium)
                CampusLibraryOutcome.DENIED -> CampusStatus(tr("Réservation non autorisée","Reservation denied"), warning=true)
                CampusLibraryOutcome.PENDING -> {
                    CampusStatus(tr("Réservation à vérifier avant tout nouvel envoi","Check the reservation before sending again"), warning=true)
                    OutlinedButton(enabled=!busy,onClick={
                        busy=true
                        scope.launch{
                            try{
                                result=verifyCampusBook(host,snapshot)
                                if(result==CampusLibraryOutcome.DENIED)loaded=null
                            }finally{busy=false}
                        }
                    }){Text(tr("Vérifier sans renvoyer","Check without resending"))}
                }
                null -> Unit
            }
        }
    }
}
