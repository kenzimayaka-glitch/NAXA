package cm.naxa.mynaxa

import cm.naxa.session.*
import org.json.JSONArray
import org.json.JSONObject

internal data class Scope(val role: String, val region: String?, val territory: String?,
    val apps: Map<String, String>, val planned: Map<String, String>) {
    companion object {
        private fun ids(rows: JSONArray): Map<String, String> {
            val result = sortedMapOf<String, String>()
            for (i in 0 until rows.length()) {
                val r = rows.getJSONObject(i)
                val id = r.get("id") as String
                val status = r.get("status") as String
                require(id.isNotBlank() && status.isNotBlank() && result.put(id, status) == null)
            }
            return result
        }
        fun read(d: JSONObject): Scope {
            val role = d.getString("role")
            require(role in setOf("administrator", "commercial", "technical", "brand_ambassador", "finance", "support"))
            val apps = ids(d.getJSONArray("applications"))
            val planned = if (d.isNull("planned_assignments")) emptyMap() else ids(d.getJSONArray("planned_assignments"))
            require(role == "administrator" || apps.values.all { it == "active" })
            require(planned.all { it.key !in apps && it.value == "planned" })
            fun field(k: String) = if (d.isNull(k)) null else d.get(k) as String
            return Scope(role, field("region_code"), field("territory"), apps, planned)
        }
    }
}

internal class StaffAccess private constructor(private val call: Request, val scope: Scope,
    override val untilMillis: Long, token: String) : AuthorizedRead {
    @Volatile private var access = token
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
        val state = StaffWorkspaceRead.load({
            val token = access
            check(isToken(token) && System.currentTimeMillis() < untilMillis)
            val fresh = dashboard(call, token)
            check(access == token && fresh == scope && System.currentTimeMillis() < untilMillis)
            StaffWorkspaceRead.Reply(StaffReadState.Verdict.VERIFIED, fresh.role, untilMillis)
        }, scope.role, System::currentTimeMillis)
        if (state.view != StaffReadState.View.VERIFIED_SCOPE) {
            clear()
            error("ACCESS_DENIED")
        }
    }
    companion object {
        private const val rpc = "/rest/v1/rpc/naxa_control_"
        private fun dashboard(call: Request, token: String): Scope {
            check(isToken(token) && call(rpc + "session_allowed", JSONObject(), token) == true)
            val current = Scope.read(call(rpc + "dashboard", JSONObject().put("p_app", JSONObject.NULL), token) as JSONObject)
            // The assignment read is not an authorization to display data after revocation.
            check(call(rpc + "session_allowed", JSONObject(), token) == true)
            return current
        }
        fun signIn(call: Request, email: String, password: String, code: String): StaffAccess {
            require(email.contains('@') && password.isNotBlank())
            val result = call("/auth/v1/token?grant_type=password",
                JSONObject().put("email", email.trim()).put("password", password), null) as JSONObject
            var token = result.getString("access_token")
            check(isToken(token))
            val status = call(rpc + "password_status", JSONObject(), token) as JSONObject
            check(status.getString("state") in setOf("ready","legacy"))
            val user = call("/auth/v1/user", null, token) as JSONObject
            val actor = user.getString("id")
            require(uuid(actor) && user.optJSONObject("app_metadata")?.optBoolean("must_change_password") != true)
            if (status.get("mfa_required") as Boolean) {
                require(code.matches(Regex("[0-9]{6}")) && call(rpc + "mfa_enrollment_allowed", JSONObject(), token) == true)
                val factors = user.getJSONArray("factors")
                val f = (0 until factors.length()).map { factors.getJSONObject(it) }.first {
                    it.optString("factor_type") == "totp" && it.optString("status") == "verified" && uuid(it.optString("id"))
                }
                val path = "/auth/v1/factors/" + f.getString("id")
                val challenge = (call("$path/challenge", JSONObject(), token) as JSONObject).getString("id")
                require(uuid(challenge))
                val provisional = token
                token = (call("$path/verify", JSONObject().put("challenge_id", challenge)
                    .put("code", code), token) as JSONObject).getString("access_token")
                check(isToken(token) && token != provisional)
                val confirmed = call("/auth/v1/user", null, token) as JSONObject
                check(confirmed.get("id") == actor && confirmed.optJSONObject("app_metadata")
                    ?.optBoolean("must_change_password") != true)
            }
            val scope = dashboard(call, token)
            return StaffAccess(call, scope, expiry(token, actor, 540, System.currentTimeMillis()), token)
        }
    }
}
