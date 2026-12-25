package cm.naxa.paymentcompanion

/**
 * Defense-in-depth: only Admin, Pharmacy and Partner accounts can process
 * incoming payment SMS after separate in-app consent and Android permission.
 * Client and Promoteur accounts never receive background SMS capture.
 */
object SmsCaptureGate {
    fun safeCandidate(body: String): Boolean {
        val text = java.text.Normalizer.normalize(body, java.text.Normalizer.Form.NFD)
            .replace(Regex("""[\p{M}\p{Cf}]+"""), "").lowercase(java.util.Locale.ROOT)
            .replace(Regex("""[\s\u00a0\u202f]+"""), " ")
        if (Regex("""\b(?:financial transaction id|identifiant de transaction financiere|id transaction)\s*:""").findAll(text).take(2).count() > 1 ||
            Regex("""\b(?:you have received|vous avez recu|your payment(?: of)?|votre paiement de|paiement de|payment de)\b""").findAll(text).take(2).count() > 1) return false
        return !Regex("""\b(?:o[\s.-]*t[\s.-]*p|p[\s.-]*i[\s.-]*n|passcode|password|secret|mot\s+de\s+passe|code\s+(?:(?:de\s+|d['’]\s*)?(?:verification|confirmation|securite|authentification|connexion)|confidentiel|(?:a\s+)?usage\s+unique)|(?:verification|security|authentication|login|confirmation|one[\s-]+time)\s+(?:password|code))\b""").containsMatchIn(text)
    }

    fun canCapture(
        role: String?,
        explicitConsent: Boolean,
        runtimePermissionGranted: Boolean,
        channel: String?
    ): Boolean {
        if (role !in setOf("admin", "pharmacie", "partenaire") ||
            !explicitConsent || !runtimePermissionGranted) return false
        return channel == "orange_money" || channel == "mtn_momo"
    }
}

/** No raw message is kept. Bind each queued job to a single account and enrollment. */
internal class CaptureDestination(
    val user:String, val role:String, val partner:String?, val device:String, val credential:String, val base:String
) {
    fun accepts(current:CaptureDestination?,allowed:Boolean):Boolean =
        allowed && current != null && user.isNotBlank() && device.isNotBlank() && credential.isNotBlank() &&
        base.startsWith("https://") && role in setOf("admin","pharmacie","partenaire") &&
        (if(role=="partenaire") !partner.isNullOrBlank() else partner==null) &&
        current.user==user && current.role==role && current.partner==partner &&
        current.device==device && current.credential==credential && current.base==base
}

/** A successful HTTP status alone cannot attest capture or settlement. */
internal object CaptureReply {
    fun status(admin:Boolean, received:Boolean, status:String?, event:String?, receipt:Boolean):String {
        check(received) { "Réception du SMS non confirmée." }
        val linked=!event.isNullOrBlank() && event!="null"
        if (!admin) {
            check(status=="duplicate" || (status=="waiting_for_pair" && linked)) { "Rapprochement non confirmé." }
            return "received_for_matching"
        }
        return when(status) {
            "manual_review","filtered_out","ambiguous","duplicate" -> status
            "auto_confirmed_partner_subscription","auto_confirmed_admin_sms" -> {
                check(linked && receipt) { "Reçu de règlement manquant." }
                status
            }
            else -> error("État de collecte inconnu.")
        }
    }

    fun notification(received:Boolean,status:String?,event:String?) = received &&
        (status=="duplicate" || (status=="manual_review" && !event.isNullOrBlank() && event!="null"))
}
