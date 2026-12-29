package cm.naxa.kiosko

import android.os.SystemClock
import java.util.UUID

/** Local single-use continuation, never a bearer credential or an authorization.
 * Only in memory. Scope must be immutable and include the authenticated session. */
internal class OneUseContinuation<T : Any>(
    private val lifetimeMs: Long,
    private val elapsed: () -> Long = { SystemClock.elapsedRealtime() }
) {
    init { require(lifetimeMs > 0) }
    private class Record<T>(val id: String, val scope: T, val born: Long)
    private var latest: Record<T>? = null
    private var generation = Any()

    @Synchronized fun invalidate() {
        latest = null
        generation = Any()
    }

    @Synchronized fun issue(scope: T): String {
        invalidate()
        val id = UUID.randomUUID().toString()
        latest = Record(id, scope, elapsed())
        return id
    }

    // A failed attempt with the right nonce also spends the continuation.
    @Synchronized fun claim(id: String, current: T): (() -> Boolean)? {
        val pending = latest ?: return null
        if (pending.id != id) return null
        latest = null
        val captured = generation
        fun valid(): Boolean = synchronized(this) {
            val t = elapsed()
            captured === generation && t >= pending.born && t - pending.born < lifetimeMs
        }
        return if (pending.scope == current && valid()) ::valid else null
    }
}

/** Capture before starting external work. Revoke on logout, replacement or withdrawal. */
internal class RequestFence {
    private var active: Any? = null
    @Synchronized fun begin(): Any = Any().also { active = it }
    @Synchronized fun revoke() { active = null }
    @Synchronized fun current(request: Any): Boolean = active === request
    @Synchronized fun finish(request: Any): Boolean {
        if (!current(request)) return false
        revoke()
        return true
    }
}

/** Refuse rather than evict old entries within the same epoch. */
internal fun nextDelivery(seen: List<String>, id: String): List<String>? =
    if (id.isBlank() || id in seen || seen.size >= 4096) null else seen + id

internal fun <T : Any> selectedCopy(selected: T, candidates: List<T>, sameId: (T) -> Boolean): T =
    candidates.single(sameId).also { check(it == selected) }

/** Explicit, one-shot Android activity launch. No data URI, account or service extras. */
internal fun sealedLaunch(
    context: android.content.Context, activity: Class<out android.app.Activity>,
    requestCode: Int, action: String, nonce: String
): android.app.PendingIntent {
    require(java.util.UUID.fromString(nonce).toString() == nonce)
    val call = android.content.Intent(context, activity)
        .setAction(action).putExtra("continuation_id", nonce)
        .addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP)
    return android.app.PendingIntent.getActivity(context, requestCode, call,
        android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_ONE_SHOT or
            android.app.PendingIntent.FLAG_CANCEL_CURRENT)
}
