package cm.naxa.finance

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.*
import org.junit.Assert.*

class ReviewTouchTest {
 @get:Rule val ui=createEmptyComposeRule()

 @Test fun staleScreenCannotOverwriteAnotherSave(){
  val ctx=InstrumentationRegistry.getInstrumentation().targetContext
  val partition="sync-race-"+java.util.UUID.randomUUID()
  fun handle()=Vault(ctx,partition=partition).business()
  val first=handle()
  val second=handle()
  val pool=java.util.concurrent.Executors.newFixedThreadPool(2)
  try{
   val original=first.read()
   val gate=java.util.concurrent.CyclicBarrier(2)
   val candidates=listOf(listOf(listOf("a")),listOf(listOf("b")))
   val writers=listOf(first,second).mapIndexed{i,file->
    pool.submit<Boolean>{
     gate.await(10,java.util.concurrent.TimeUnit.SECONDS)
     try{ file.saveChecked(original,candidates[i]);true }catch(e:StaleJournal){false}
    }
   }
   val winner=writers.map{it.get(15,java.util.concurrent.TimeUnit.SECONDS)}
   assertEquals(1,winner.count{it})
   val committed=candidates[winner.indexOf(true)]
   assertEquals(committed,handle().read())
   var archived=false
   assertTrue(runCatching{second.saveChecked(original,emptyList()){archived=true}}.exceptionOrNull() is StaleJournal)
   assertFalse(archived)
   assertEquals(committed,handle().read())
   val resumed=committed+listOf(listOf("next"))
   assertEquals(resumed,second.saveChecked(committed,resumed))
   assertEquals(resumed,first.read())
  }finally{pool.shutdownNow();first.erase()}
 }

 @Test fun interruptedReviewKeepsRemoteJournalIntact(){
  val ins=InstrumentationRegistry.getInstrumentation()
  val cfg=JSONObject(ins.context.assets.open("fixture.json").bufferedReader().use{it.readText()})
  val scope="sync-"+cfg.getString("actor")+"-"+cfg.getString("site")+"-local"
  val vault=Vault(ins.targetContext,partition=scope).business()
  val guest=Vault(ins.targetContext).business()
  val initial=guest.read()
  vault.erase()
  vault.rejected().erase()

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
   fun openReview(){find("openReview",2).performClick()}
   fun enter(i:Int,v:String){node("reviewField"+i).performScrollTo().performTextReplacement(v)}
   openReview()
   enter(0,"PI772 | 1501")
   node("reviewError").assertExists()
   enter(0,"PI772 | 1500\nPı772 | 1500")
   node("reviewError").assertTextContains("Règlement absent ou ambigu en ligne 2",substring=true)
   node("closeReview").performTouchInput{click()}
   ui.waitForIdle()
   assertEquals(rows,vault.read())
   openReview()
   node("reviewField0").assertTextContains("")
   enter(0,"pi772 | 1500")
   node("reviewResult").performScrollTo().assertIsDisplayed().assertTextContains("Reste à justifier · 0 XAF",substring=true)
   node("closeReview").performClick()
   ui.waitForIdle()
   assertEquals(rows,vault.read())
   assertEquals(rows.size,remote.syncBook(rows))
   assertEquals(initial,guest.read())
  }
  
  vault.erase()
 }
}
