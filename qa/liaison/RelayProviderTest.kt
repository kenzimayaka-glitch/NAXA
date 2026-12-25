package cm.naxa.naxaservices
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.json.*
import org.junit.*

class RelayProviderTest {
 @get:Rule val screen=createAndroidComposeRule<MainActivity>()
 private fun tap(t:String){screen.onNodeWithText(t).performScrollTo().performClick()}

 private fun send(op:String,input:JSONObject=JSONObject()):JSONObject =
  kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
   java.net.Socket("127.0.0.1",4198).use { s ->
    s.soTimeout=9000
    val line=JSONObject().put("op",op).put("input",input).toString()+"\n"
    s.getOutputStream().write(line.toByteArray())
    val result=JSONObject(s.getInputStream().bufferedReader().readLine()?:throw java.io.IOException("lost reply"))
    if(result.optBoolean("denied",false))throw java.io.IOException("denied")
    result
   }
  }

 private fun start(){
  screen.runOnUiThread { screen.activity.setContent { MaterialTheme {
   MissionWorkspace(Modifier,{}) { op,p -> send(op,p) }
  }}}
  tap("Actualiser les missions")
 }
 private fun decide(item:String,action:String){
  start()
  tap(item)
  screen.onAllNodes(hasSetTextAction())[0].performScrollTo().performTextInput("Compte rendu du prestataire")
  tap(action)
  screen.onNodeWithText("Enregistré — transmission : queued").assertExists()
 }
 @Test fun accept(){decide("Repair leak fixture · offered","Accepter")}
 @Test fun finishWork(){decide("Repair leak fixture · accepted","Terminer")}
 @Test fun decline(){decide("Refusal fixture · offered","Refuser")}
 @Test fun revoked(){
  start()
  screen.onNodeWithText("Opération non confirmée. Actualisez les missions.").assertExists()
  screen.onNodeWithText("fixture ·",substring=true).assertDoesNotExist()
 }
}
