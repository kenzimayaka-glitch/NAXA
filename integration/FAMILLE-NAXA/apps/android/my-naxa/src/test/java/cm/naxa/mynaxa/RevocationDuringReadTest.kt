package cm.naxa.mynaxa

import cm.naxa.session.*
import org.json.JSONObject
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test
import java.util.Base64

class RevocationDuringReadTest {
    private val id = "10000000-0000-4000-8000-000000000011"
    private val other = "20000000-0000-4000-8000-000000000022"
    private val e = PublicEndpoint("https://local.invalid", "sb_publishable_fixture")
    private val now = System.currentTimeMillis()
    private fun token(actor: String = id, seconds: Int = 3600): String {
        val claims = JSONObject().put("sub", actor).put("session_id", other).put("exp", now / 1000 + seconds)
        return "header." + Base64.getUrlEncoder().withoutPadding().encodeToString(claims.toString().toByteArray()) + ".fixture"
    }
    private var allowed = true
    private var role = "brand_ambassador"
    private var status = "ready"
    private var mfa = false
    private var verified = false
    private var reads = 0
    private fun row() = JSONObject().put("id", other).put("status","active")
    private fun data() = JSONObject().put("role",role).put("applications",JSONArray().put(row()))
    private val request: Request = { path, body, access ->
        when(path.substringAfterLast('/')) {
            "token?grant_type=password" -> JSONObject().put("access_token",token())
            "user" -> JSONObject().put("id",id).put("factors",JSONArray().put(JSONObject()
                .put("status","verified").put("factor_type","totp").put("id",other)))
            "naxa_control_password_status" -> JSONObject().put("state",status).put("mfa_required",mfa)
            "naxa_control_mfa_enrollment_allowed" -> true
            "challenge" -> JSONObject().put("id",id)
            "verify" -> {
                check(body!!.getString("challenge_id") == id && body.getString("code") == "000123")
                verified = true
                JSONObject().put("access_token",token(seconds = 300))
            }
            "naxa_control_session_allowed" -> allowed && (!mfa || verified)
            "naxa_control_dashboard" -> {
                check(access != null && body!!.has("p_app") && body.isNull("p_app"))
                reads++
                data()
            }
            else -> error("Unexpected operation")
        }
    }
    private fun sign(code: String = "") = StaffAccess.signIn(request, "a@local.invalid", "fixture1", code)
    @Test fun revokeBeforeDashboardReturns() {
        mfa = true
        var revoked = false
        val watch:Request = { path,body,t ->
            request(path,body,t).also { if (revoked && path.endsWith("dashboard")) allowed=false }
        }
        val user=StaffAccess.signIn(watch, "a@local.invalid","fixture1","000123")
        assertTrue(verified)
        user.revalidate()
        revoked=true
        assertTrue(runCatching { user.revalidate() }.isFailure)
        allowed=true
        revoked=false
        val before=reads
        assertTrue(runCatching { user.revalidate() }.isFailure)
        assertEquals(before,reads)
    }
    @Test fun removedAssignmentAndInterruptedResponseRequireNewSession() {
        for (disconnect in listOf(false,true)) {
            var stop=false
            val user=StaffAccess.signIn({ p,b,t ->
                if (stop && p.endsWith("dashboard")) {
                    if (disconnect) throw java.io.IOException()
                    data().put("applications",JSONArray())
                } else request(p,b,t)
            },"a@local.invalid","fixture1","")
            user.revalidate()
            stop=true
            assertTrue(runCatching { user.revalidate() }.isFailure)
            stop=false
            assertTrue(runCatching { user.revalidate() }.isFailure)
        }
    }
}
