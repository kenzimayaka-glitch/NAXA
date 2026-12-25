package cm.naxa.cotiz

import org.json.JSONObject
import java.time.Instant
import java.net.URI

internal object CotizInvite {
    private val opaque = Regex("[a-f0-9]{64}")
    private val id = Regex("(?i)[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}")

    fun token(input: String, page: String): String {
        val v = input.trim()
        if (opaque.matches(v)) return v
        if (page.isBlank() || !v.startsWith(page + "#invite=")) return ""
        val base = runCatching { URI(page) }.getOrNull() ?: return ""
        if (base.scheme != "https" || base.host == null || base.rawUserInfo != null ||
            base.rawFragment != null || base.rawQuery != null) return ""
        return v.removePrefix(page + "#invite=").takeIf(opaque::matches).orEmpty()
    }

    fun receipt(result: Any): Boolean = result is JSONObject &&
        result.opt("state") == "acknowledged" && id.matches(result.optString("id"))

    fun available(data: JSONObject?): Boolean = data != null && data.opt("state") == "available" &&
        (data.opt("group_name") as? String)?.isNotBlank() == true &&
        (data.opt("rules") as? String)?.isNotBlank() == true &&
        (data.opt("version") as? Int ?: 0) > 0 &&
        runCatching { Instant.parse(data.getString("expires_at")).isAfter(Instant.now()) }.getOrDefault(false)
}
