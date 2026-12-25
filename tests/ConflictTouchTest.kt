package cm.naxa.logistics

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.*
import org.junit.Assert.*

class ConflictTouchTest {
 @get:Rule val ui=createEmptyComposeRule()

 @Test fun correctAfterInterruptionAndVerifyFromServer(){
  val ins=InstrumentationRegistry.getInstrumentation()
  val cfg=JSONObject(ins.context.assets.open("fixture.json").bufferedReader().use{it.readText()})
  val scope="sync-"+cfg.getString("actor")+"-"+cfg.getString("site")+"-local"
  val vault=Vault(ins.targetContext,partition=scope).business()
  val guest=Vault(ins.targetContext).business()
  val initial=guest.read()
  vault.erase()
  vault.rejected().erase()
  val peer=cfg.getJSONObject("peer")
  val other=DraftSession.signIn("http://127.0.0.1:54321",cfg.getString("key"),peer.getString("email"),peer.getString("password"),cfg.getString("site"))
  other.verifyAccess()
  assertNotEquals(other.actor,cfg.getString("actor"))
  val there=java.util.UUID.randomUUID().toString()
  var existing=listOf(propose(emptyList(),there,0,listOf("Douala","Limbé","2099-05-01","08:30","BUS901","24","5000")))
  existing=existing+listOf(propose(existing,there,1,listOf("1","Counter-A","1")))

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
   var hasTrip=false
   fun enter(position:Int,content:String){find("businessField"+position,(if(hasTrip)3 else 2)+position).performTextReplacement(content)}
   fun submit(n:Int){
    find("saveBusiness",(if(hasTrip)3 else 2)+catalogue[n-1].names.size).assertIsEnabled().performClick()
    ui.waitUntil(15000){runCatching{vault.read().size==n}.getOrDefault(false)}
    ui.waitForIdle()
    waitFor("Opérations relues sur le serveur · "+n)
    assertEquals(n,vault.read().size)
    hasTrip=true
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
   find("createBusiness",1).performClick()
   enter(0,"Douala")
   enter(1,"Limbé")
   enter(2,"2099-05-01")
   enter(3,"08:30")
   enter(4,"BUS901")
   enter(5,"24")
   enter(6,"5000")
   submit(1)
   find("operation1",4).performClick()
   find("seat1",3).performClick()
   enter(1,"Counter-B")
   find("businessField2",5).assertTextContains("1")
   // The other agent wins after this form was filled, before pressing save.
   assertEquals(existing.size,other.syncBook(existing))
   find("saveBusiness",6).assertIsEnabled().performClick()
   waitFor("Conflits · 1 dossier(s) à vérifier · 0 opérations relues dans les autres dossiers")
   val before=vault.read()
   assertEquals(2,before.size)
   assertEquals(listOf("1","Counter-B","1"),before.last().drop(3))
   val doc=before.last()[1]
   val pos=correctionField(before.last())!!+3
   val previous=before.last()[pos]
   fun correctionButton()=find("correctRejected",4)
   fun waitForTag(tag:String){
    ui.waitUntil(15000){ui.onAllNodesWithTag(tag).fetchSemanticsNodes().size==1}
   }
   fun confirm(){
    correctionButton().assertIsEnabled().performTouchInput{click()}
    waitForTag("confirmCorrection")
    ui.onNodeWithTag("confirmCorrection").assertIsEnabled().performTouchInput{click()}
   }
   correctionButton().assertIsNotEnabled()
   find("correctField",4).performTextReplacement(previous)
   correctionButton().assertIsNotEnabled()
   find("correctField",4).performTextReplacement("2")
   correctionButton().assertIsEnabled().performTouchInput{click()}
   waitForTag("cancelCorrection")
   ui.onNodeWithTag("cancelCorrection").performTouchInput{click()}
   ui.waitForIdle()
   assertEquals(before,vault.read())
   val interrupt=java.net.URL("http://127.0.0.1:54321/fixture/interrupt").openConnection() as java.net.HttpURLConnection
   try{
    interrupt.requestMethod="POST"
    interrupt.setRequestProperty("apikey",cfg.getString("key"))
    interrupt.connectTimeout=5000
    interrupt.readTimeout=5000
    assertEquals(200,interrupt.responseCode)
   }finally{interrupt.disconnect()}
   confirm()
   waitForTag("correctionWarning")
   assertEquals(before,vault.read())
   assertTrue(vault.rejected().read().isEmpty())
   find("correctField",4).assertTextContains("2")
   confirm()
   waitFor("Opérations relues sur le serveur · 2")
   val after=vault.read()
   assertEquals(before.size,after.size)
   assertEquals(before.dropLast(1),after.dropLast(1))
   assertEquals(doc,after.last()[1])
   assertEquals("2",after.last()[pos])
   for(i in before.last().indices)if(i!=2 && i!=pos)assertEquals(before.last()[i],after.last()[i])
   assertEquals(before.last(),vault.rejected().read().single().take(before.last().size))
   val back=DraftSession.signIn("http://127.0.0.1:54321",cfg.getString("key"),cfg.getString("email"),cfg.getString("password"),cfg.getString("site"))
   assertEquals(after.size,back.syncBook(after))
   assertEquals(existing.size,other.syncBook(existing))
   assertEquals(setOf("1","2"),back.seats(doc).busy)
   assertEquals(1,back.seats(doc).own.size)
   assertEquals(1,other.seats(there).own.size)
   assertEquals(after,vault.read())
   assertEquals(initial,guest.read())
  }
  vault.rejected().erase()
  vault.erase()
 }
}
