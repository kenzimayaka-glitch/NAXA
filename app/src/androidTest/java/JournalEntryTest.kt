package cm.naxa.collect

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.*
import org.junit.Assert.*

// Exercise user entry, not injected ledger rows. The authenticated app
// must POST, verify the exact acknowledgement and read the full book back.
class JournalEntryTest {
 @get:Rule val ui=createEmptyComposeRule()

 @Test fun enterAndVerifyFromAuthenticatedClient(){
  val ins=InstrumentationRegistry.getInstrumentation()
  val cfg=JSONObject(ins.context.assets.open("fixture.json").bufferedReader().use{it.readText()})
  val scope="sync-"+cfg.getString("actor")+"-"+cfg.getString("site")+"-local"
  val vault=Vault(ins.targetContext,partition=scope).business()
  val guest=Vault(ins.targetContext).business()
  val initial=guest.read()
  vault.erase()
  ActivityScenario.launch(MainActivity::class.java).use{
   fun waitFor(text:String){
    ui.waitUntil(45000){ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()}
   }
   fun press(text:String){ waitFor(text);ui.onNodeWithText(text).performScrollTo().performClick() }
   fun find(tag:String):SemanticsNodeInteraction{
    ui.onNodeWithTag("business").performScrollToNode(hasTestTag(tag))
    return ui.onNodeWithTag(tag).performScrollTo()
   }
   fun enter(position:Int,content:String){find("businessField"+position).performTextReplacement(content)}
   fun submit(n:Int){
    find("saveBusiness").assertIsEnabled().performClick()
    waitFor("Opérations relues sur le serveur · "+n)
    assertEquals(n,vault.read().size)
   }
   press("Connexion de recette")
   ui.waitUntil(10000){ui.onAllNodesWithTag("mail").fetchSemanticsNodes().isNotEmpty()}
   ui.onNodeWithTag("mail").performTextInput(cfg.getString("email"))
   ui.onNodeWithTag("pass").performTextInput(cfg.getString("password"))
   press("Se connecter")
   waitFor("Déconnexion")
   ui.waitUntil(15000){ui.onAllNodesWithTag("openBusiness").fetchSemanticsNodes().size==1}
   ui.onNodeWithTag("openBusiness").performScrollTo().performClick()
   ui.waitUntil(15000){ui.onAllNodesWithTag("createBusiness").fetchSemanticsNodes().isNotEmpty()}
   find("createBusiness").performClick()
   find("saveBusiness").assertIsNotEnabled()
   enter(0,"CX-892")
   enter(1,"2026-12-21")
   enter(2,"Visite")
   find("choice3SMS").performClick()
   enter(4,"2026-12-28")
   submit(1)
   find("operation1").performClick()
   enter(0,"8500")
   enter(1,"2026-12-29")
   find("choice2Oui").performClick()
   submit(2)
   find("detailSummary").assertTextContains("Rappel demandé par SMS",substring=true)
   find("detailSummary").assertTextContains("8500 XAF promis",substring=true)
   assertEquals(listOf("CX-892","2026-12-21","Visite","SMS","2026-12-28"),vault.read().first().drop(3))
   assertEquals(listOf("8500","2026-12-29","Oui"),vault.read().last().drop(3))
   assertEquals(initial,guest.read())
  }
  vault.erase()
 }
}
