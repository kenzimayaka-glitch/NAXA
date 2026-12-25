package cm.naxa.widemeet

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cm.naxa.widemeet.auth.AuthGateway
import cm.naxa.widemeet.auth.Session
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

internal data class DirectSignal(
    val id: String, val peer: String, val kind: String, val incoming: Boolean,
    val state: String, val created: String, val deadline: Long = 0L
) {
    val controls: List<String> get() = when (state) {
        "requested" -> if (incoming) listOf("accept", "decline") else listOf("cancel")
        "accepted" -> listOf("end")
        else -> emptyList()
    }
}

internal fun directSignal(row: JSONObject, actor: String): DirectSignal {
    val id = row.getString("id")
    val peer = row.getString("peer_id")
    check(UUID.fromString(id).toString() == id && UUID.fromString(peer).toString() == peer && peer != actor)
    val state = row.getString("state")
    val kind = row.getString("kind")
    val direction = row.getString("direction")
    check(state in setOf("requested","accepted","declined","cancelled","ended","expired"))
    check(kind in setOf("audio","video") && direction in setOf("incoming","outgoing"))
    return DirectSignal(id, peer, kind, direction == "incoming", state, row.getString("created_at"),
        java.time.OffsetDateTime.parse(row.getString("deadline")).toInstant().toEpochMilli())
}

internal suspend fun changeSignal(
    actor: String, signal: DirectSignal, action: String,
    request: suspend (String, JSONObject) -> JSONObject
): DirectSignal {
    require(actor.isNotBlank() && signal.peer.isNotBlank() && signal.peer != actor)
    val data = JSONObject().put("call_id", signal.id)
    if (action == "request") {
        require(signal.state == "new" && !signal.incoming && signal.kind in setOf("audio", "video"))
        data.put("peer_id", signal.peer).put("kind", signal.kind)
    } else check(action in signal.controls)
    try {
        request("center-call-" + action, data)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        // Only the authenticated read below can establish the actual state.
    }
    val current = directSignal(request("center-call-read", JSONObject().put("call_id", signal.id)), actor)
    check(current.id == signal.id && current.peer == signal.peer &&
        current.kind == signal.kind && current.incoming == signal.incoming)
    check(when (action) {
        "request" -> true
        "cancel" -> current.state == "cancelled"
        "accept" -> current.state == "accepted"
        "decline" -> current.state == "declined"
        "end" -> current.state == "ended"
        else -> false
    })
    return current
}

