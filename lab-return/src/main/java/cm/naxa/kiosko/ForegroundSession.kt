package cm.naxa.kiosko

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex

/** The owner is the Activity's ViewModelStore, never a Bundle or a process singleton.
 * All transitions are main-thread only. A pause invalidates even an unfinished check. */
internal class ForegroundSession<T : Any> : ViewModel() {
    var current by mutableStateOf<T?>(null)
        private set
    var foreground by mutableStateOf(false)
        private set
    var epoch by mutableLongStateOf(0)
        private set
    var interrupted by mutableStateOf(false)
        private set
    private var approved by mutableLongStateOf(-1)
    val visible get() = current != null && foreground && approved == epoch
    private var release: ((T) -> Unit)? = null
    private var closed = false
    val rotation = Mutex()

    fun pause() {
        foreground = false
        epoch++
    }
    fun resume() {
        if (closed || foreground) return
        foreground = true
        retry()
    }
    fun retry() {
        epoch++
        interrupted = false
    }
    fun install(value:T, started:Long, dispose:(T)->Unit) {
        check(!closed && current == null)
        release = dispose
        current = value
        if (started == epoch && foreground) approved = epoch
    }
    fun owns(value:T, started:Long) = !closed && current === value && foreground && epoch == started
    fun confirm(value:T, started:Long) {
        if (owns(value,started)) approved = epoch
    }
    fun unavailable(value:T, started:Long) {
        if (owns(value,started)) {
            approved = -1
            interrupted = true
        }
    }
    /** This check never mints a session. The caller alone decides how to renew or revoke. */
    suspend fun watch(value:T, started:Long, remaining:()->Long, verify:suspend ()->Unit,
                      transient:(Exception)->Boolean, finish:suspend (Exception?)->Unit) {
        while (owns(value,started)) {
            val time = remaining()
            if (time <= 0) { finish(null); return }
            if (visible) delay(minOf(time,45_000L))
            if (!owns(value,started)) return
            if (remaining() <= 0) { finish(null); return }
            try {
                verify()
            } catch (e:CancellationException) { throw e }
            catch (e:Exception) {
                if (!owns(value,started)) return
                if (transient(e)) unavailable(value,started) else finish(e)
                return
            }
            currentCoroutineContext().ensureActive()
            if (!owns(value,started)) return
            if (remaining() <= 0) { finish(null); return }
            confirm(value,started)
        }
    }
    fun detach(): T? {
        val old = current
        current = null
        release = null
        approved = -1
        retry()
        return old
    }
    override fun onCleared() {
        closed = true
        val dispose = release
        detach()?.let { dispose?.invoke(it) }
    }
}
