package cm.naxa.grillad

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Native panel, controlled RPC responses. No payroll entry and no transfer. */
class GrilladPayrollFlowTest {
    @get:Rule val ui = createComposeRule()

    private val employee = "00000000-0000-4000-8000-000000000021"
    private val departed = "00000000-0000-4000-8000-000000000022"
    private val staff = JSONObject().put("pilotage", JSONObject().put("team", JSONArray()
        .put(JSONObject().put("role","seller").put("id",employee).put("name","Eka"))))
    private val warning = "Opération non confirmée. Actualisez avant de réessayer."
    private fun click(label: String) {
        ui.onNodeWithText(label).performScrollTo().assertIsEnabled().performClick()
        ui.waitForIdle()
    }

    @Test fun missingBeneficiaryAndInterruptedApproval() {
        val writes = mutableListOf<JSONObject>()
        val approvals = mutableListOf<JSONObject>()
        var reads = 0
        ui.setContent {
            GrilladTheme(dark = true) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    GrilladPayrollPanel("owner", "owner-test", staff, true) { body ->
                        when (body.getString("action")) {
                            "team_bonus" -> {
                                val write = body.has("revision")
                                if (write) writes.add(body) else reads++
                                // Response 1 omits a franc. It must invalidate the form.
                                val mismatch = write && writes.size == 1
                                val members = JSONArray().put(employee)
                                if (reads == 1 && !write) members.put(departed)
                                JSONObject().put("month",body.getString("month"))
                                    .put("pool",if(mismatch) 10000 else 10001)
                                    .put("revision",if(write) 3 else 2)
                                    .put("employees",members)
                                    .put("allocation","equal_split_uuid_order_remainder")
                            }
                            "payroll_award" -> {
                                val approve = body.has("event")
                                if (approve) approvals.add(body)
                                JSONObject().put("amount",5001).put("paid",JSONObject.NULL)
                                    .put("state",if(approve) "approved" else "ready")
                                    .put("event",if(approvals.size == 1) departed else body.opt("event"))
                            }
                            else -> error("Unexpected action")
                        }
                    }
                }
            }
        }
        val load = "Charger la règle"
        val save = "Enregistrer la prime collective"
        click("Fixe et primes d’objectifs")
        click(load)
        ui.onNodeWithText(save).assertIsNotEnabled()
        click("Retirer les bénéficiaires absents")
        click(save)
        ui.onNodeWithText(warning).assertExists()
        ui.onNodeWithText(save).assertDoesNotExist()
        assertEquals(1,writes.size)
        click(load)
        click(save)
        ui.onNodeWithText(warning).assertDoesNotExist()
        ui.onNodeWithText(save).assertIsEnabled()
        assertEquals(2,reads)
        assertEquals(2,writes.size)
        for (request in writes) {
            assertEquals(2,request.getInt("revision"))
            assertEquals(10001,request.getInt("pool"))
            assertEquals(1,request.getJSONArray("employees").length())
            assertEquals(employee,request.getJSONArray("employees").getString(0))
        }

        // The daily fixed amount uses a separate event from the collective rule.
        click("Calculer le montant dû")
        click("Approuver le montant dû")
        ui.onNodeWithText(warning).assertExists()
        ui.onNodeWithText("Montant dû approuvé").assertDoesNotExist()
        click("Approuver le montant dû")
        ui.onNodeWithText("Montant dû approuvé").assertExists()
        ui.onNodeWithText(warning).assertDoesNotExist()
        assertEquals(2,approvals.size)
        assertEquals(approvals[0].getString("event"), approvals[1].getString("event"))
        for (request in approvals) {
            assertEquals(5001,request.getInt("expected"))
            assertEquals(employee,request.getString("employee"))
            assertEquals("fixed",request.getString("kind"))
        }
    }
}