@Composable
internal fun DirectCallPanel(
    english: Boolean, gateway: AuthGateway, session: Session,
    contact: JSONObject?, directory: List<JSONObject>
) {
    fun tr(fr: String, en: String) = if (english) en else fr
    val actor = session.memberId
    val selected = contact?.getString("member_id")
    var expanded by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var calls by remember { mutableStateOf<List<DirectSignal>?>(null) }
    var propose by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    suspend fun request(action: String, input: JSONObject) = gateway.identity(session, action, input)
    suspend fun refresh() {
        val data = request("center-call-list", JSONObject()).getJSONArray("items")
        val latest = List(data.length()) { directSignal(data.getJSONObject(it), actor) }
        check(latest.distinctBy { it.id }.size == latest.size)
        calls = latest
    }
    fun act(signal: DirectSignal, action: String) {
        if (busy || failed || calls == null) return
        busy = true
        scope.launch {
            try {
                changeSignal(actor, signal, action, ::request)
                refresh()
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { failed = true; calls = null }
            finally { busy = false }
        }
    }

    LaunchedEffect(expanded, busy, failed) {
        if (!expanded || busy || failed) return@LaunchedEffect
        while (true) {
            try { refresh() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { calls = null; failed = true; break }
            delay(if (calls.orEmpty().any { it.state == "accepted" }) 2000L else 5000L)
        }
    }
    TextButton(enabled = !busy, onClick = {
        expanded = !expanded
        calls = null
        failed = false
        propose = null
    }) {
        Text(if (expanded) tr("Masquer les demandes d’appel", "Hide call requests")
            else tr("Demandes d’appel", "Call requests"))
    }
    if (!expanded) return
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(tr("Accepter ne connecte pas les médias. Le micro et la caméra nécessitent votre accord.",
            "Accepting does not connect media. Your microphone and camera require consent."))
        if (failed) {
            Text(tr("Service indisponible ou action non confirmée.", "Service unavailable or action unconfirmed."),
                color = MaterialTheme.colorScheme.error)
            TextButton(onClick = { failed = false }) { Text(tr("Relire les demandes", "Reload requests")) }
        }
        if (busy || (calls == null && !failed)) LinearProgressIndicator(Modifier.fillMaxWidth())
        val available = calls ?: return@Column
        if (selected != null && available.none { it.controls.isNotEmpty() }) {
            for (kind in listOf("audio", "video")) {
                TextButton(enabled = !busy, onClick = { propose = kind }) {
                    Text(if (kind == "audio") tr("Proposer un appel audio", "Request audio call")
                        else tr("Proposer un appel vidéo", "Request video call"))
                }
            }
            propose?.let { kind ->
                AlertDialog(onDismissRequest = { propose = null },
                    title = { Text(tr("Envoyer cette demande ?", "Send this request?")) },
                    text = { Text(contact?.optString("display_name").orEmpty() + " · " + kind) },
                    confirmButton = { TextButton(enabled = !busy, onClick = {
                        propose = null
                        act(DirectSignal(UUID.randomUUID().toString(), selected, kind, false, "new", ""), "request")
                    }) { Text(tr("Envoyer", "Send")) } },
                    dismissButton = { TextButton(onClick = { propose = null }) { Text(tr("Annuler", "Cancel")) } })
            }
        }
        val rows = available.filter { selected == null || it.peer == selected }
        if (rows.isEmpty()) Text(tr("Aucune demande dans cet historique.", "No requests in this history."))
        for (row in rows) key(row.id, row.kind, row.peer, session.accessToken) {
            val person = if (selected != null) contact else directory.singleOrNull { it.optString("member_id") == row.peer }
            val label = person?.optString("display_name")?.takeIf { it.isNotBlank() }
            Text(label ?: tr("Ouvrez la fiche du correspondant", "Open the contact profile"))
            Text((if (row.incoming) tr("Entrant", "Incoming") else tr("Sortant", "Outgoing")) +
                " · " + row.kind + " · " + row.created)
            Text(when (row.state) {
                "requested" -> tr("Demande en attente", "Request pending")
                "accepted" -> tr("Invitation acceptée", "Invitation accepted")
                "declined" -> tr("Refusée", "Declined")
                "cancelled" -> tr("Annulée", "Cancelled")
                "ended" -> tr("Terminée", "Ended")
                else -> tr("Expirée", "Expired")
            })
            if (row.state == "accepted" && label != null && !busy && available.count { it.state == "accepted" } == 1) {
                fun remaining() = row.deadline - session.serverNow -
                    (android.os.SystemClock.elapsedRealtime() - session.observedMono)
                var expired by remember(row.deadline) { mutableStateOf(remaining() <= 0) }
                LaunchedEffect(row.deadline) {
                    delay(remaining().coerceAtLeast(0L))
                    expired = true
                }
                if (BuildConfig.WIDEMEET_MEDIA_ENABLED && !expired) {
                    val rooms = remember { cm.naxa.widemeet.auth.RoomGateway(BuildConfig.WIDEMEET_AUTH_URL) }
                    NativeMediaPanel(english, rooms, session, row.id, micAllowed = true, screenAllowed = false,
                        authGateway = gateway, directKind = row.kind)
                } else Text(tr("Accès média indisponible.", "Media unavailable."))
            }
            for (action in row.controls) {
                TextButton(enabled = !busy && label != null, onClick = { act(row, action) }) {
                    Text(when (action) {
                        "accept" -> tr("Accepter l’invitation", "Accept invitation")
                        "decline" -> tr("Refuser l’invitation", "Decline invitation")
                        "cancel" -> tr("Annuler la demande", "Cancel request")
                        else -> tr("Terminer", "End")
                    })
                }
            }
        }
    }
}
