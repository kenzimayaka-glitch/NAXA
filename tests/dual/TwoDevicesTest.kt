package cm.naxa.tv
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.test.platform.app.InstrumentationRegistry
import java.net.Socket
import org.json.JSONObject
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
class TwoDevicesTest{
 @get:Rule val ui=createComposeRule()
 private val args=InstrumentationRegistry.getArguments()
 // Test-only loopback over adb reverse to the runner's PostgREST.
 private fun rpc(player:Int,data:JSONObject):JSONObject=Socket("127.0.0.1",8931).use{socket->
  socket.soTimeout=8000
  val bytes=data.toString().toByteArray()
  val token=args.getString("player"+player)!!
  val headers="POST /rpc/tv_quiz HTTP/1.0\r\nHost: localhost\r\nAuthorization: Bearer $token\r\nContent-Type: application/json\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
  socket.getOutputStream().apply{write(headers.toByteArray());write(bytes);flush()}
  val reply=socket.getInputStream().bufferedReader().readText()
  check(reply.lineSequence().first().contains(" 200 ")){reply.take(350)}
  JSONObject(reply.substringAfter("\r\n\r\n"))
 }
 @Volatile private var latest:JSONObject?=null
 @Test fun compete(){
  val invite=args.getString("invite")
  val guest=invite!=null
  val t:TranslateTV={fr,en,_->if(guest)en else fr}
  ui.setContent{MaterialTheme{Column(Modifier.verticalScroll(rememberScrollState())){
   QuizDuel("runner",t){data->rpc(1,data).also{latest=it}}
  }}}
  ui.onNodeWithText(if(guest)"Private quiz duel" else "Duel quiz privé").performClick()
  if(guest){
   ui.onNodeWithText("Private code").performScrollTo().performTextInput(invite!!)
   ui.onNodeWithText("Join").performScrollTo().performClick()
  }else ui.onNodeWithText("Culture générale").performScrollTo().performClick()
  for(n in 1..5){
   ui.waitUntil(if(n==1)120000L else 35000L){latest?.optInt("round")==n && ui.onAllNodesWithText("$n/5 ·",substring=true).fetchSemanticsNodes().isNotEmpty()}
   val current=latest!!
   assertFalse(current.has("review"))
   val index=if(guest)1 else 0
   val option=current.getJSONArray("options").getJSONArray(index).getString(index)
   ui.onNodeWithText(option).performScrollTo().performClick()
   ui.waitUntil(13000){latest?.optBoolean("answered")==true}
  }
  ui.waitUntil(35000){latest?.optBoolean("done")==true}
  ui.waitUntil(10000){ui.onAllNodesWithText(if(guest)"Correct answer ·" else "Bonne réponse ·",substring=true).fetchSemanticsNodes().size==5}
  val result=latest!!
  val label=if(guest)"Score · you / opponent" else "Score · vous / adversaire"
  ui.onNodeWithText(label+" "+result.getInt("mine")+" / "+result.getInt("other")).assertExists()
  assertEquals(5,result.getJSONArray("review").length())
 }
}