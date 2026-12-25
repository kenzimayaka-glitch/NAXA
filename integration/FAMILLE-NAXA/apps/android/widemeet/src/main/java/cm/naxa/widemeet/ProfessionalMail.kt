package cm.naxa.widemeet

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import cm.naxa.widemeet.auth.AuthGateway
import cm.naxa.widemeet.auth.Session
import cm.naxa.widemeet.auth.activeWorkspace
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject

// Owned by the current authenticated workspace. No bodies, tokens or filenames in saved state.
internal class MailDesk {
    val drafts = mutableStateMapOf<String, WorkDraft>()
    var editing by mutableStateOf<String?>(null)

    fun edit(d: WorkDraft) {
        drafts[d.id] = d
        editing = d.id
    }

    fun remove(id: String) {
        drafts.remove(id)
        if (editing == id) editing = null
    }
}

private enum class Folder { RECEIVED, SENT, ARCHIVED, FILES }
private data class Correspondent(val id: String, val name: String)
private fun mailKey(session: Session, peer: String, id: String) =
    chatMediaDigest(listOf(session.memberId, session.activeWorkspaceId, peer, id).joinToString("/").toByteArray())

@Composable
internal fun ProfessionalMail(
    english: Boolean, gateway: AuthGateway, session: Session, desk: MailDesk,
    close: () -> Unit,
    request: MailTransport = { action, data -> gateway.identity(session, action, data) }
) {
    fun tr(fr: String, en: String) = if (english) en else fr
    fun authorized() = activeWorkspace(session, System.currentTimeMillis(), android.os.SystemClock.elapsedRealtime())?.kind == "enterprise"
    val context = LocalContext.current
    val archive = remember { context.getSharedPreferences("widemeet.mail.file.v1", android.content.Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    val actor = session.memberId
    var contacts by remember { mutableStateOf(emptyList<Correspondent>()) }
    var peer by remember { mutableStateOf<Correspondent?>(null) }
    var page by remember { mutableStateOf<MailPage?>(null) }
    var cursor by remember { mutableStateOf<String?>(null) }
    var folder by remember { mutableStateOf(Folder.RECEIVED) }
    var contactFilter by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var confirmSend by remember { mutableStateOf(false) }
    var confirmPurge by remember { mutableStateOf<String?>(null) }
    var details by remember { mutableStateOf<String?>(null) }
    var lastSent by remember { mutableStateOf<String?>(null) }
    var archiveRevision by remember { mutableIntStateOf(0) }
    val draft = desk.editing?.let { desk.drafts[it] }

    suspend fun call(name: String, data: JSONObject): JSONObject {
        check(authorized())
        return request(name, data).also { check(authorized()) }
    }

    fun failClosed() {
        page = null
        peer = null
        details = null
        lastSent = null
        contacts = emptyList()
        confirmSend = false
        error = true
    }

    fun work(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = false
        scope.launch {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { failClosed() }
            finally { busy = false }
        }
    }

    suspend fun recipients(query: String) {
        contacts = mailRows(call("center-contacts", JSONObject().put("query", query).put("online_only", false))).map {
            Correspondent(it.getString("member_id"), it.getString("display_name"))
        }.also { rows ->
            check(rows.none { it.id.isBlank() || it.id == actor || it.name.isBlank() })
            check(rows.distinctBy { it.id }.size == rows.size)
        }
    }

    suspend fun open(person: Correspondent, before: String? = null) {
        page = readMailPage(actor, person.id, before, ::call)
        peer = person
        cursor = before
        details = null
        lastSent = null
    }

    fun leave() {
        when {
            desk.editing != null -> { desk.editing = null; confirmSend = false }
            details != null -> details = null
            peer != null -> {
                peer = null
                page = null
                lastSent = null
                filter = ""
                contactFilter = ""
                work { recipients("") }
            }
            else -> close()
        }
    }

    BackHandler { if (!busy) leave() }
    LaunchedEffect(Unit) { work { recipients("") } }
    LaunchedEffect(peer?.id, cursor, busy, desk.editing) {
        val person = peer ?: return@LaunchedEffect
        if (busy || desk.editing != null) return@LaunchedEffect
        while (true) {
            delay(15000)
            try {
                val latest = readMailPage(actor, person.id, cursor, ::call)
                if (busy || peer != person || desk.editing != null) return@LaunchedEffect
                page = latest
                if (latest.letters.none { it.id == details }) details = null
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { failClosed(); return@LaunchedEffect }
        }
    }

    TextButton(onClick = { leave() }, enabled = !busy) {
        Text(if (draft != null) tr("Fermer et garder le brouillon", "Close and keep draft") else tr("Retour", "Back"))
    }
    Text(tr("Courrier professionnel", "Work mail"), Modifier.semantics { heading() },
        style = MaterialTheme.typography.headlineSmall)
    Text(tr("Courrier interne par correspondant. Les échanges restent aussi visibles dans la conversation privée.",
        "Internal mail by contact. Exchanges also remain visible in the private conversation."))
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    if (error) Text(tr("Accès ou opération non confirmé. Actualisez les contacts pour réessayer.",
        "Access or operation unconfirmed. Refresh contacts to try again."), color = MaterialTheme.colorScheme.error)

    @Composable fun choose(personSelected: (Correspondent) -> Unit) {
        OutlinedTextField(contactFilter, { contactFilter = it.take(100) }, enabled = !busy,
            modifier = Modifier.fillMaxWidth(), label = { Text(tr("Nom ou poste", "Name or position")) })
        TextButton(enabled = !busy, onClick = { work { recipients(contactFilter.trim()) } }) {
            Text(tr("Actualiser les contacts", "Refresh contacts"))
        }
        if (!busy && !error && contacts.isEmpty()) Text(tr("Aucun contact disponible.", "No contacts available."))
        for (person in contacts) {
            TextButton(onClick = { personSelected(person) }, enabled = !busy,
                modifier = Modifier.fillMaxWidth().testTag("mail-peer-" + person.id)) {
                Text(person.name, modifier = Modifier.fillMaxWidth())
            }
        }
    }

    if (draft != null) {
        val chosen = contacts.singleOrNull { it.id == draft.peer }
        val encoded = runCatching { draft.signedLetter().envelope() }.getOrNull()
        val editable = !busy && !draft.pending
        Text(tr("Brouillon de session. Il disparaît à la fin de la session ou au changement d’espace.",
            "Session draft. Cleared when the session ends or the workspace changes."))
        if (chosen == null) {
            Text(tr("Sélectionnez le destinataire autorisé", "Choose an authorized recipient"))
            if (draft.peer.isBlank()) {
                choose { desk.edit(draft.copy(peer = it.id)) }
            } else {
                TextButton(enabled = !busy, onClick = { work { recipients(contactFilter.trim()) } }) {
                    Text(tr("Actualiser les contacts", "Refresh contacts"))
                }
                OutlinedTextField(contactFilter, { contactFilter = it.take(100) }, modifier = Modifier.fillMaxWidth(),
                    label = { Text(tr("Nom ou poste", "Name or position")) })
            }
        } else {
            Text(tr("Destinataire · ", "To · ") + chosen.name, style = MaterialTheme.typography.titleMedium)
            if (draft.replyTo == null && editable) TextButton(onClick = {
                desk.edit(draft.copy(peer = "", file = ""))
            }) { Text(tr("Changer de destinataire", "Change recipient")) }
            OutlinedTextField(draft.subject, { desk.edit(draft.copy(subject = it.take(120))) },
                enabled = editable, singleLine = true, label = { Text(tr("Objet", "Subject")) },
                modifier = Modifier.fillMaxWidth().testTag("mail-subject"))
            OutlinedTextField(draft.body, { desk.edit(draft.copy(body = it.take(2000))) }, enabled = editable,
                minLines = 4, label = { Text(tr("Texte du courrier", "Letter text")) },
                modifier = Modifier.fillMaxWidth().testTag("mail-body"))
            OutlinedTextField(draft.signature, { desk.edit(draft.copy(signature = it.take(180))) },
                enabled = editable, label = { Text(tr("Formule de signature facultative", "Optional sign-off")) },
                modifier = Modifier.fillMaxWidth())
            if (encoded == null) Text(tr("Renseignez l’objet et le texte. Limite de 2 000 caractères, en-tête compris.",
                "Add a subject and text. Limit of 2,000 characters including the header."))
            else Text(encoded.length.toString() + " / 2 000")
            if (editable && BuildConfig.WIDEMEET_CHAT_MEDIA_ENABLED) {
                if (draft.file.isNotEmpty()) {
                    TextButton(onClick = { desk.edit(draft.copy(file = "")) }) {
                        Text(tr("Retirer la référence au fichier", "Remove file reference"))
                    }
                } else {
                    Text(tr("Joignez une pièce déjà partagée avec ce destinataire depuis Documents.",
                        "Attach a file previously shared with this recipient in Documents."))
                }
                key(chosen.id, draft.file) {
                    ChatMediaPanel(english, gateway, session, peerId = chosen.id, allowUpload = false,
                        voiceAllowed = false, mailDocuments = true, mailFile = draft.file.ifBlank { null },
                        onSelectMailFile = if (draft.file.isNotEmpty()) null else { id -> desk.edit(draft.copy(file = id)) })
                }
            }
            fun submit() {
                if (busy || desk.drafts[draft.id] != draft || !authorized()) return
                desk.edit(draft.copy(pending = true))
                work {
                    val result = submitMail(actor, draft, ::call) { target, fileId ->
                        BuildConfig.WIDEMEET_CHAT_MEDIA_ENABLED &&
                            mailRows(gateway.chatMedia(session, "list", JSONObject().put("peer_id", target))).singleOrNull {
                                it.optString("id") == fileId && it.optString("kind") == "file" && it.optString("sender_id") == actor
                            } != null
                    }
                    desk.remove(draft.id)
                    peer = chosen
                    page = result
                    cursor = null
                    details = null
                    filter = ""
                    folder = Folder.SENT
                    lastSent = draft.id
                }
            }
            if (draft.pending) Text(tr("Envoi non confirmé. La vérification relit le serveur sans renvoyer.",
                "Send unconfirmed. Checking reads the server without resending."))
            Button(enabled = !busy && encoded != null, modifier = Modifier.testTag("mail-submit"),
                onClick = { if (draft.pending) submit() else confirmSend = true }) {
                Text(if (draft.pending) tr("Vérifier l’envoi", "Check sent mail") else tr("Envoyer", "Send"))
            }
            if (confirmSend) AlertDialog(onDismissRequest = { confirmSend = false },
                title = { Text(tr("Confirmer l’envoi", "Confirm send")) },
                text = { Text(chosen.name + "\n" + draft.subject) },
                confirmButton = {
                    TextButton(enabled = editable && encoded != null, modifier = Modifier.testTag("mail-confirm"),
                        onClick = { confirmSend = false; submit() }) { Text(tr("Confirmer", "Confirm")) }
                },
                dismissButton = { TextButton(onClick = { confirmSend = false }) { Text(tr("Annuler", "Cancel")) } })
        }
        TextButton(enabled = !busy, onClick = { confirmPurge = draft.id }) { Text(tr("Supprimer ce brouillon", "Delete draft")) }
        if (confirmPurge == draft.id) AlertDialog(onDismissRequest = { confirmPurge = null },
            title = { Text(tr("Supprimer la copie locale ?", "Delete local copy?")) },
            text = { Text(tr("Cette action ne retire aucun envoi déjà reçu.", "This does not withdraw any mail already received.")) },
            confirmButton = { TextButton(onClick = { desk.remove(draft.id); confirmPurge = null }) { Text(tr("Supprimer", "Delete")) } },
            dismissButton = { TextButton(onClick = { confirmPurge = null }) { Text(tr("Annuler", "Cancel")) } })
        return
    }

    val person = peer
    if (person == null) {
        Button(enabled = !busy, modifier = Modifier.testTag("mail-new"), onClick = { desk.edit(WorkDraft()) }) {
            Text(tr("Nouveau courrier", "New mail"))
        }
        if (desk.drafts.isNotEmpty()) {
            Text(tr("Brouillons de session", "Session drafts"), style = MaterialTheme.typography.titleMedium)
            for (item in desk.drafts.values) TextButton(enabled = !busy, onClick = { desk.edit(item) }) {
                Text(item.subject.ifBlank { tr("Sans objet", "No subject") })
            }
        }
        Text(tr("Ouvrir le courrier d’un contact", "Open mail from a contact"), style = MaterialTheme.typography.titleMedium)
        choose { selected ->
            work {
                open(selected)
                folder = Folder.RECEIVED
            }
        }
        return
    }

    Text(person.name, style = MaterialTheme.typography.titleLarge)
    if (lastSent != null && page?.letters?.any { it.id == lastSent } == true) {
        Text(tr("Envoi confirmé par relecture. La réception reste à vérifier.",
            "Sent mail verified on the server. Receipt is still unconfirmed."), Modifier.testTag("mail-verified"))
    }
    Button(enabled = !busy, onClick = { desk.edit(WorkDraft(peer = person.id)) }) {
        Text(tr("Écrire à ce contact", "Write to this contact"))
    }
    TextButton(enabled = !busy, onClick = { work { open(person) } }) {
        Text(tr("Actualiser les derniers courriers", "Refresh recent mail"))
    }
    val labels = listOf(Folder.RECEIVED to tr("Réception", "Inbox"), Folder.SENT to tr("Envoyés", "Sent"),
        Folder.ARCHIVED to tr("Archives de cet appareil", "Archived on this device"),
        Folder.FILES to tr("Documents partagés", "Shared documents"))
    for ((mode, label) in labels) {
        if (mode != Folder.FILES || BuildConfig.WIDEMEET_CHAT_MEDIA_ENABLED) {
            FilterChip(selected = folder == mode, enabled = !busy,
                onClick = { folder = mode; details = null; filter = ""; lastSent = null }, label = { Text(label) })
        }
    }
    if (folder == Folder.FILES) {
        Text(tr("Un fichier envoyé ici est immédiatement partagé avec ce contact, indépendamment d’un courrier.",
            "Uploading here shares the file with this contact immediately and independently of any mail."))
        key(person.id) {
            ChatMediaPanel(english, gateway, session, peerId = person.id, voiceAllowed = false, mailDocuments = true)
        }
        return
    }

    OutlinedTextField(filter, { filter = it.take(100) }, modifier = Modifier.fillMaxWidth(),
        label = { Text(tr("Rechercher sur cette page", "Search this page")) })
    val rows = remember(page, folder, filter, archiveRevision, person.id) {
        page?.letters.orEmpty().filter { row ->
            val stored = archive.contains(mailKey(session, person.id, row.id))
            val matches = when (folder) {
                Folder.ARCHIVED -> stored
                Folder.RECEIVED -> !stored && !row.outgoing
                Folder.SENT -> !stored && row.outgoing
                Folder.FILES -> false
            }
            matches && (row.letter.subject + "\n" + row.letter.text).contains(filter.trim(), ignoreCase = true)
        }
    }
    if (rows.isEmpty() && !busy) Text(tr("Aucun résultat sur cette page.", "No results on this page."))
    for (row in rows) key(row.id) {
        HorizontalDivider()
        TextButton(enabled = !busy, onClick = { details = if (details == row.id) null else row.id }) {
            Text(row.letter.subject, style = MaterialTheme.typography.titleMedium)
        }
        Text((if (row.outgoing) tr("De moi", "From me") else person.name) + " · " + row.time)
        if (row.read) Text(tr("Lecture déclarée", "Marked as read"))
        if (details == row.id) {
            Text(row.letter.text)
            if (row.letter.file.isNotEmpty()) {
                if (BuildConfig.WIDEMEET_CHAT_MEDIA_ENABLED)
                    ChatMediaPanel(english, gateway, session, peerId = person.id, allowUpload = false,
                        voiceAllowed = false, mailDocuments = true, mailFile = row.letter.file)
                else Text(tr("Pièce jointe indisponible.", "Attachment unavailable."))
            }
            if (!row.outgoing && !row.read) TextButton(enabled = !busy, onClick = {
                work {
                    check(call("center-seen", JSONObject().put("peer_id", person.id).put("message_id", row.id)).getBoolean("seen"))
                    open(person, cursor)
                }
            }) { Text(tr("Marquer comme lu", "Mark as read")) }
            TextButton(enabled = !busy, onClick = {
                desk.edit(WorkDraft(peer = person.id, subject = ("Re: " + row.letter.subject).take(120), replyTo = row.id))
            }) { Text(tr("Répondre", "Reply")) }
            TextButton(enabled = !busy, onClick = {
                work {
                    val fresh = readMailPage(actor, person.id, cursor, ::call).letters.single { it.id == row.id }
                    recipients("")
                    contactFilter = ""
                    desk.edit(forwardText(fresh))
                }
            }) { Text(tr("Transférer le texte sans pièce jointe", "Forward text without attachments")) }
            TextButton(enabled = !busy, onClick = {
                val id = mailKey(session, person.id, row.id)
                if (folder == Folder.ARCHIVED) archive.edit().remove(id).apply()
                else archive.edit().putBoolean(id, true).apply()
                archiveRevision++
                details = null
            }) { Text(if (folder == Folder.ARCHIVED) tr("Désarchiver", "Unarchive") else tr("Archiver sur cet appareil", "Archive on this device")) }
        }
    }
    page?.next?.let { before ->
        TextButton(enabled = !busy, onClick = { work { open(person, before) } }) {
            Text(tr("Courriers précédents", "Older mail"))
        }
    }
}

