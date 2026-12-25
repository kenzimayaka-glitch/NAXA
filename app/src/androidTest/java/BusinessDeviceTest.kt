package cm.naxa.finance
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
  val event=propose(emptyList(),"a",0,listOf("DEV1","Alpha","10000","1925","V1","2099-12-31"))
  val h=listOf(event)
  val log=h+listOf(propose(h,"a",1,listOf("FAC1","2026-12-25","2027-01-31")))
  store.save(log)
  ActivityScenario.launch(MainActivity::class.java).use{
   compose.waitUntil(15000){compose.onAllNodesWithTag("openBusiness").fetchSemanticsNodes().isNotEmpty()}
   compose.onNodeWithTag("openBusiness").performScrollTo().performClick()
   compose.waitUntil(15000){compose.onAllNodesWithTag("createBusiness").fetchSemanticsNodes().isNotEmpty()}
   compose.onNodeWithTag("business").performScrollToNode(hasText(caption(event)))
   compose.onNodeWithText(caption(event)).performClick()
   compose.waitUntil(15000){compose.onAllNodesWithTag("businessBalance").fetchSemanticsNodes().isNotEmpty()}
   compose.onNodeWithTag("businessBalance").assertTextEquals(balanceText(log))
  }
  assertEquals(log,Vault(ctx).business().read())
  store.erase()
 }
}