package cm.naxa.naxa360

import java.time.Duration
import java.time.Instant
import java.time.LocalDate

// A point-in-time adapter only. No permission request or continuous location listener.
internal interface FieldPointSource {
    fun permitted(): Boolean
    fun once(): FieldPoint?
}

internal data class FieldPoint(val latitude: Double, val longitude: Double, val accuracyMetres: Double,
                              val captured: Instant) {
    init {
        require(latitude in -90.0..90.0 && longitude in -180.0..180.0)
        require(accuracyMetres.isFinite() && accuracyMetres > 0)
    }
}

internal data class FieldZone(val south: Double, val north: Double, val west: Double, val east: Double) {
    init {
        require(south in -90.0..90.0 && north in -90.0..90.0 && south < north)
        require(west in -180.0..180.0 && east in -180.0..180.0 && west < east)
    }
    operator fun contains(point: FieldPoint) =
        point.latitude in south..north && point.longitude in west..east
}

internal data class FieldDaily(val planned: Int, val completed: Int, val cancelled: Int, val withPoint: Int)

// The existing book owns scheduling, visit closure and storage rollback.
// Point evidence is scoped to this book session and never written to the visit text.
internal class FieldRound(
    private val book: PersonalBook, private val zone: FieldZone, private val freshness: Duration,
    private val maxAccuracy: Double, private val mayRead: (String, BookVisit) -> Boolean
) {
    private val points = mutableMapOf<BookKey, FieldPoint>()
    init { require(!freshness.isNegative && maxAccuracy.isFinite() && maxAccuracy > 0) }

    fun finish(key: BookKey, report: String, source: FieldPointSource?, now: Instant): BookResult {
        val visit = book.visits.singleOrNull { it.key === key } ?: return BookResult.INVALID
        if (visit.state != VisitState.PLANNED) return BookResult.CONFLICT
        if (!book.permitted(visit.owner) || now < visit.start) return BookResult.RESTRICTED
        val point = if (source == null) null else {
            if (!source.permitted()) return BookResult.RESTRICTED
            val fix = source.once() ?: return BookResult.INVALID
            if (!source.permitted()) return BookResult.RESTRICTED
            if (fix !in zone || fix.captured < visit.start || fix.captured > now ||
                Duration.between(fix.captured, now) > freshness || fix.accuracyMetres > maxAccuracy)
                return BookResult.INVALID
            fix
        }
        val result = book.finish(key, report)
        if (result == BookResult.OK && point != null) points[key] = point
        return result
    }
    fun evidence(reader: String, key: BookKey): FieldPoint? {
        val visit = book.visits.singleOrNull { it.key === key } ?: return null
        if (visit.state != VisitState.DONE || !book.permitted(visit.owner) || !mayRead(reader, visit)) return null
        return points[key]
    }
    fun report(reader: String, day: LocalDate): FieldDaily {
        val rows = book.visits.filter { it.start.atZone(book.zone).toLocalDate() == day && mayRead(reader, it) }
        return FieldDaily(rows.count { it.state == VisitState.PLANNED }, rows.count { it.state == VisitState.DONE },
            rows.count { it.state == VisitState.CANCELLED }, rows.count { evidence(reader, it.key) != null })
    }
    fun clear() = points.clear()
}
