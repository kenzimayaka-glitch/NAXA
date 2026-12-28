package cm.naxa.naxa360

import java.util.UUID

// The binding must be supplied by the authenticated caller, never by a form cell.
internal data class FieldRef(val scope: String, val record: UUID, val revision: Int) {
    init { require(scope.isNotBlank() && revision > 0) }
}
internal data class FieldItem(val product: String, val quantity: Int, val unitMinor: Long) {
    init {
        require(product.matches(Regex("[A-Za-z0-9][A-Za-z0-9._-]{0,63}")))
        require(quantity > 0 && unitMinor >= 0)
    }
    val subtotal = Math.multiplyExact(quantity.toLong(), unitMinor)
}
internal data class FieldPhoto(val ref: FieldRef, val mime: String, val length: Int, val digest: String) {
    init {
        require(mime in setOf("image/jpeg", "image/png"))
        require(length in 8..4194304 && digest.matches(Regex("[0-9a-f]{64}")))
    }

    companion object {
        // Reject obvious type mismatches before handing off to a trusted image decoder.
        // File signatures alone cannot certify or sanitize the content.
        fun inspect(ref: FieldRef, mime: String, bytes: ByteArray): FieldPhoto {
            require(bytes.size in 8..4194304)
            val header = when (mime) {
                "image/png" -> listOf(137, 80, 78, 71, 13, 10, 26, 10)
                "image/jpeg" -> listOf(255, 216, 255)
                else -> throw IllegalArgumentException()
            }
            require(header.indices.all { (bytes[it].toInt() and 255) == header[it] })
            return FieldPhoto(ref, mime, bytes.size, bookHash(bytes))
        }
    }
}

// Strict normalized survey sheet subset. Unsupported columns, expressions and field
// types fail import instead of silently altering the form. No workbook or Kobo I/O.
internal class FieldTemplate private constructor(val version: Int, private val photoRequired: Boolean) {
    companion object {
        fun importSurvey(version: Int, sheet: String): FieldTemplate {
            require(version > 0 && sheet.length <= 8192)
            val rows = sheet.trimEnd('\r', '\n').lines()
            val required = listOf("type\tname", "begin_repeat\titems", "text\tproduct",
                "integer\tquantity", "integer\tunit_minor", "end_repeat\titems")
            require(rows == required || rows == required + "image\tproof")
            return FieldTemplate(version, rows.size > required.size)
        }
    }
    fun collect(ref: FieldRef, rows: List<FieldItem>, photo: FieldPhoto?): FieldCollection {
        require(photoRequired == (photo != null))
        return FieldCollection(ref, version, rows.toList(), photo)
    }
}

internal data class FieldCollection(
    val ref: FieldRef, val template: Int, val items: List<FieldItem>, val photo: FieldPhoto?
) {
    init {
        require(template > 0 && items.size in 1..1000)
        require(photo == null || photo.ref == ref)
    }
    val totalMinor = items.fold(0L) { total, item -> Math.addExact(total, item.subtotal) }

    // Export is an in-memory projection. A caller must gate access before sharing.
    fun exportLines(): String = buildString {
        appendLine("record\trevision\ttemplate\tline\tproduct\tquantity\tunit_minor\ttotal_minor\timage_digest")
        items.forEachIndexed { index, row ->
            appendLine(listOf(ref.record, ref.revision, template, index + 1, row.product,
                row.quantity, row.unitMinor, row.subtotal, photo?.digest.orEmpty()).joinToString("\t"))
        }
    }
}

internal data class FieldTicket(val approved: FieldRef, val reviewer: String, val ticket: UUID,
                               val activity: UUID, val export: String)

// A single approved conversion per record. Cross-device deduplication still belongs
// to a transactional backend, which must enforce the same scope and revision.
internal class FieldReview(private val scope: String, private val mayReview: (FieldRef, String) -> Boolean) {
    private data class Entry(val author: String, val data: FieldCollection, val ticket: FieldTicket?)
    private val entries = mutableMapOf<UUID, Entry>()

    @Synchronized fun submit(author: String, data: FieldCollection) {
        require(author.isNotBlank() && data.ref.scope == scope)
        val previous = entries[data.ref.record]
        require(previous == null || (previous.author == author && previous.ticket == null &&
            previous.data.template == data.template))
        require(data.ref.revision == Math.incrementExact(previous?.data?.ref?.revision ?: 0))
        entries[data.ref.record] = Entry(author, data.copy(items = data.items.toList()), null)
    }

    @Synchronized fun approve(ref: FieldRef, reviewer: String): FieldTicket {
        require(ref.scope == scope && reviewer.isNotBlank() && mayReview(ref, reviewer))
        val entry = requireNotNull(entries[ref.record])
        require(entry.data.ref == ref && reviewer != entry.author)
        entry.ticket?.let { require(it.reviewer == reviewer); return it }
        val ticket = FieldTicket(ref, reviewer, UUID.randomUUID(), UUID.randomUUID(), entry.data.exportLines())
        entries[ref.record] = entry.copy(ticket = ticket)
        return ticket
    }
}
