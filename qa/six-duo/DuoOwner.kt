package cm.naxa.loyable

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.test.platform.app.InstrumentationRegistry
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

class DuoOwner {
 @get:Rule val ui=createComposeRule()
 private fun tap(t:String){ui.onNodeWithText(t).performScrollTo().performClick()}
 private fun waitText(t:String){
  ui.waitUntil(15000){ui.onAllNodesWithText(t,substring=true).fetchSemanticsNodes().isNotEmpty()}
 }
 @Test fun approve(){
  val id=requireNotNull(InstrumentationRegistry.getArguments().getString("request"))
  ui.setContent{MaterialTheme{Column(Modifier.verticalScroll(rememberScrollState())){
   MaintenanceReviewBody("owner","fr",id,::bridge)
  }}}
  tap("Actualiser les devis")
  waitText("Remplacer le joint")
  ui.onNodeWithText("10000 FCFA",substring=true).assertExists()
  tap("Décision");tap("Approuver")
  ui.onNode(hasSetTextAction()).performScrollTo().performTextReplacement("Accord après contrôle")
  tap("Confirmer")
  waitText("Service indisponible")
  ui.onNodeWithText("Transmission en attente").assertDoesNotExist()
  tap("Actualiser les devis")
  waitText("approved")
  ui.onNodeWithText("Décision").assertDoesNotExist()
 }
}