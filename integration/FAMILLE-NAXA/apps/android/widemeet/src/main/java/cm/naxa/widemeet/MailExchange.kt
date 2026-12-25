package cm.naxa.widemeet

import org.json.JSONObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.util.UUID

internal const val MAIL_PREFIX = "[WideMeet Mail/1]"
private val mailFileId = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
private fun safeSubject(text: String) = text.length in 1..120 && text == text.trim() &&
    text.none { it.isISOControl() || it == '\u2028' || it == '\u2029' ||
        it in '\u202a'..'\u202e' || it in '\u2066'..'\u2069' }

internal data class MailLetter(val subject: String, val text: String, val file: String = "") {
    fun envelope(): String {
        require(safeSubject(subject) && text.isNotBlank() && text == text.trim())
        require(file.isEmpty() || mailFileId.matches(file))
        return listOf(MAIL_PREFIX, subject, file, text).joinToString("\n").also {
            require(it.length <= 2000 && '\u0000' !in it)
        }
    }
}

// Unstructured chat remains readable and never supplies a sender, tenant or permission.
internal fun readLetter(raw: String): MailLetter? {
    if (raw.length > 2000 || !raw.startsWith(MAIL_PREFIX + "\n")) return null
    val p = raw.split('\n', limit = 4)
    if (p.size != 4) return null
    val letter = MailLetter(p[1], p[3], p[2])
    return letter.takeIf { runCatching { it.envelope() }.getOrNull() == raw }
}

internal data class MailEntry(
    val id: String, val outgoing: Boolean, val letter: MailLetter, val time: String,
    val read: Boolean, val replyTo: String?
)

internal typealias MailTransport = suspend (String, JSONObject) -> JSONObject

internal fun mailRows(data: JSONObject): List<JSONObject> {
    val items = data.getJSONArray("items")
    return List(items.length()) { items.getJSONObject(it) }
}

internal fun mailEntries(data: JSONObject, actor: String, peer: String): List<MailEntry> {
    require(actor.isNotBlank() && peer.isNotBlank() && actor != peer)
    return mailRows(data).mapNotNull { row ->
        val sender = row.getString("sender_id")
        val destination = row.getString("recipient_id")
        check((sender == actor && destination == peer) || (sender == peer && destination == actor))
        val id = row.getString("id")
        check(id.isNotBlank())
        val letter = readLetter(row.getString("body")) ?: return@mapNotNull null
        MailEntry(id, sender == actor, letter, row.getString("created_at"), !row.isNull("read_at"),
            if (row.isNull("reply_to")) null else row.getString("reply_to"))
    }.also { list -> check(list.distinctBy { it.id }.size == list.size) }
}

internal data class MailPage(val letters: List<MailEntry>, val next: String?)

internal suspend fun readMailPage(
    actor: String, peer: String, before: String?, request: MailTransport
): MailPage {
    require(actor.isNotBlank() && peer.isNotBlank() && actor != peer)
    val q = JSONObject().put("peer_id", peer).put("query", MAIL_PREFIX).put("page_size", 12)
    if (before != null) q.put("before_id", before)
    val data = request("center-thread", q)
    val next = if (data.isNull("next_before")) null else data.getString("next_before")
    return MailPage(mailEntries(data, actor, peer).asReversed(), next)
}

internal data class WorkDraft(
    val id: String = UUID.randomUUID().toString(),
    val peer: String = "",
    val subject: String = "",
    val body: String = "",
    val signature: String = "",
    val file: String = "",
    val replyTo: String? = null,
    val pending: Boolean = false
) {
    fun signedLetter(): MailLetter {
        require(body.isNotBlank())
        return MailLetter(subject.trim(), body.trim() +
            if (signature.isBlank()) "" else "\n\n—\n" + signature.trim(), file)
    }
}

internal fun forwardText(entry: MailEntry) =
    WorkDraft(subject = ("Fwd: " + entry.letter.subject).take(120), body = entry.letter.text)

// The same message ID survives a lost receipt. A check never triggers a second send.
internal suspend fun submitMail(
    actor: String, draft: WorkDraft, request: MailTransport, authorizeFile: suspend (String, String) -> Boolean
): MailPage {
    val letter = draft.signedLetter()
    val peer = draft.peer
    val encoded = letter.envelope()
    require(actor.isNotBlank() && peer.isNotBlank() && actor != peer && draft.id.isNotBlank())
    if (!draft.pending) {
        if (draft.file.isNotEmpty()) check(authorizeFile(peer, draft.file))
        currentCoroutineContext().ensureActive()
        val command = JSONObject().put("peer_id", peer).put("message_id", draft.id).put("body", encoded)
        draft.replyTo?.let { command.put("reply_to", it) }
        try {
            request("center-send", command)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // A write may have committed even though its response was lost.
        }
    }
    val page = readMailPage(actor, peer, null, request)
    val confirmed = page.letters.single { it.id == draft.id }
    check(confirmed.outgoing && confirmed.letter == letter && confirmed.replyTo == draft.replyTo)
    return page
}

