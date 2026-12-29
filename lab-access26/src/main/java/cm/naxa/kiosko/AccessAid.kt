package cm.naxa.kiosko

import android.os.Build
import java.io.IOException

/** Presentation and denial handling only. Never creates a session or retries a request. */
internal enum class DeviceNext { UNKNOWN, ASSISTANCE, NETWORK, WAIT, RESTART }
internal enum class RemoteIssue { UNCONFIRMED, BUSY, UNAVAILABLE }
internal class AccessTransportFailure(val issue: RemoteIssue) : IOException()

internal object AccessAid {
    fun remoteStatus(status: Int): RemoteIssue = when (status) {
        429 -> RemoteIssue.BUSY
        408, in 500..599 -> RemoteIssue.UNAVAILABLE
        else -> RemoteIssue.UNCONFIRMED
    }

    // The platform's typed exception and guidance are public from Android 13.
    // No vendor messages, hidden methods, stack frames, aliases or device IDs.
    fun next(error: Throwable): DeviceNext {
        if (Build.VERSION.SDK_INT < 33) return DeviceNext.UNKNOWN
        var current: Throwable? = error
        repeat(6) {
            val item = current ?: return DeviceNext.UNKNOWN
            try {
                Platform33.from(item)?.let { return it }
                current = item.cause?.takeUnless { it === item }
            } catch (_: Exception) { return DeviceNext.UNKNOWN }
        }
        return DeviceNext.UNKNOWN
    }

    @android.annotation.TargetApi(33)
    internal object Platform33 {
        fun from(error: Throwable): DeviceNext? {
            if (error !is android.security.KeyStoreException) return null
            return policy(error.isTransientFailure, error.retryPolicy)
        }
        fun policy(transient: Boolean, retry: Int): DeviceNext {
            if (!transient) return DeviceNext.ASSISTANCE
            return when (retry) {
                android.security.KeyStoreException.RETRY_AFTER_NEXT_REBOOT -> DeviceNext.RESTART
                android.security.KeyStoreException.RETRY_WHEN_CONNECTIVITY_AVAILABLE -> DeviceNext.NETWORK
                android.security.KeyStoreException.RETRY_WITH_EXPONENTIAL_BACKOFF -> DeviceNext.WAIT
                android.security.KeyStoreException.RETRY_NEVER -> DeviceNext.ASSISTANCE
                else -> DeviceNext.UNKNOWN
            }
        }
    }

    /** Keep a volatile choice only after the authority explicitly echoed it. */
    fun confirmedName(expected: String, accepted: Boolean, echo: Any?): String {
        check(accepted && expected.isNotEmpty() && echo is String && echo == expected)
        return expected
    }
    fun canCorrectName(explicitConflict: Boolean, start: Long, tick: Long, expires: Long): Boolean =
        explicitConflict && start >= 0L && tick >= start && tick < expires && expires - start == 300_000L
}
