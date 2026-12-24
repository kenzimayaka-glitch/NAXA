package cm.naxa.logistics
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import org.junit.Rule
import org.junit.Assert.*
class RecoveryTest{
 @get:Rule val compose=createEmptyComposeRule()
 @Test fun encryptedRecovery(){
  val ctx=InstrumentationRegistry.getInstrumentation().targetContext
  val v=listOf("Douala","Yaoundé","Matin","Fret","10","Quai 2","Dépôt 3","Textile")
  val vault=Vault(ctx)
  vault.save(listOf(v.take(5)))
  val old=Vault(ctx).read()
  assertEquals(v.take(5),old.single().take(5))
  val rows=revision(old,v,old.single()[labels.size],"T1")
  vault.save(rows)
  ActivityScenario.launch(MainActivity::class.java).use{it.recreate()}
  assertEquals(rows,Vault(ctx).read())
 }

 @Test fun linkedRecovery(){
  val ctx=InstrumentationRegistry.getInstrumentation().targetContext
  val rows=revision(emptyList(),listOf("Douala","Yaoundé","Matin","Fret","10","Quai 2","Dépôt 3","Textile"),null,"T1")
  val first=attach(rows,rows.first(),listOf("Centre","Grille V2","1000","50","200","0","2099-01-02"),emptyList())
  Vault(ctx).save(rows)
  Vault(ctx).related().save(first)
  val more=nextAttach(rows,rows.first(),listOf("2099-01-05","09:00","11:00","Portail ouest","Appeler avant arrivée"),emptyList())
  Vault(ctx).extraLedger().save(more)
  ActivityScenario.launch(MainActivity::class.java).use{it.recreate()}
  assertEquals(more,Vault(ctx).extraLedger().read())
  assertEquals(first,Vault(ctx).related().read())
  assertEquals(rows,Vault(ctx).read())
 }

 @Test fun filterFromHome(){
  val ctx=InstrumentationRegistry.getInstrumentation().targetContext
  val rows=revision(emptyList(),listOf("Douala","Yaoundé","Matin","Fret","10","Quai 2","Dépôt 3","Textile"),null,"T1")
  Vault(ctx).save(rows)
  ActivityScenario.launch(MainActivity::class.java).use{
   compose.waitUntil(15000){compose.onAllNodesWithText(screenTitle).fetchSemanticsNodes().isNotEmpty()}
   compose.onNodeWithText(screenTitle).performClick()
   compose.waitUntil(15000){compose.onAllNodesWithTag("query0").fetchSemanticsNodes().isNotEmpty()}
   compose.onNodeWithTag("query0").performTextInput("introuvable")
   compose.onNodeWithTag("results").performScrollToNode(hasTestTag("summary"))
   compose.onNodeWithTag("summary").assertTextEquals("Aucun résultat")
   compose.onNodeWithTag("results").performScrollToIndex(0)
   compose.onNodeWithTag("query0").performTextClearance()
   compose.onNodeWithTag("results").performScrollToNode(hasTestTag("summary"))
   compose.onNodeWithTag("summary").assertTextEquals(report(rows))
  }
 }

 @Test fun queueFromHome(){
  val ctx=InstrumentationRegistry.getInstrumentation().targetContext
  Vault(ctx).save(revision(emptyList(),listOf("Douala","Yaoundé","Matin","Fret","10","Quai 2","Dépôt 3","Textile"),null,"T1"))
  ActivityScenario.launch(MainActivity::class.java).use{
   compose.waitUntil(15000){compose.onAllNodesWithText("File hors ligne").fetchSemanticsNodes().isNotEmpty()}
   compose.onNodeWithText("File hors ligne").performClick()
   compose.waitUntil(15000){compose.onAllNodesWithTag("versions").fetchSemanticsNodes().isNotEmpty()}
   compose.onNodeWithTag("versions").assertTextEquals("Versions locales · 1")
   compose.onNodeWithText("Voir la version").performScrollTo().performClick()
   compose.waitUntil(15000){compose.onAllNodesWithText("Ouvrir le dossier").fetchSemanticsNodes().isNotEmpty()}
   compose.onNodeWithText("Ouvrir le dossier").performScrollTo().performClick()
   compose.waitUntil(15000){compose.onAllNodesWithText("Brouillon").fetchSemanticsNodes().isNotEmpty()}
  }
 }
}