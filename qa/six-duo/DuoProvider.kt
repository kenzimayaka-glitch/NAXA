package cm.naxa.naxaservices

import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.Socket
import java.net.InetSocketAddress
import java.io.IOException
import org.json.JSONObject
import androidx.compose.ui.test.*
import androidx.compose.ui.Modifier
import androidx.compose.material3.MaterialTheme
import org.junit.*

private suspend fun bridge(op:String,p:JSONObject):JSONObject = withContext(Dispatchers.IO) {
 Socket().use{ s ->
  s.connect(InetSocketAddress("127.0.0.1",28765),5000)
  s.soTimeout=12000
  val request=JSONObject().put("op",op).put("p",p)
  val writer=s.getOutputStream().bufferedWriter()
  writer.write(request.toString());writer.newLine();writer.flush()
  val message=s.getInputStream().bufferedReader().readLine()?:throw IOException("closed")
  if(message=="null")throw IOException("denied")
  JSONObject(message)
 }
}

class DuoProvider {
 @get:Rule val screen=createAndroidComposeRule<MainActivity>()
 private fun waitText(t:String){
  screen.waitUntil(15000){screen.onAllNodesWithText(t,substring=true).fetchSemanticsNodes().isNotEmpty()}
 }
 private fun tap(t:String){screen.onNodeWithText(t).performScrollTo().performClick()}
 private fun set(i:Int,v:String){screen.onAllNodes(hasSetTextAction())[i].performScrollTo().performTextReplacement(v)}
 private fun start(){
  screen.runOnUiThread { screen.activity.setContent { MaterialTheme {
   MissionWorkspace(Modifier,{},::bridge)
  }}}
  tap("Actualiser les missions")
  waitText("Repair leak fixture")
  screen.onNodeWithText("Repair leak fixture",substring=true).performScrollTo().performClick()
 }
 @Test fun submit(){
  start()
  set(1,"Fuite robinet");set(2,"Remplacer le joint");set(3,"1 jour")
  set(4,"30 jours");set(5,"2099-01-01T00:00:00Z")
  fun add(rate:String){
   set(6,"Joint");set(7,"2");set(8,rate);tap("Ajouter la ligne")
  }
  add("600000000")
  screen.onNodeWithText("Transmettre le devis").assertIsNotEnabled()
  tap("Retirer la ligne")
  add("5000")
  screen.onNodeWithText("Total indicatif : 10000 FCFA").assertExists()
  tap("Transmettre le devis")
  waitText("Opération non confirmée")
  screen.onNodeWithText("Enregistré",substring=true).assertDoesNotExist()
  tap("Actualiser les missions")
  waitText("10000 FCFA · ")
  screen.onNodeWithText("Remplacer le joint").assertDoesNotExist()
 }
 @Test fun readAndRevoke(){
  start()
  waitText("10000 FCFA · approved")
  tap("Actualiser les missions")
  waitText("Opération non confirmée")
  screen.onNodeWithText("Repair leak fixture",substring=true).assertDoesNotExist()
  screen.onNodeWithText("10000 FCFA",substring=true).assertDoesNotExist()
  screen.onNodeWithText("Transmettre le devis").assertDoesNotExist()
 }
}