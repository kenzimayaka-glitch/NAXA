package cm.naxa.services.beneficiary

internal object CapturePolicy {
    fun <T> guardedExchange(valid:()->Boolean, request:()->T):T {
        check(valid()) { "Session modifiée avant envoi." }
        val result=request()
        check(valid()) { "Session modifiée pendant l’envoi. Vérifiez le rapprochement." }
        return result
    }

    fun multipart(parts:List<String?>):String? {
        if(parts.isEmpty() || parts.any { it.isNullOrEmpty() }) return null
        val body=StringBuilder()
        for(part in parts) {
            if(requireNotNull(part).length>8000-body.length) return null
            body.append(part)
        }
        return body.toString()
    }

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
            .replace(Regex("""[\p{M}\p{Cf}]+"""), "").lowercase(java.util.Locale.ROOT)
            .replace(Regex("""[\s\u00a0\u202f]+"""), " ")
        if (Regex("""\b(?:o[\s.-]*t[\s.-]*p|p[\s.-]*i[\s.-]*n|passcode|password|secret|mot\s+de\s+passe|code\s+(?:(?:de\s+|d['’]\s*)?(?:verification|confirmation|securite|authentification|connexion)|confidentiel|(?:a\s+)?usage\s+unique)|(?:verification|security|authentication|login|confirmation|one[\s-]+time)\s+(?:password|code))\b""").containsMatchIn(text)) return false
        if (Regex("""\b(?:financial transaction id|identifiant de transaction financiere|id transaction)\s*:""").findAll(text).take(2).count() > 1 ||
            Regex("""\b(?:you have received|vous avez recu|your payment(?: of)?|votre paiement de|paiement de|payment de)\b""").findAll(text).take(2).count() > 1) return false
        val reference=Regex("""\b(?:financial transaction id|identifiant de transaction financiere|id transaction)\s*:\s*([a-z0-9.-]+)""").find(text) ?: return false
        if (reference.groupValues[1].none { it.isLetterOrDigit() }) return false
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
