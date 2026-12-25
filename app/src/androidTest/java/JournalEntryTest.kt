package cm.naxa.logistics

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
   find("saveBusiness",2+catalogue[0].names.size).assertIsNotEnabled()
   enter(0,"Bafoussam")
   enter(1,"Douala")
   enter(2,"2099-08-12")
   enter(3,"12:00")
   enter(4,"BUS-892")
   enter(5,"4")
   enter(6,"4000")
   submit(1)
   find("operation1",4).performClick()
   find("seat1",3).performClick()
   enter(1,"G-892")
   find("businessField2",5).assertTextContains("1")
   submit(2)
   find("detailSummary",3).assertTextContains("Sièges · 1",substring=true)
   find("detailSummary",3).assertTextContains("4000 XAF simulés",substring=true)
   assertEquals(listOf("Bafoussam","Douala","2099-08-12","12:00","BUS-892","4","4000"),vault.read().first().drop(3))
   assertEquals(listOf("1","G-892","1"),vault.read().last().drop(3))
   assertEquals(initial,guest.read())
  }
  vault.erase()
 }
}
