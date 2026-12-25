package cm.naxa.loyable

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.json.JSONObject
import org.junit.Test
import org.junit.Rule

class MaintenanceDecisionTest {
 @get:Rule val ui=createComposeRule()
 private fun tap(t:String){ui.onNodeWithText(t).performScrollTo().performClick()}
 @Test fun changedQuoteIsReadAgainBeforeApproval(){
  var price=10000
  val sent=mutableListOf<String>()
  ui.setContent{MaterialTheme{Column(Modifier.verticalScroll(rememberScrollState())){
   MaintenanceReviewBody("owner","fr","REQ"){op,p->
    check(p.getString("request_id")=="REQ")
    if(op=="n6_maintenance_quote_list")JSONObject().put("rows",org.json.JSONArray().put(
     JSONObject().put("mission_id","mission").put("valid_until","2099-01-01T00:00:00Z").put("version",1).put("id","q").put("state",if(sent.isEmpty())"submitted" else "approved").put("amount",price)))
    else{check(p.getString("decision")=="approved");sent.add(p.getString("event_id"));JSONObject().put("id","q").put("state","approved").put("transmission","queued")}
   }
  }}}
  tap("Actualiser les devis")
  fun choose(){tap("Décision");tap("Approuver");ui.onNode(hasSetTextAction()).performScrollTo().performTextInput("accord")}
  choose();ui.runOnIdle{price=12000};tap("Confirmer");ui.waitForIdle()
  org.junit.Assert.assertTrue(sent.isEmpty())
  ui.onNodeWithText("Le devis a changé. Vérifiez-le à nouveau.").assertExists()
  ui.onNodeWithText("Confirmer").assertDoesNotExist()
  choose();tap("Confirmer");ui.waitForIdle()
  org.junit.Assert.assertEquals(1,sent.size);ui.onNodeWithText("Décision").assertDoesNotExist()
 }
 @Test fun expiredAndSupersededQuotesCannotBeApproved(){
  var newer=false
  var writes=0
  fun quote(v:Int,until:String)=JSONObject().put("id","q"+v).put("mission_id","m")
   .put("version",v).put("state","submitted").put("valid_until",until).put("amount",v*5000)
  ui.setContent{MaterialTheme{Column(Modifier.verticalScroll(rememberScrollState())){
   MaintenanceReviewBody("owner","fr","REQ"){op,_->
    if(op!="n6_maintenance_quote_list")writes++
    val rows=org.json.JSONArray().put(quote(1,"2099-01-01T12:00:00+01:00"))
    if(newer)rows.put(quote(2,"2020-01-01T00:00:00Z"))
    JSONObject().put("rows",rows)
   }
  }}}
  tap("Actualiser les devis")
  tap("Décision");tap("Approuver")
  ui.onNode(hasSetTextAction()).performScrollTo().performTextInput("accord")
  ui.runOnIdle{newer=true}
  tap("Confirmer");ui.waitForIdle()
  org.junit.Assert.assertEquals(0,writes)
  ui.onNodeWithText("Décision").assertDoesNotExist()
  ui.onNodeWithText("Confirmer").assertDoesNotExist()
 }
}
