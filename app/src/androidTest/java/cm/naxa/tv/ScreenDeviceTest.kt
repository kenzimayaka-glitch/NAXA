package cm.naxa.tv
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.material3.MaterialTheme
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import java.util.concurrent.CopyOnWriteArrayList
class ScreenDeviceTest{
 @get:Rule val ui=createComposeRule()
 val fr:TranslateTV={f,_,_->f}
 @Test fun duel(){
  val commands=CopyOnWriteArrayList<String>()
  ui.setContent{MaterialTheme{QuizDuel("fixture",fr){args->
   val action=args.getString("p_action")
   commands.add(action)
   org.json.JSONObject("""{"id":"test","waiting":false,"game":7,"round":1,"seconds":19,"question":0,"prompt":[ "Capitale ?" ],"options":[["Douala"],["Yaoundé"],["Garoua"]],"mine":1,"other":0}""").put("done",commands.contains("answer")).put("answered",false)
  }}}
  ui.onNodeWithText("Duel quiz privé").performClick()
  ui.onNodeWithText("Afrique et Cameroun").performClick()
  ui.waitUntil(6000){ui.onAllNodesWithText("Yaoundé").fetchSemanticsNodes().isNotEmpty()}
  ui.onNodeWithText("Yaoundé").performClick()
  ui.waitUntil(6000){ui.onAllNodesWithText("Score · vous / adversaire 1 / 0").fetchSemanticsNodes().isNotEmpty()}
  assertEquals(1,commands.count{it=="answer"})
 }
 @Test fun editorial(){
  ui.setContent{MaterialTheme{MatchScreen(7,fr){}}}
  for(q in facts(7,fr)){
   ui.onAllNodesWithText("Bonne réponse",substring=true).assertCountEquals(0)
   val prompt=facts(7,fr).single{ui.onAllNodesWithText(it.question,substring=true).fetchSemanticsNodes().isNotEmpty()}
   ui.onNodeWithText(prompt.choices.first()).performScrollTo().performClick()
  }
  ui.onNodeWithText("Résultat 5 / 5").assertExists()
  ui.onAllNodesWithText("2026-12-25",substring=true).assertCountEquals(5)
  ui.onNodeWithText("Nouvelle manche").performScrollTo().performClick()
  ui.onNodeWithText("Résultat 5 / 5").assertDoesNotExist()
 }
 @Test fun ludo(){
  ui.setContent{MaterialTheme{MatchScreen(3,fr){}}}
  ui.onNodeWithText("Duel local").performScrollTo().performClick()
  ui.onNodeWithText("Lancer").performScrollTo().performClick()
  ui.onNodeWithText("Duel local").assertDoesNotExist()
  ui.onNodeWithText("Nouvelle manche").performScrollTo().performClick()
  ui.onNodeWithText("Duel local").assertExists()
 }
 @Test fun cards(){
  ui.setContent{MaterialTheme{MatchScreen(4,fr){}}}
  ui.onNodeWithText("Pioche 24").performScrollTo().performClick()
  ui.onNodeWithText("Pioche 23").assertExists()
  ui.onNodeWithText("Annuler le coup").performScrollTo().performClick()
  ui.onNodeWithText("Pioche 24").assertExists()
 }
 @Test fun chat(){
  val actions=CopyOnWriteArrayList<String>()
  ui.setContent{MaterialTheme{LivePanel("test","test",fr){_,_,cmd,_,_->
   actions.add(cmd);listOf(LiveLine("1","Bonjour",false,false))
  }}}
  ui.waitUntil(8000){ui.onAllNodesWithText("Bonjour").fetchSemanticsNodes().isNotEmpty()}
  ui.onNodeWithText("Signaler").performClick()
  ui.waitUntil(5000){actions.contains("report")}
  ui.onNodeWithText("Message public").performTextInput("test")
  ui.onNodeWithText("Envoyer").performClick()
  ui.waitUntil(5000){actions.contains("post")}
  assertTrue(actions.contains("list"))
 }
}