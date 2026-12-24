package cm.naxa.naxaservices

import java.security.MessageDigest
import java.time.Instant
import java.util.UUID

/** Minimal cache for an explicit meeting create retry; deliberately not a draft or outbox. */
internal data class MeetingCreationReplay(val digest: String, val requestId: UUID, val at: Instant) {
    fun encode(): String = "$digest\n$requestId\n$at"

    companion object {
        fun decode(value: String): MeetingCreationReplay {
            val fields = value.split('\n')
            require(fields.size == 3 && fields[0].matches(Regex("[0-9a-f]{64}")))
            return MeetingCreationReplay(fields[0], UUID.fromString(fields[1]), Instant.parse(fields[2]))
        }
    }
}

internal fun meetingReplayScope(org: String, member: String, role: String, device: String, site: String): String =
    meetingReplayDigest(listOf(org, member, role, device, site).joinToString("") { "${it.length}:$it" })

private fun meetingReplayDigest(value: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
    val hex = "0123456789abcdef"
    return buildString(bytes.size * 2) {
        bytes.forEach { byte ->
            val v = byte.toInt() and 0xff
            append(hex[v ushr 4])
            append(hex[v and 15])
        }
    }
}

internal class MeetingCreationReplayCache(
    private val scope: String,
    private val load: (String) -> String?,
    private val save: (String, String) -> Unit,
) {
    fun reserve(canonicalRequest: String, effectiveStart: () -> Instant, newId: () -> UUID = UUID::randomUUID): MeetingCreationReplay {
        val digest = meetingReplayDigest("$scope\n$canonicalRequest")
        val cached = current()
        if (cached?.digest == digest) return cached
        return MeetingCreationReplay(digest, newId(), effectiveStart()).also { save(scope, it.encode()) }
    }

    fun acknowledge(accepted: MeetingCreationReplay) {
        if (current() == accepted) save(scope, "")
    }

    private fun current(): MeetingCreationReplay? =
        load(scope)?.takeUnless { it.isEmpty() }?.let { MeetingCreationReplay.decode(it) }
}
