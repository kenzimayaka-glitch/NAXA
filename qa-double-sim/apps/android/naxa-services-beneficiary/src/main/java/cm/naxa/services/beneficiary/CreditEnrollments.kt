package cm.naxa.services.beneficiary

import java.util.UUID

/** One encrypted record per operator. Each explicit consent gets a new generation. */
internal data class CreditEnrollment(val channel: String, val device: String, val generation: String) {
    val enabled get() = generation.isNotEmpty()
}

internal class CreditEnrollments(
    private val read: (String) -> String?,
    private val write: (String, String) -> Unit,
    private val remove: (String) -> Unit
) {
    companion object {
        val channels = listOf("orange_money", "mtn_momo")
        private val lock = Any()
    }

    private fun key(channel: String): String {
        require(channel in channels)
        return "credit.v2.$channel"
    }

    fun get(channel: String): CreditEnrollment? = synchronized(lock) {
        val value = read(key(channel))
        if (value == null) {
            // Carry forward only the legacy channel. Never infer the other consent.
            if (read("channel") != channel) return@synchronized null
            val device = read("device") ?: return@synchronized null
            return@synchronized CreditEnrollment(channel, device,
                if (read("consent") == "true") "legacy" else "")
        }
        if (':' !in value || value.startsWith(':')) return@synchronized null
        CreditEnrollment(channel, value.substringBefore(':'), value.substringAfter(':'))
    }

    /** Called only after the server verified the session, device and operator. */
    fun enroll(channel: String, device: String): Unit = synchronized(lock) {
        require(channel in channels && UUID.fromString(device).toString().equals(device, true))
        require(channels.none { it != channel && get(it)?.device.equals(device, true) })
        remove("status.$channel")
        write(key(channel), "$device:")
        if (read("channel") == channel) clearLegacy()
    }

    fun consent(channel: String, device: String, enabled: Boolean): Unit = synchronized(lock) {
        check(get(channel)?.device == device)
        val generation = if (enabled) UUID.randomUUID().toString() else ""
        write(key(channel), "$device:$generation")
        if (read("channel") == channel) clearLegacy()
    }

    fun route(origin: String?, permission: Boolean): CreditEnrollment? = synchronized(lock) {
        val channel = CapturePolicy.channel(origin) ?: return@synchronized null
        val entry = get(channel) ?: return@synchronized null
        entry.takeIf { CapturePolicy.allowed(channel, it.enabled, permission, origin) }
    }

    fun report(entry: CreditEnrollment, message: String): Unit = synchronized(lock) {
        if (get(entry.channel) == entry) write("status.${entry.channel}", message)
    }

    fun lastStatus(channel: String): String? = synchronized(lock) {
        read("status.$channel") ?: if (read("channel") == channel) read("last_status") else null
    }

    fun disableAll() = synchronized(lock) {
        channels.forEach { channel ->
            val entry = get(channel)
            if (entry != null && entry.enabled) consent(channel, entry.device, false)
        }
    }

    private fun clearLegacy() {
        for (name in listOf("consent", "device", "channel", "last_status")) remove(name)
    }

    fun clear() = synchronized(lock) {
        clearLegacy()
        channels.forEach { remove(key(it)); remove("status.$it") }
    }
}
