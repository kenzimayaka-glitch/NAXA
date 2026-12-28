package cm.naxa.naxa360

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

// Object identity prevents a reference issued by another book from addressing this session.
internal class BookKey
internal enum class DealStep { PROSPECT, QUALIFIED, OFFER, CUSTOMER, LOST }
internal enum class VisitState { PLANNED, DONE, CANCELLED }
internal enum class BookResult { OK, INVALID, DUPLICATE, RESTRICTED, CONFLICT, LIMIT, STORAGE }
internal data class BookContact(
    val key: BookKey, val name: String, val reference: String,
    val step: DealStep = DealStep.PROSPECT, val allowed: Boolean = false,
    val linkedTo: BookKey? = null
)
internal data class BookVisit(
    val key: BookKey, val owner: BookKey, val start: Instant, val purpose: String,
    val state: VisitState = VisitState.PLANNED, val outcome: String = ""
)

internal class PersonalBook(
    val zone: ZoneId = ZoneId.systemDefault(),
    private val now: () -> Instant = { Instant.now() }
) {
    val follow = FollowLedger(this) { now().atZone(zone).toLocalDate() }
    var contacts by mutableStateOf(listOf<BookContact>())
        private set
    var visits by mutableStateOf(listOf<BookVisit>())
        private set
    private var saveChanges: (() -> Unit)? = null
    private var saved: BookImage? = null
    internal var vaultId:String?=null
        private set
    internal var cursor by mutableStateOf(BookCursor())
    private var savedCursor=BookCursor()
    var storageFailure by mutableStateOf(false)
        private set
    internal fun image()=BookImage(contacts,visits,follow.rules,follow.touches,follow.reviews)
    internal fun restore(state:BookImage) {
        contacts=state.contacts
        visits=state.visits
        follow.restore(state)
    }
    internal fun attach(id:String,writer:() -> Unit) {
        check(saveChanges==null)
        vaultId=id
        saved=image()
        savedCursor=cursor
        saveChanges=writer
    }
    internal fun commit():Boolean {
        val write=saveChanges ?: return true
        return try {
            check(!storageFailure)
            write()
            saved=image()
            savedCursor=cursor
            true
        } catch(e:Exception) {
            restore(requireNotNull(saved))
            cursor=savedCursor
            storageFailure=true
            false
        }
    }
    internal fun clearLocal(): Boolean {
        cursor=BookCursor()
        restore(BookImage(emptyList(),emptyList(),listOf(FollowRule(1,true,60,3,5)),emptyList(),emptyList()))
        return commit()
    }
    val visible get() = contacts.filter { it.linkedTo == null }
    fun find(key: BookKey) = contacts.find { it.key === key }
    fun alias(key: BookKey) = contacts.find { it.linkedTo === key }
    fun primary(key: BookKey): BookContact? = find(key)?.let { original ->
        original.linkedTo?.let { find(it) } ?: original
    }
    fun permitted(key: BookKey): Boolean {
        val main = primary(key) ?: return false
        return main.allowed && alias(main.key)?.allowed != false && main.step != DealStep.LOST
    }
    fun timeline(key: BookKey) = visits.filter { primary(it.owner)?.key === key }.sortedByDescending { it.start }
    private fun valid(value: String, limit: Int) =
        value.isNotBlank() && value.length <= limit && value.none {
            it.isISOControl() || it in '\u202a'..'\u202e' || it in '\u2066'..'\u2069'
        }

    fun save(key: BookKey?, name: String, reference: String): BookResult {
        val cleaned = name.trim()
        val ref = reference.trim().uppercase(Locale.ROOT)
        if (!valid(cleaned,80) || !valid(ref,40)) return BookResult.INVALID
        if (contacts.any { it.key !== key && it.reference == ref }) return BookResult.DUPLICATE
        if (key == null) {
            if (contacts.size >= 250) return BookResult.LIMIT
            contacts = contacts + BookContact(BookKey(),cleaned,ref)
        } else {
            val entry = find(key) ?: return BookResult.INVALID
            if (entry.linkedTo != null) return BookResult.RESTRICTED
            replace(entry.copy(name=cleaned, reference=ref))
        }
        return if (commit()) BookResult.OK else BookResult.STORAGE
    }

    private fun replace(entry: BookContact) {
        contacts = contacts.map { if (it.key === entry.key) entry else it }
        visits = visits.map {
            if (it.state == VisitState.PLANNED && !permitted(it.owner)) it.copy(state=VisitState.CANCELLED)
            else it
        }
    }

    fun authorize(key: BookKey, allowed: Boolean): BookResult {
        val entry = find(key) ?: return BookResult.INVALID
        if (entry.linkedTo != null || (allowed && alias(key) != null)) return BookResult.RESTRICTED
        if (!allowed) alias(key)?.let { replace(it.copy(allowed=false)) }
        replace(entry.copy(allowed=allowed))
        return if (commit()) BookResult.OK else BookResult.STORAGE
    }

    fun advance(key: BookKey, step: DealStep): BookResult {
        val entry = find(key) ?: return BookResult.INVALID
        if (entry.linkedTo != null) return BookResult.RESTRICTED
        replace(entry.copy(step=step))
        return if (commit()) BookResult.OK else BookResult.STORAGE
    }

    // A reversible projection. Visits keep their immutable original owner.
    fun join(main: BookKey, other: BookKey): BookResult {
        val a = find(main) ?: return BookResult.INVALID
        val b = find(other) ?: return BookResult.INVALID
        if (a === b || a.linkedTo != null || b.linkedTo != null ||
            alias(main) != null || alias(other) != null) return BookResult.CONFLICT
        if (a.allowed != b.allowed || a.step != b.step) return BookResult.RESTRICTED
        replace(b.copy(linkedTo=main))
        return if (commit()) BookResult.OK else BookResult.STORAGE
    }

    fun split(main: BookKey): BookResult {
        val linked = alias(main) ?: return BookResult.INVALID
        replace(linked.copy(linkedTo=null))
        return if (commit()) BookResult.OK else BookResult.STORAGE
    }

    fun schedule(owner: BookKey, time: LocalDateTime, purpose: String): BookResult {
        if (find(owner)?.linkedTo != null || !permitted(owner)) return BookResult.RESTRICTED
        val offset = zone.rules.getValidOffsets(time).singleOrNull() ?: return BookResult.INVALID
        val instant = time.toInstant(offset)
        if (time.second != 0 || time.nano != 0 || instant <= now() || !valid(purpose.trim(),120))
            return BookResult.INVALID
        if (visits.any { it.start == instant && it.state == VisitState.PLANNED }) return BookResult.CONFLICT
        if (visits.size >= 500) return BookResult.LIMIT
        visits = visits + BookVisit(BookKey(),owner,instant,purpose.trim())
        return if (commit()) BookResult.OK else BookResult.STORAGE
    }

    fun finish(key: BookKey, report: String?): BookResult {
        val visit = visits.find { it.key === key } ?: return BookResult.INVALID
        if (visit.state != VisitState.PLANNED) return BookResult.CONFLICT
        if (report != null && (!permitted(visit.owner) || now() < visit.start)) return BookResult.RESTRICTED
        if (report != null && !valid(report.trim(),240)) return BookResult.INVALID
        visits = visits.map {
            if (it !== visit) it else if (report == null) it.copy(state=VisitState.CANCELLED)
            else it.copy(state=VisitState.DONE,outcome=report.trim())
        }
        return if (commit()) BookResult.OK else BookResult.STORAGE
    }
}
