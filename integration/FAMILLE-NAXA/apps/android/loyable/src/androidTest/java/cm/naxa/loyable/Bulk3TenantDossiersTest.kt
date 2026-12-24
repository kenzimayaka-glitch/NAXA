package cm.naxa.loyable

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.URL
import java.security.cert.Certificate
import java.util.concurrent.atomic.AtomicInteger
import javax.net.ssl.HttpsURLConnection
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class Bulk3TenantDossiersTest {
 @get:Rule val rule=createComposeRule()
 @Test fun denialClearsVisibleLeaseAndReadbackRestoresAuthorizedData(){
  val calls=AtomicInteger()
  val target=InstrumentationRegistry.getInstrumentation().targetContext
  val api=LoyableAuth(target,"https://fixture.invalid/auth","fixture",{ url ->
   object:HttpsURLConnection(url){
    val out=ByteArrayOutputStream()
    val call=calls.incrementAndGet()
    override fun connect()=Unit
    override fun disconnect()=Unit
    override fun usingProxy()=false
    override fun getCipherSuite()="fixture"
    override fun getLocalCertificates():Array<Certificate>?=null
    override fun getServerCertificates():Array<Certificate>?=null
    override fun getOutputStream()=out
    override fun getResponseCode():Int{
     val request=JSONObject(out.toString("UTF-8"))
     assertEquals("property_workspace",request.getString("action"))
     assertEquals("n5_dossiers",request.getString("operation"))
     return if(call==2)403 else 200
    }
    override fun getInputStream()=ByteArrayInputStream("""{"ok":true,"data":{"rows":[{"lease_id":"qa-lease","landlord":"QA bailleur","unit":"QA lot","starts_on":"2026-01-01","ends_on":"2027-01-01"}]}}""".toByteArray())
   }
  })
  val s=NativeSession("qa-member","qa-org","tenant",System.currentTimeMillis()+600000,"fixture-token",null,"qa-device",false,true,true,true)
  rule.setContent{MaterialTheme{Column{TenantDossiers(api,s,"fr",showSummary=false)}}}
  val lease="n5-lease-qa-lease"
  rule.waitUntil(15000){rule.onAllNodesWithTag(lease).fetchSemanticsNodes().size==1}
  rule.onNodeWithTag("n5-refresh").performClick()
  rule.waitUntil(15000){calls.get()==2&&rule.onAllNodesWithTag(lease).fetchSemanticsNodes().isEmpty()}
  rule.onNodeWithTag("n5-send").assertDoesNotExist()
  rule.waitUntil(15000){rule.onAllNodes(hasTestTag("n5-refresh") and isEnabled()).fetchSemanticsNodes().size==1}
  rule.onNodeWithTag("n5-refresh").performClick()
  rule.waitUntil(15000){rule.onAllNodesWithTag(lease).fetchSemanticsNodes().size==1}
  assertEquals(3,calls.get())
 }
}
