package cm.naxa.logistics

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.*
import org.junit.Assert.*

class AccountTest{
 @get:Rule val compose=createEmptyComposeRule()
 @Test fun loginDeliveryLogout(){
  val ins=InstrumentationRegistry.getInstrumentation()
  val ctx=ins.targetContext
  val cfg=JSONObject(ins.context.assets.open("fixture.json").bufferedReader().use{it.readText()})
  val actor=cfg.getString("actor")
  val site=cfg.getString("site")
  val guest=Vault(ctx)
  val before=guest.read()
  val data=Vault(ctx,partition="sync-$actor-$site-local")
  Outbox(ctx,actor,site).clear()
  data.save(revision(emptyList(),listOf("Douala","Yaoundé","Matin","Fret","10","Quai 2","Dépôt 3","Textile"),null,"T1"))
  ActivityScenario.launch(MainActivity::class.java).use{
   fun waitFor(text:String){compose.waitUntil(60000){compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()}}
   fun press(text:String){waitFor(text);compose.onNodeWithText(text).performScrollTo().performClick()}
   press("Connexion de recette")
   compose.waitUntil(10000){compose.onAllNodesWithTag("mail").fetchSemanticsNodes().isNotEmpty()}
   compose.onNodeWithTag("mail").performTextInput(cfg.getString("email"))
   compose.onNodeWithTag("pass").performTextInput(cfg.getString("password"))
   press("Se connecter")
   waitFor("Versions confirmées par le serveur")
   assertEquals(1,Outbox(ctx,actor,site).confirmed().size)
   press("Déconnexion")
   press("Effacer et quitter")
   waitFor("Connexion de recette")
   assertTrue(data.read().isEmpty())
   assertTrue(Outbox(ctx,actor,site).confirmed().isEmpty())
   assertEquals(before,guest.read())
  }
 }
}