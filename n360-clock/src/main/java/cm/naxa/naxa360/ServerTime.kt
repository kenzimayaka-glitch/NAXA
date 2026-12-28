package cm.naxa.naxa360

import android.os.SystemClock
import java.net.HttpURLConnection
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale
import javax.net.ssl.HttpsURLConnection

// One immutable origin per exchange, never persisted or shared across accounts.
// Date has second precision. Charge the entire resolution and RTT to the
// caller, never to the lifetime of the credential.
internal class ServerTime private constructor(
    private val second: Long, private val received: Long,
    private val upper: Long, private val tick: () -> Long
) : Clock() {
    private var last = received
    private var invalid = false
    @Synchronized override fun millis(): Long {
        val t = tick()
        if (t < last || t - received > DAY) invalid = true
        check(!invalid)
        last = t
        return Math.addExact(upper, t - received)
    }
    override fun getZone(): ZoneId = ZoneOffset.UTC
    override fun instant(): Instant = Instant.ofEpochMilli(millis())
    override fun withZone(zone: ZoneId): Clock {
        val source = this
        return if (zone == this.zone) this else object : Clock() {
            override fun getZone() = zone
            override fun instant() = source.instant()
            override fun withZone(other: ZoneId) = source.withZone(other)
        }
    }
    fun checkWindow(expiry: Long, limit: Long) {
        require(limit in 1..DAY && expiry > millis() && expiry <= second + 999L + limit)
    }
    fun checkIssued(at: Long) = require(at in 1L..(second + 999L))

    companion object {
        private const val DAY = 86400000L
        private val httpDate = DateTimeFormatter.ofPattern("EEE, dd MMM uuuu HH:mm:ss 'GMT'", Locale.US)
            .withZone(ZoneOffset.UTC).withResolverStyle(ResolverStyle.STRICT)

        fun read(c: HttpURLConnection, exact: String, start: Long, prior: ServerTime? = null,
                 tick: () -> Long = { SystemClock.elapsedRealtime() }): ServerTime {
            require(c is HttpsURLConnection && c.url.toExternalForm() == exact &&
                c.requestMethod == "POST" && !c.instanceFollowRedirects && !c.useCaches && c.responseCode == 200)
            val fields = c.headerFields.entries
            fun values(name: String) = fields.filter { name.equals(it.key,true) }.flatMap { it.value }
            return sample(values("Date"), values("Age"),start,prior,System.currentTimeMillis(),tick)
        }

        internal fun sample(dates: List<String>, ages: List<String>, start: Long,
                            prior: ServerTime? = null, wall: Long, tick: () -> Long): ServerTime {
            val end = tick()
            require(start >= 0 && end >= start && end-start <= 15000L)
            require(ages.isEmpty() || ages == listOf("0"))
            val raw = dates.single()
            require(raw.length == 29)
            val timestamp = ZonedDateTime.parse(raw,httpDate)
            require(timestamp.year in 2020..9999 && httpDate.format(timestamp) == raw)
            val date = timestamp.toInstant().toEpochMilli()
            // Reject grossly stale bootstrap metadata. The wall never authorizes
            // a lease or sets its duration, even inside this sanity bound.
            if (prior == null) require(wall in (date-300000L)..(date+300000L))
            var bound = date + 999L + (end-start)
            if (prior != null) {
                // A later exchange cannot roll back a lease or jump beyond the
                // overlapping uncertainty intervals of the two responses.
                val lower = prior.second + (end - prior.received)
                val previousUpper = prior.millis()
                require(start >= prior.received && date >= prior.second &&
                    lower <= bound && date <= previousUpper)
                bound = maxOf(bound,previousUpper)
            }
            return ServerTime(date,end,bound,tick)
        }
    }
}

internal fun validOfflineLease(issuedBoot: Int, boot: Int, wallEnd: Long, uptimeEnd: Long,
                               wall: Long, elapsed: Long): Boolean =
    issuedBoot >= 0 && boot == issuedBoot && elapsed >= 0 && wall >= 0 &&
        wallEnd > wall && uptimeEnd > elapsed && wallEnd-wall <= 900000L && uptimeEnd-elapsed <= 900000L
