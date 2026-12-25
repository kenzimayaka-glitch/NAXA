package cm.naxa.kiosko

import cm.naxa.session.*
import org.json.JSONObject
import java.text.Normalizer
import java.util.Locale

internal class KioskoAccess private constructor(
    private val origin: PublicEndpoint, private val call: Request, private val actor: String,
    private val scope: String, override val untilMillis: Long, token: String
) : AuthorizedRead {
    @Volatile private var access = token
    val gateway by lazy { NativeTreasuryGateway(origin.origin, origin.key) {
        check(System.currentTimeMillis() < untilMillis)
        access.also { check(it.isNotEmpty()) }
    } }
    override fun clear() { access = "" }
    override fun signOut(): () -> Unit {
        val previous = access
        clear()
        return {
            if (previous.isNotBlank()) call("/auth/v1/logout?scope=local", JSONObject(), previous)
            Unit
        }
    }
    override fun revalidate() {
        try {
            val token = access
            check(System.currentTimeMillis() < untilMillis && verify(call, actor, token) == scope)
            // Logout, an expired lease or mandatory password reset while the RPC ran invalidates its answer.
            check(access == token && System.currentTimeMillis() < untilMillis)
        } catch (e: Exception) { clear(); throw e }
    }
    companion object {
        private fun verify(call: Request, actor: String, token: String): String {
            require(uuid(actor) && isToken(token))
            fun checkActor() {
                val user = call("/auth/v1/user", null, token) as JSONObject
                val meta = user.optJSONObject("app_metadata")
                check(user.get("id") == actor && (meta == null || meta.isNull("must_change_password") || meta.get("must_change_password") == false))
            }
            checkActor()
            val context = call("/rest/v1/rpc/kiosko_gateway", JSONObject()
                .put("p_operation", "workspace_context").put("p_args", JSONObject()).put("p_actor", JSONObject.NULL), token) as JSONObject
            check(context.get("actor") == actor && context.get("app_code") == "kiosko" && uuid(context.getString("app_id")))
            checkActor()
            return listOf(context.getString("app_id"), context.getJSONArray("sites").toString(),
                context.getJSONArray("billing_orgs").toString()).joinToString("\n")
        }
        fun signIn(endpoint: PublicEndpoint, identifier: String, password: String,
                   call: Request = endpoint::request): KioskoAccess {
            val login = Normalizer.normalize(identifier.trim(), Normalizer.Form.NFKC).uppercase(Locale.ROOT)
            require(login.length in 5..49 && login.matches(Regex("KS-[A-Z0-9]+(?:-[A-Z0-9]+)*")) &&
                !login.matches(Regex("KS-[A-F0-9]{20}")))
            require(password.codePointCount(0, password.length) in 8..64 && password.isNotBlank() &&
                password.toByteArray().size <= 72)
            val r = call("/functions/v1/kiosko-identity-v2", JSONObject().put("action", "login")
                .put("identifier", login).put("password", password), null) as JSONObject
            check(r.get("ok") == true)
            val token = r.getString("access_token")
            val actor = r.getString("actor")
            val permitted = verify(call, actor, token)
            return KioskoAccess(endpoint, call, actor, permitted,
                expiry(token, actor, 300, System.currentTimeMillis()), token)
        }
    }
}
