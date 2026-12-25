package cm.naxa.collect
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.*
import org.junit.Assert.*
class BusinessDeviceTest{
 @get:Rule val compose=createEmptyComposeRule()
 @Test fun dashboardAndHistory(){
  val ctx=InstrumentationRegistry.getInstrumentation().targetContext
  val store=Vault(ctx).business()
  val event=propose(emptyList(),"a",0,listOf("C1","2026-12-20","À rappeler","Téléphone","2026-12-28"))
  val h=listOf(event)
  val log=h+listOf(propose(h,"a",1,listOf("5000","2026-12-29","Oui")))
  store.save(log)
  ActivityScenario.launch(MainActivity::class.java).use{
   compose.waitUntil(15000){compose.onAllNodesWithTag("openBusiness").fetchSemanticsNodes().isNotEmpty()}
   compose.onNodeWithTag("openBusiness").performScrollTo().performClick()
   compose.waitUntil(15000){compose.onAllNodesWithTag("createBusiness").fetchSemanticsNodes().isNotEmpty()}
   compose.onNodeWithTag("business").performScrollToIndex(3)
   compose.waitUntil(15000){compose.onAllNodesWithText(caption(event)).fetchSemanticsNodes().isNotEmpty()}
   compose.onNodeWithText(caption(event)).performClick()
   compose.waitUntil(15000){compose.onAllNodesWithTag("businessBalance").fetchSemanticsNodes().isNotEmpty()}
   compose.onNodeWithTag("businessBalance").assertTextEquals(balanceText(log))
  }
  assertEquals(log,Vault(ctx).business().read())
  store.erase()
 }
}