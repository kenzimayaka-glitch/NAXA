package cm.naxa.naxa360

import java.io.File
import java.math.BigDecimal
import java.security.MessageDigest
import java.time.LocalDate

internal enum class PerfLens {
    INDIVIDUAL, TEAM, HIERARCHY, GEOGRAPHY, TIME, PRODUCT, FINANCE,
    COMPARISON, FORECAST, CORRECTION, CLIENT, COMPENSATION
}

internal data class PerfReader(val partition: PerfPartition, val subject: String, val origin: String) {
    init { require(subject.isNotBlank() && origin.isNotBlank()) }
}

internal data class PerfSlice(val reader: PerfReader, val period: PerfWindow, val lens: PerfLens,
                              val product: String, val metric: PerfMetric) {
    init { require(product.isNotBlank() && metric.aggregation == PerfAggregation.TOTAL) }
}

// The provider supplies additive facts for one permitted view. Forecasts,
// commissions and actuals must be sourced independently and cannot be mixed.
internal data class PerfLine(
    val slice: PerfSlice, val id: String, val revision: Int, val day: LocalDate,
    val group: String, val value: BigDecimal
) {
    init { require(id.isNotBlank() && revision > 0 && group.isNotBlank() && day in slice.period) }
}

internal data class PerfGroup(val label: String, val proof: List<PerfLine>) {
    init { require(proof.isNotEmpty() && proof.all { it.group == label && it.slice == proof.first().slice }) }
    val amount = proof.fold(BigDecimal.ZERO) { sum, line -> sum + line.value }
}

internal class PerfBreakdown(
    private val allowed: (PerfSlice) -> Boolean,
    private val read: (PerfSlice) -> List<PerfLine>
) {
    fun load(slice: PerfSlice): List<PerfGroup> {
        require(allowed(slice))
        val rows = read(slice).toList()
        require(allowed(slice) && rows.all { it.slice == slice })
        val unique = rows.distinct()
        require(unique.distinctBy { it.id }.size == unique.size)
        return unique.groupBy { it.group }.toSortedMap().map { (name, lines) ->
            PerfGroup(name, lines.sortedWith(compareBy<PerfLine> { it.day }.thenBy { it.id }))
        }
    }
}

// Supply Context.noBackupFilesDir. Only fixed length fingerprints are stored,
// never row data, readable product names or user identifiers. A bookmark can
// be resolved only against a fresh list of currently authorized filters.
internal class PerfBookmark(private val privateRoot: File) {
    private fun fingerprint(vararg fields: String): String {
        val input = fields.joinToString("") { it.length.toString() + ":" + it }
        return MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
            .joinToString("") { (it.toInt() and 255).toString(16).padStart(2, '0') }
    }
    private fun file(reader: PerfReader) = with(reader.partition) {
        File(privateRoot, "perf-" + fingerprint(reader.origin, tenant, site, portfolio, reader.subject))
    }
    private fun digest(slice: PerfSlice) = with(slice) {
        fingerprint(file(reader).name, period.start.toString(), period.endExclusive.toString(),
            lens.name, product, metric.source, metric.code, metric.version.toString(), metric.unit,
            metric.cadence.name, metric.aggregation.name)
    }
    fun save(slice: PerfSlice, allowed: (PerfSlice) -> Boolean) {
        require(allowed(slice))
        val temporary = File.createTempFile("perf-", ".tmp", privateRoot)
        try {
            temporary.writeText(digest(slice))
            require(allowed(slice))
            check(temporary.renameTo(file(slice.reader)))
        } finally {
            if (temporary.exists()) temporary.delete()
        }
    }
    fun restore(reader: PerfReader, current: List<PerfSlice>, allowed: (PerfSlice) -> Boolean): PerfSlice? {
        val saved = file(reader)
        if (!saved.isFile || saved.length() != 64L) return null
        val code = saved.readText()
        return current.singleOrNull { it.reader == reader && digest(it) == code && allowed(it) }
    }
    fun clear(reader: PerfReader) {
        val saved = file(reader)
        check(!saved.exists() || saved.delete())
    }
}
