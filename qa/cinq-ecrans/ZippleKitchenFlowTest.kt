package cm.naxa.zipple

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.URL
import java.net.URLStreamHandler
import java.security.cert.Certificate
import javax.net.ssl.HttpsURLConnection
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList

/** Only this instrumentation process receives in-memory, non-networked responses. */
class ZippleKitchenFlowTest {
    @get:Rule val ui = createComposeRule()
    private val siteA = "00000000-0000-4000-8000-000000000001"
    private val siteB = "00000000-0000-4000-8000-000000000002"
    private val item = "00000000-0000-4000-8000-000000000021"
    private val order = "00000000-0000-4000-8000-000000000022"
    private val changes = CopyOnWriteArrayList<String>()
    @Volatile private var canServe = false
    @Volatile private var state = "received"

    @Synchronized private fun response(action:String, body:JSONObject):ByteArray {
        check(body.getString("app_id") == "ZIPPLE")
        val site = body.getString("site_id")
        check(site == siteA || site == siteB)
        val value:Any = when(action) {
            "station_snapshot" -> {
                val lines = JSONArray()
                if (site == siteA && state != "served") {
                    lines.put(JSONObject().put("order_id",order).put("item_id",item)
                        .put("state",state).put("status",state).put("number",42)
                        .put("name","Brochettes").put("qty",2).put("post","snack")
                        .put("handoff_allowed",canServe)
                        .put("instructions",JSONArray().put(JSONObject().put("qty",1)
                            .put("note","Sans piment"))))
                }
                JSONObject().put("lines",lines)
            }
            "line_advance" -> {
                check(site == siteA && body.getString("order_id") == order && body.getString("item_id") == item)
                val next = body.getString("next")
                check(next == when(state) {
                    "received" -> "preparing"
                    "preparing" -> "ready"
                    "ready" -> { check(canServe); "served" }
                    else -> error("Duplicate write")
                })
                changes += next
                state = next
                next
            }
            else -> error("Unexpected RPC")
        }
        return JSONObject().put("data",value).toString().toByteArray()
    }

    private inner class Fixture(target: URL): HttpsURLConnection(target) {
        private val posted = ByteArrayOutputStream()
        private val reply by lazy {
            check(requestMethod == "POST")
            response(url.path.removePrefix("/zipple-business/"), JSONObject(posted.toString("UTF-8")))
        }
        override fun connect() = Unit
        override fun disconnect() = Unit
        override fun usingProxy() = false
        override fun getOutputStream() = posted
        override fun getInputStream() = ByteArrayInputStream(reply)
        override fun getResponseCode() = 200
        override fun getCipherSuite() = "in-memory"
        override fun getLocalCertificates(): Array<Certificate>? = null
        override fun getServerCertificates(): Array<Certificate> = emptyArray()
    }

    private fun await(label:String) {
        try { ui.waitUntil(15_000L) { ui.onAllNodesWithText(label).fetchSemanticsNodes().size == 1 } }
        catch (e: Throwable) { throw AssertionError("Missing: $label; state=$state; transitions=$changes; tree=" + ui.onRoot().printToString().take(2500),e) }
    }

    private fun click(label:String) {
        await(label)
        ui.onNodeWithText(label).performScrollTo().assertIsEnabled().performClick()
    }

    @Test fun prepareAtCounterSwitchSiteThenAuthorizeHandoff() {
        // One isolated instance per 'am instrument'. Nothing is registered in the application.
        URL.setURLStreamHandlerFactory { protocol ->
            if (protocol != "https") null else object: URLStreamHandler() {
                override fun openConnection(target: URL): HttpsURLConnection {
                    check(target.host == "127.0.0.1" && target.port == 4198)
                    return Fixture(target)
                }
            }
        }
        val site = mutableStateOf(siteA)
        val api = ZippleBusiness("https://127.0.0.1:4198/zipple-business", debug=true)
        val session = Session("fixture", "kitchen", "org", "Isolated", "staff",
            listOf(Site(siteA,"A"),Site(siteB,"B")),System.currentTimeMillis()+300_000)
        ui.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ZippleNativeStations(api,session,site.value,false,JSONObject().put("space","snack_bar"))
                }
            }
        }
        await("1 × Sans piment")
        click("Démarrer la préparation")
        click("Marquer comme prêt")
        val denied = "Prête — remise par le personnel de salle"
        val serve = "Confirmer la remise"
        val empty = "Aucune préparation correspondante."
        await(denied)
        ui.onNodeWithText(serve).assertDoesNotExist()
        assertEquals(listOf("preparing","ready"),changes.toList())

        ui.runOnIdle { site.value = siteB }
        await(empty)
        ui.onNodeWithText(denied).assertDoesNotExist()
        ui.onNodeWithText("1 × Sans piment").assertDoesNotExist()
        ui.runOnIdle { site.value = siteA }
        await(denied)
        canServe = true
        click("Actualiser les postes")
        click(serve)
        await(empty)
        ui.onNodeWithText("Opération non confirmée").assertDoesNotExist()
        assertEquals(listOf("preparing","ready","served"),changes.toList())
    }
}
