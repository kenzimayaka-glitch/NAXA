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

class RelayOwnerTest {
 @get:Rule val ui=createComposeRule()
 private fun tap(t:String){ui.onNodeWithText(t).performScrollTo().performClick()}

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

 @Test fun approveAndRecover(){
  val id=send("request").getString("id")
  ui.setContent{MaterialTheme{Column(Modifier.verticalScroll(rememberScrollState())){
   MaintenanceReviewBody("owner","fr",id){op,p->send(op,p)}
  }}}
  tap("Actualiser les devis")
  ui.onNodeWithText("10000 FCFA",substring=true).assertExists()
  tap("Décision"); tap("Approuver")
  ui.onNode(hasSetTextAction()).performScrollTo().performTextInput("Accord du bailleur")
  tap("Confirmer")
  ui.onNodeWithText("Service indisponible").assertExists()
  tap("Actualiser les devis")
  ui.onNodeWithText("Version 1 · approved").assertExists()
  ui.onNodeWithText("Décision").assertDoesNotExist()
 }
}
