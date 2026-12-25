package cm.naxa.services.beneficiary

internal object CapturePolicy {
    // A stored candidate is acknowledged even when awaiting review; it is not a paid entitlement.
    fun acknowledged(status: String?): Boolean = status in setOf("pending","matched","review","rejected")
    fun nextOutstanding(count:Int, acknowledged:Boolean):Int? =
        if(count < 0 || (acknowledged && count == 0) || (!acknowledged && count == Int.MAX_VALUE)) null
        else if(acknowledged) count-1 else count+1

    fun channel(origin: String?): String? = when (origin) {
        "MobileMoney" -> "mtn_momo"
        "OrangeMoney" -> "orange_money"
        else -> null
    }
    fun allowed(enrolled: String?, consent: Boolean, permission: Boolean, origin: String?): Boolean =
        enrolled != null && consent && permission && channel(origin) == enrolled

    // Only recognizable credit-shaped messages may leave the beneficiary phone.
    // Server parsing and paired-proof verification remain authoritative.
    fun creditCandidate(channel: String, message: String): Boolean {
        if (message.length !in 12..8000) return false
        val text = java.text.Normalizer.normalize(message, java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").lowercase(java.util.Locale.ROOT)
        if (Regex("\\b(?:otp|pin|code de confirmation|code de securite|code de verification|mot de passe|passcode|verification code|security code|one.time (?:password|code)|code secret|code confidentiel)\\b").containsMatchIn(text)) return false
        return when (channel) {
            "mtn_momo" -> (text.contains("vous avez recu") || text.contains("you have received")) &&
                (text.contains("financial transaction id") || text.contains("identifiant de transaction financiere"))
            "orange_money" -> text.contains("payment de ") && text.contains("id transaction:") && text.contains("montant transaction:")
            else -> false
        }
    }
}

internal data class ReviewScope(val account:String,val device:String,val channel:String) {
    fun valid(current:ReviewScope?)=this==current && account.isNotBlank() && device.isNotBlank() &&
        channel in setOf("mtn_momo","orange_money")
    fun mayReject(current:ReviewScope?,status:String?,candidate:String?,epoch:Long,latest:Long)=
        valid(current) && status=="review" && !candidate.isNullOrBlank() && epoch==latest
}
