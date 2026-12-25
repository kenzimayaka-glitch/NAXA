package cm.naxa.naxaservices
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.json.*
import org.junit.*

class MissionIsolationTest {
 @get:Rule val screen=createAndroidComposeRule<MainActivity>()
 private fun tap(t:String){screen.onNodeWithText(t).performScrollTo().performClick()}
 @Test fun changeProviderAndRecoverLostDecision(){
  val calls=mutableListOf<String>()
  var allowed=true
  fun mission(p:String)=JSONObject().put("id","same").put("provider_id",p).put("state","offered").put("description",p)
  screen.runOnUiThread { screen.activity.setContent { MaterialTheme {
   MissionWorkspace(Modifier,{} ) { op,p->
    if(op=="missions")JSONObject().put("rows",if(allowed)JSONArray().put(mission("A")).put(mission("B")) else JSONArray())
    else{
     check(op=="decide" && p.getString("provider_id")=="B" && p.getString("reason")=="indisponible" && p.getString("state")=="refused")
     calls.add(p.getString("event_id"))
     if(calls.size==1)throw java.io.IOException("offline")
     allowed=false;JSONObject().put("id",p.getString("event_id")).put("transmission","queued")
    }
   }
  }}}
  tap("Actualiser les missions");tap("A · offered")
  val field=screen.onNode(hasSetTextAction())
  field.performTextInput("secret A")
  tap("B · offered");screen.onNodeWithText("secret A").assertDoesNotExist()
  screen.onNodeWithText("Refuser").assertIsNotEnabled()
  field.performTextInput("indisponible")
  tap("Refuser");screen.onNodeWithText("Opération non confirmée. Actualisez les missions.").assertExists()
  tap("Refuser");screen.waitForIdle()
  Assert.assertEquals(2,calls.size);Assert.assertEquals(calls.first(),calls.last())
  screen.onNodeWithText("Refuser").assertDoesNotExist()
  screen.onNodeWithText("B · offered").assertDoesNotExist()
 }
 @Test fun revokedAndReassignedMissionsCannotReceiveAnOldDecision(){
  var provider="A"
  var writes=0
  screen.runOnUiThread { screen.activity.setContent { MaterialTheme {
   MissionWorkspace(Modifier,{}) { op,_ ->
    if(op!="missions")writes++
    val rows=JSONArray()
    if(provider.isNotBlank())rows.put(JSONObject().put("id","same").put("provider_id",provider).put("state","offered").put("description",provider))
    JSONObject().put("rows",rows)
   }
  }}}
  tap("Actualiser les missions")
  fun sendAfterChange(from:String,to:String){
   tap(from+" · offered")
   screen.onNode(hasSetTextAction()).performTextInput("ancien motif")
   screen.runOnIdle { provider=to }
   tap("Accepter")
   screen.waitForIdle()
   Assert.assertEquals(0,writes)
   screen.onNodeWithText("ancien motif").assertDoesNotExist()
   screen.onNodeWithText("Accepter").assertDoesNotExist()
  }
  sendAfterChange("A","B")
  sendAfterChange("B","")
 }
}
