package cm.naxa.mynaxa

import cm.naxa.session.*
import org.json.JSONObject
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test
import java.util.Base64

class NativeSessionTest {
    private val id = "10000000-0000-4000-8000-000000000011"
    private val other = "20000000-0000-4000-8000-000000000022"
    private val e = PublicEndpoint("https://local.invalid", "sb_publishable_fixture")
    private val now = System.currentTimeMillis()
    private fun token(actor: String = id, seconds: Int = 3600): String {
        val claims = JSONObject().put("sub", actor).put("session_id", other).put("exp", now / 1000 + seconds)
        return "header." + Base64.getUrlEncoder().withoutPadding().encodeToString(claims.toString().toByteArray()) + ".fixture"
    }
    @Test fun expiryCannotExtendOrSwapIdentity() {
        assertEquals(now + 300000, expiry(token(), id, 300, now))
        assertTrue(runCatching { expiry(token(other), id, 300, now) }.isFailure)
        assertTrue(runCatching { expiry(token(seconds = -1), id, 300, now) }.isFailure)
    }
    @Test fun rejectMisconfiguration() {
        for (url in listOf("http://local.invalid", "https://user@local.invalid", "https://local.invalid/?x"))
            assertTrue(runCatching { PublicEndpoint(url, e.key) }.isFailure)
        assertTrue(runCatching { PublicEndpoint(e.origin, "non-public") }.isFailure)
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
    @Test fun denyBeforeDashboard() {
        status = "temporary"
        assertTrue(runCatching { sign() }.isFailure)
        status = "ready"
        allowed = false
        assertTrue(runCatching { sign() }.isFailure)
        assertEquals(0, reads)
    }
    @Test fun challengeBeforeRead() {
        mfa = true
        assertTrue(runCatching { sign() }.isFailure)
        assertEquals(0, reads)
        assertEquals(role, sign("000123").scope.role)
        assertTrue(verified)
    }
    @Test fun denyNewScopeAndRevokedSession() {
        val s = sign()
        s.revalidate()
        role = "administrator"
        assertTrue(runCatching { s.revalidate() }.isFailure)
        role = "brand_ambassador"
        assertTrue(runCatching { s.revalidate() }.isFailure)
        val t = sign()
        allowed = false
        assertTrue(runCatching { t.revalidate() }.isFailure)
    }
    @Test fun rejectUnknownAndDuplicate() {
        assertTrue(runCatching { Scope.read(data().put("role","owner")) }.isFailure)
        assertTrue(runCatching { Scope.read(data().put("applications",JSONArray().put(row()).put(row()))) }.isFailure)
        assertTrue(runCatching { Scope.read(data().put("planned_assignments",JSONArray().put(row().put("status","planned")))) }.isFailure)
    }

    @Test fun refuseStaleOrReassignedMfaBeforeReadingApplications() {
        mfa = true
        for (mode in listOf("unchanged", "changedActor", "reset", "interrupted")) {
            verified = false
            val guarded: Request = { path, body, current ->
                val reply = request(path, body, current)
                when {
                    path.endsWith("/verify") && mode == "unchanged" ->
                        JSONObject().put("access_token", current)
                    verified && path.endsWith("/user") -> when (mode) {
                        "changedActor" -> JSONObject().put("id", other)
                        "reset" -> JSONObject().put("id", id).put("app_metadata",
                            JSONObject().put("must_change_password", true))
                        "interrupted" -> throw java.io.IOException()
                        else -> reply
                    }
                    else -> reply
                }
            }
            assertTrue(runCatching {
                StaffAccess.signIn(guarded, "a@local.invalid", "fixture1", "000123")
            }.isFailure)
            assertEquals(0, reads)
        }
        assertEquals(role, sign("000123").scope.role)
    }
}
