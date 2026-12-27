package cm.naxa.services.beneficiary

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Telephony
import java.util.concurrent.Executors

class SmsReceiver:BroadcastReceiver() {
    companion object { private val executor=Executors.newSingleThreadExecutor() }
    override fun onReceive(context:Context,intent:Intent?) {
        if(intent?.action!=Telephony.Sms.Intents.SMS_RECEIVED_ACTION)return
        val app=context.applicationContext
        val user = SecureVault.get(app, "supabase_user_id")?.takeIf { it.isNotBlank() } ?: return
        val registrations = enrollments(app)
        fun permitted() = app.checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
        val parts = runCatching { Telephony.Sms.Intents.getMessagesFromIntent(intent) }.getOrNull() ?: return
        val origin = parts.firstOrNull()?.originatingAddress ?: return
        if (parts.any { it.originatingAddress != origin }) return
        val route = registrations.route(origin, permitted()) ?: return
        val device = route.device
        fun stillAllowed() = SecureVault.get(app, "supabase_user_id") == user &&
            registrations.route(origin, permitted()) == route
        val message = CapturePolicy.multipart(parts.map { it.messageBody }) ?: return
        if (!CapturePolicy.creditCandidate(route.channel, message)) return
        val received = System.currentTimeMillis()
        if (!CaptureIncidents.begin(app, device)) {
            runCatching { registrations.report(route, "Journal indisponible. Vérification requise.") }
            return
        }
        val pending = goAsync()
        executor.execute {
            try {
                // An intervening withdrawal, re-enrollment or logout cancels queued work.
                if (stillAllowed()) {
                    BeneficiaryApi.capture(app, device, origin, message, received, ::stillAllowed)
                    check(CaptureIncidents.confirm(app, device))
                    registrations.report(route, "Crédit transmis au rapprochement.")
                }
            } catch (_: Exception) {
                runCatching { registrations.report(route, "Transmission à vérifier.") }
            } finally {
                pending.finish()
            }
        }
    }
}

/** Counts transmissions without positive server acknowledgment, scoped to the enrolled
 * device. No message, sender, amount, reference, credentials or raw SMS are persisted.
 * A later success removes only its own pending count. */
internal object CaptureIncidents {
    private fun prefs(context:Context)=context.applicationContext.getSharedPreferences("ns_beneficiary_incident_counts_v1",Context.MODE_PRIVATE)
    @Synchronized fun outstanding(context:Context,device:String):Int = prefs(context).getInt(device,0).coerceAtLeast(0)
    @Synchronized fun begin(context:Context,device:String):Boolean {
        val next=CapturePolicy.nextOutstanding(outstanding(context,device),false) ?: return false
        return prefs(context).edit().putInt(device,next).commit()
    }
    @Synchronized fun confirm(context:Context,device:String):Boolean {
        val next=CapturePolicy.nextOutstanding(outstanding(context,device),true) ?: return false
        return prefs(context).edit().putInt(device,next).commit()
    }
}
