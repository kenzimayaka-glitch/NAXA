package cm.naxa.paymentcompanion

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.concurrent.Executors

/**
 * Android notification access is broad; NAXA filters locally by the exact
 * payment-app package allowlist and transmits no unrelated notifications.
 */
class NaxaNotificationListenerService : NotificationListenerService() {
    companion object {
        private val EXECUTOR = Executors.newSingleThreadExecutor()
    }

    @Volatile private var connected=false
    override fun onListenerConnected(){super.onListenerConnected();connected=true}
    override fun onListenerDisconnected(){connected=false;super.onListenerDisconnected()}
    override fun onDestroy(){connected=false;super.onDestroy()}
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val item = sbn ?: return
        val sourcePackage = item.packageName
        if (sourcePackage == packageName) return
        val appContext = applicationContext
        val role = SecureVault.get(appContext, "companion_role")
        val consent = SecureVault.get(appContext, "notification_consent_granted") == "true"
        val channel = NotificationCaptureGate.channelFromSourcePackage(sourcePackage) ?: return
        if (!NotificationCaptureGate.canCapture(role, consent, sourcePackage)) return

        val extras = item.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = buildString {
            append(extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty())
            append(" ")
            append(extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty())
            extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.forEach {
                append(" ")
                append(it?.toString().orEmpty())
            }
        }.trim()
        if (text.length !in 12..8000) return
        if (!SmsCaptureGate.safeCandidate("$title $text")) return
        val account = SecureVault.get(appContext, "supabase_user_id")?.takeIf { it.isNotBlank() } ?: return
        val target=NaxaApi.destination(appContext,channel,false) ?: return
        if(target.user!=account || target.role!=role)return
        fun permitted()=NotificationCaptureGate.canCapture(role,
            SecureVault.get(appContext,"notification_consent_granted")=="true",sourcePackage) &&
            connected && (android.os.Build.VERSION.SDK_INT < 27 || appContext.getSystemService(android.app.NotificationManager::class.java).isNotificationListenerAccessGranted(
                android.content.ComponentName(appContext,NaxaNotificationListenerService::class.java)))
        val receivedAt = item.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()

        EXECUTOR.execute {
            val currentRole = SecureVault.get(appContext, "companion_role")
            val currentConsent = SecureVault.get(appContext, "notification_consent_granted") == "true"
            if (currentRole != role || account != SecureVault.get(appContext, "supabase_user_id")) return@execute
            if (!NotificationCaptureGate.canCapture(currentRole, currentConsent, sourcePackage)) return@execute
            try {
                if(!NaxaApi.sendNotificationCandidate(appContext, channel, title, text, sourcePackage, receivedAt,target,::permitted)) return@execute
                SecureVault.put(appContext, "last_notification_candidate_at", System.currentTimeMillis().toString())
                SecureVault.put(appContext, "last_notification_candidate_status", "manual_review")
            } catch (error: Exception) {
                try {
                    if(!target.accepts(NaxaApi.destination(appContext,channel,false),permitted()))return@execute
                    SecureVault.put(appContext, "last_notification_candidate_status", "transmission_failed")
                    SecureVault.put(appContext, "last_notification_candidate_error", "Transmission non confirmée")
                } catch (_: Exception) { }
            }
        }
    }
}
