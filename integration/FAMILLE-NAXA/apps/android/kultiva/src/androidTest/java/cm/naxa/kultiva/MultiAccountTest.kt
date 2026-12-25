package cm.naxa.kultiva

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject
import org.junit.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MultiAccountTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val app get() = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as FieldApplication
    private val origin = "http://127.0.0.1:17863"
    private fun call(action: String, token: String?=null): String {
        val c = URL("$origin/__ci/$action").openConnection() as HttpURLConnection
        try {
            c.requestMethod = "POST"
            c.instanceFollowRedirects = false
            c.useCaches = false
            c.readTimeout = 10000
            c.connectTimeout = 6000
            if (token!=null) c.setRequestProperty("Authorization", "Bearer "+token)
            Assert.assertEquals(200,c.responseCode)
            return JSONObject(c.inputStream.bufferedReader().use { it.readText() }).optString("access")
        } finally { c.disconnect() }
    }
    private fun label(n: Int)="Field "+n
    private fun uuid(n:Int)="80000000-0000-4000-8000-"+n.toString().padStart(12,'0')
    private fun connect(token:String,n:Int,wrongSite:Boolean=false)=ui.runOnIdle {
        val site=if(wrongSite)3-n else n
        app.connect(FinanceScope(uuid(10*site+1),uuid(10*n+2)),uuid(10*n+3),
            System.currentTimeMillis()+120000,origin) { token }
    }
    private fun refresh() {
        ui.onNodeWithTag("field-scroll").performScrollToNode(hasTestTag("field-refresh"))
        ui.onNodeWithTag("field-refresh").performClick()
    }
    private fun read(token: String, n: Int) {
        connect(token,n)
        ui.waitUntil(20000) { ui.onAllNodesWithText(label(n)).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText(label(n)).assertIsDisplayed()
        ui.onNodeWithText(label(3-n)).assertDoesNotExist()
        ui.onNodeWithText("NEVER-DISPLAY").assertDoesNotExist()
    }
    private fun closed() {
        ui.waitUntil(20000) { app.account.value == null }
        ui.onNodeWithText(label(1)).assertDoesNotExist()
        ui.onNodeWithText(label(2)).assertDoesNotExist()
    }
    @After fun close() { ui.runOnIdle { app.disconnect() } }

    @Test fun isolatedAccountsRejectTenantSwapDowngradeAndSessionReplay() {
        val a=call("open/1")
        val b=call("open/2")
        Assert.assertTrue(a.isNotEmpty() && b.isNotEmpty() && a!=b)
        read(a,1)
        read(b,2)
        connect(a,2)
        closed()
        connect(b,1)
        closed()
        connect(a,1,true)
        closed()
        read(a,1)
        call("downgrade",a)
        refresh()
        closed()
        read(b,2)
        call("logout",b)
        refresh()
        closed()
        connect(b,2)
        closed()
    }
}
