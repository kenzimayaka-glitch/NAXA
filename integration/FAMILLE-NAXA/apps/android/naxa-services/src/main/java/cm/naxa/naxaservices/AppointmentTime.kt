package cm.naxa.naxaservices

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.Locale

/** The agenda displays Cameroon business time even when a device travels. */
internal object AppointmentTime {
    private val zone = ZoneId.of("Africa/Douala")
    private val format = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm", Locale.ROOT)
        .withResolverStyle(ResolverStyle.STRICT)

    // The Room query uses inclusive BETWEEN. Cut off immediately before the next local day.
    fun endOfDayInclusive(millis: Long): Long = Instant.ofEpochMilli(millis).atZone(zone)
        .toLocalDate().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L

    fun format(millis: Long): String = Instant.ofEpochMilli(millis).atZone(zone).format(format)

    fun parse(value: String): Long? = try {
        if (value.length != 16) null
        else LocalDateTime.parse(value, format).atZone(zone).toInstant().toEpochMilli()
    } catch (_: DateTimeParseException) {
        null
    }
}
