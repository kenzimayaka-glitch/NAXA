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
class OnlineQuizTest{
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
 @Test fun complete(){
  ui.setContent{MaterialTheme{Column(Modifier.verticalScroll(rememberScrollState())){
   QuizDuel("runner",{f,_,_->f}){data->rpc(1,data).also{latest=it}}
  }}}
  ui.onNodeWithText("Duel quiz privé").performClick()
  ui.onNodeWithText("Afrique et Cameroun").performScrollTo().performClick()
  ui.waitUntil(15000){latest!=null}
  val id=latest!!.getString("id")
  val start=System.nanoTime()
  fun body(action:String)=JSONObject().put("p_action",action).put("p_room",id)
  rpc(2,body("join"))
  for(n in 1..5){
   ui.waitUntil(30000){latest?.optInt("round")==n && ui.onAllNodesWithText("$n/5 ·",substring=true).fetchSemanticsNodes().isNotEmpty()}
   val current=latest!!
   assertFalse(current.has("review"))
   val option=current.getJSONArray("options").getJSONArray(0).getString(0)
   ui.onNodeWithText(option).performScrollTo().performClick()
   ui.waitUntil(9000){latest?.optBoolean("answered")==true}
   val second=rpc(2,body("answer").put("p_round",n).put("p_pick",1))
   assertTrue(second.getBoolean("answered"))
  }
  ui.waitUntil(30000){latest?.optBoolean("done")==true}
  assertTrue((System.nanoTime()-start)/1000000000>=99)
  val other=rpc(2,body("read"))
  assertEquals(latest!!.getInt("mine"),other.getInt("other"))
  assertEquals(latest!!.getInt("other"),other.getInt("mine"))
  ui.waitUntil(5000){ui.onAllNodesWithText("Bonne réponse ·",substring=true).fetchSemanticsNodes().size==5}
 }
}