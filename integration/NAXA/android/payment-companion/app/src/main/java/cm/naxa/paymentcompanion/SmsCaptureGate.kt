package cm.naxa.paymentcompanion

/**
 * Defense-in-depth: only Admin, Pharmacy and Partner accounts can process
 * incoming payment SMS after separate in-app consent and Android permission.
 * Client and Promoteur accounts never receive background SMS capture.
 */
object SmsCaptureGate {
    fun safeCandidate(body: String): Boolean {
        val text = java.text.Normalizer.normalize(body, java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").lowercase(java.util.Locale.ROOT)
        return !Regex("""\b(?:otp|pin|passcode|password|mot de passe|code (?:secret|confidentiel|de (?:verification|confirmation|securite))|(?:verification|security|one.time) code)\b""").containsMatchIn(text)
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
