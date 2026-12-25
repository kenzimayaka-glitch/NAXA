package cm.naxa.finance

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.*
import org.junit.Assert.*

class PaperTouchTest {
 @get:Rule val ui=createEmptyComposeRule()

 @Test fun paperTouchRecoveryAndAccountIsolation(){
  val ins=InstrumentationRegistry.getInstrumentation()
  val cfg=JSONObject(ins.context.assets.open("fixture.json").bufferedReader().use{it.readText()})
  val scope="sync-"+cfg.getString("actor")+"-"+cfg.getString("site")+"-local"
  val vault=Vault(ins.targetContext,partition=scope).business()
  val guest=Vault(ins.targetContext).business()
  val initial=guest.read()
  vault.erase()
  vault.rejected().erase()
  vault.papers().erase()

  val remote=DraftSession.signIn("http://127.0.0.1:54321",cfg.getString("key"),cfg.getString("email"),cfg.getString("password"),cfg.getString("site"))
  remote.verifyAccess()
  val id=java.util.UUID.randomUUID().toString()
  var rows=emptyList<Line>()
  rows=rows+listOf(propose(rows,id,0,listOf("DV772","Client","1500","300","V1","2099-12-31")))
  rows=rows+listOf(propose(rows,id,1,listOf("FA772","2026-12-21","2027-01-31")))
  rows=rows+listOf(propose(rows,id,2,listOf("AV772","300","Retour")))
  rows=rows+listOf(propose(rows,id,3,listOf("PI772","1500","2026-12-22")))
  assertEquals(rows,vault.saveChecked(emptyList(),rows))
  
  ActivityScenario.launch(MainActivity::class.java).use{
   fun waitFor(text:String){
    ui.waitUntil(45000){
     ins.waitForIdleSync()
     ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }
   }
   fun press(text:String){ waitFor(text);ui.onNodeWithText(text).performScrollTo().performClick() }
   // Scroll to the known LazyColumn item on the UI thread and let layout
   // settle before querying the form and its buttons.
   fun find(tag:String,index:Int):SemanticsNodeInteraction{
    ui.waitForIdle()
    ui.onNodeWithTag("business").performScrollToIndex(index)
    ui.waitForIdle()
    // A summary and the submit button share one lazy item. When the
    // keyboard is visible the button can still be below the viewport.
    val target=ui.onNodeWithTag(tag)
    target.performScrollTo()
    ui.waitForIdle()
    return target.assertIsDisplayed()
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

   waitFor("Opérations relues sur le serveur · "+rows.size)
   ui.onNodeWithTag("business").performScrollToIndex(3)
   ui.waitForIdle()
   press(caption(rows.first()))
   ui.waitForIdle()
   fun node(tag:String):SemanticsNodeInteraction{
    ui.waitUntil(12000){ui.onAllNodesWithTag(tag).fetchSemanticsNodes().size==1}
    return ui.onNodeWithTag(tag)
   }
   fun open(){find("paperOpen",2).performClick();node("paperSave").assertIsNotEnabled()}
   fun fill(fields:List<String>){
    fields.forEachIndexed{i,s->node("paperField"+i).performScrollTo().performTextReplacement(s)}
   }
   open()
   fill(listOf("EX-772","PI772","1500","2026-12-23"))
   node("paperError").assertExists()
   node("paperSave").assertIsNotEnabled()
   node("paperClose").performClick()
   ui.waitForIdle()
   assertTrue(vault.papers().read().isEmpty())
   open()
   fill(listOf("EX-772","PI772","1500","2026-12-22"))
   node("paperPreview").assertTextContains("1500 XAF",substring=true)
   node("paperSave").assertIsEnabled().performTouchInput{click()}
   node("paperStored").assertTextContains("1500 XAF",substring=true)
   node("paperClose").performClick()
   ui.waitForIdle()
   val next=Vault(ins.targetContext,partition=scope).business().papers()
   val persisted=next.read()
   assertEquals(listOf("EX-772","PI772","1500","2026-12-22"),persisted.single().drop(5))
   assertTrue(guest.papers().read().isEmpty())
   assertTrue(Vault(ins.targetContext,partition=scope+"-other").business().papers().read().isEmpty())
   open()
   node("paperStored").assertTextContains("1500 XAF",substring=true)
   fill(listOf("EX-772","PI772","1500","2026-12-22"))
   node("paperError").assertExists()
   node("paperSave").assertIsNotEnabled()
   node("paperRetire").performScrollTo().performClick()
   node("paperRetireConfirm").performScrollTo().performClick()
   ui.waitUntil(12000){ui.onAllNodesWithTag("paperStored").fetchSemanticsNodes().isEmpty()}
   node("paperClose").performClick()
   ui.waitForIdle()
   assertTrue(next.read().single()[4].isNotEmpty())
   assertTrue(runCatching{next.saveChecked(persisted,emptyList())}.exceptionOrNull() is StaleJournal)
   assertEquals(rows,vault.read())
   assertEquals(rows.size,remote.syncBook(rows))
   assertEquals(initial,guest.read())
  }
  vault.papers().erase()
  vault.erase()
 }
}
