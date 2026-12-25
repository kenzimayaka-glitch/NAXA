package cm.naxa.mynaxa

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import cm.naxa.session.*
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Test
import org.junit.Rule
import org.junit.Assert.*
import java.util.Base64
import java.util.concurrent.atomic.AtomicInteger

class AccessFormDeviceTest {
    @get:Rule val ui=createComposeRule()
    private val id="10000000-0000-4000-8000-000000000011"
    private val other="20000000-0000-4000-8000-000000000022"
    private val revoked=AtomicInteger()
    private val challenge=AtomicInteger()
    private fun token(seconds:Long):String {
        val c=JSONObject().put("sub",id).put("session_id",other).put("exp",System.currentTimeMillis()/1000+seconds)
        return "header."+Base64.getUrlEncoder().withoutPadding().encodeToString(c.toString().toByteArray())+".fixture"
    }
    private val call:Request={path,body,access ->
        when(path.substringAfterLast('/')){
            "logout?scope=local" -> {
                check(access!=null)
                revoked.incrementAndGet()
                true
            }
            "token?grant_type=password" -> JSONObject().put("access_token",token(500))
            "naxa_control_password_status" -> JSONObject().put("state","ready").put("mfa_required",true)
            "user" -> JSONObject().put("id",id).put("factors",JSONArray().put(JSONObject()
                .put("factor_type","totp").put("status","verified").put("id",other)))
            "naxa_control_mfa_enrollment_allowed" -> true
            "challenge" -> JSONObject().put("id",other)
            "verify" -> {
                check(body?.getString("code")=="000123")
                challenge.incrementAndGet()
                JSONObject().put("access_token",token(450))
            }
            "naxa_control_session_allowed" -> challenge.get()==1
            "naxa_control_dashboard" -> JSONObject().put("role","support").put("applications", JSONArray()
                .put(JSONObject().put("id","example").put("status","active")))
            else -> error("unexpected request")
        }
    }

    @Test fun openAuthorizedWorkspaceThenClearAndRevoke(){
        ui.setContent {
            MaterialTheme {
                AccessForm("QA",true,{account,secret,code ->
                    StaffAccess.signIn(call,account,secret,code)
                }){ access,_ ->
                    Text(access.scope.role)
                }
            }
        }
        ui.onNodeWithTag("account-submit").assertIsNotEnabled()
        ui.onNodeWithTag("account-id").performTextReplacement("member@example.invalid")
        ui.onNodeWithTag("account-secret").performTextReplacement("fixture-only")
        ui.onNodeWithTag("account-code").performTextReplacement("000123")
        ui.onNodeWithTag("account-submit").performScrollTo().assertIsEnabled().performClick()
        ui.waitUntil(10000){ui.onAllNodesWithTag("account-sign-out").fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithText("support").assertExists()
        ui.onNodeWithTag("account-sign-out").performClick()
        ui.waitUntil(10000){revoked.get()==1}
        ui.onNodeWithText("support").assertDoesNotExist()
        ui.onNodeWithTag("account-submit").assertIsNotEnabled()
        assertEquals(1,revoked.get())
    }
}
