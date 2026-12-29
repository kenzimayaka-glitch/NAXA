package cm.naxa.naxaservices

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cm.naxa.naxaservices.auth.AuthSession
import cm.naxa.naxaservices.auth.RememberedSessionChanged
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import cm.naxa.naxaservices.auth.AuthApi

/** Activity lifetime, including recreation. Never serialized into saved instance state. */
internal class SessionMemory : ViewModel() {
    val current = mutableStateOf<AuthSession?>(null)
    val offline = mutableStateOf(false)
    val unlocked = mutableStateOf<String?>(null)
    val persistent = mutableStateOf(false)
    val foreground = mutableIntStateOf(0)
    val verified = mutableIntStateOf(0)
    var stopped = false
    private var restoration: Deferred<AuthSession>? = null
    private var pending: Deferred<AuthSession>? = null
    private var source: AuthSession? = null

    fun endSession(api: AuthApi, token: String) {
        restoration = null
        pending = null
        source = null
        viewModelScope.launch {
            // Revoke both independently, without waiting for the notification service.
            launch { runCatching { api.revokeCurrentDevicePushTokens(token) } }
            runCatching { api.logout(token) }
        }
    }

    suspend fun restore(request: suspend () -> AuthSession): AuthSession {
        val job = restoration ?: viewModelScope.async { request() }.also { restoration = it }
        try {
            return job.await()
        } finally {
            if (restoration === job && job.isCompleted && kotlin.coroutines.coroutineContext[kotlinx.coroutines.Job]?.isActive == true)
                restoration = null
        }
    }

    // A configuration change must not cancel token rotation halfway through.
    // Only the session that started this request may consume its result.
    suspend fun renew(old: AuthSession, request: suspend () -> AuthSession): AuthSession {
        if (current.value?.accessToken != old.accessToken) throw RememberedSessionChanged()
        val job = pending?.takeIf { source?.refreshToken == old.refreshToken }
            ?: viewModelScope.async { request() }.also { pending = it; source = old }
        try {
            val next = job.await()
            if (next.account.memberId != old.account.memberId ||
                next.account.organizationId != old.account.organizationId ||
                next.deviceId != old.deviceId || next.deviceId.isBlank()) {
                throw RememberedSessionChanged()
            }
            return next
        } finally {
            if (pending === job && job.isCompleted && kotlin.coroutines.coroutineContext[kotlinx.coroutines.Job]?.isActive == true) { pending = null; source = null }
        }
    }
}
