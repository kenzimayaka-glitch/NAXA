package cm.naxa.bootik
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.json.JSONArray
import java.util.UUID
import org.junit.Test
import org.junit.Assert.*

class OfflineReceiptBindingTest {
 private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
 private fun id() = UUID.randomUUID().toString()

 private val key=id()
 private val stamp="e".repeat(32)
 private val session=BootikSession("fixture","member","org","manager",listOf(BootikSite("a","A"),BootikSite("b","B")),Long.MAX_VALUE,scopeStamp=stamp)
 private fun draft(reverse:Boolean=false,qty:Int=2):BootikScopedEvent{
  val l=JSONObject()
  if(reverse)l.put("qty",qty).put("item","a") else l.put("item","a").put("qty",qty)
  val payload=JSONObject().put("receipt_id",key).put("lines",JSONArray().put(l))
  val body=JSONObject().put("_bootik_action","purchase-receive").put("scopeStamp",stamp).put("payload",payload)
  return BootikScopedEvent(key,"org","member","a",1L,body.toString())
 }
 @Test fun interruptedReceiptKeepsItsIdentityAcrossSerialization(){
  val fp=BootikBusinessDraft.fingerprint(draft())
  assertEquals(fp,BootikBusinessDraft.fingerprint(draft(true)))
  assertNotEquals(fp,BootikBusinessDraft.fingerprint(draft(true,1)))
 }
 @Test fun receiptAndActorAndSiteMustAllMatch(){
  val reply=JSONObject().put("app_id","BOOTIK").put("organization_id","org").put("member_id","member").put("site_id","a")
   .put("action","purchase-receive").put("state","acknowledged").put("result",JSONObject().put("receipt_id",key))
  fun verify(s:BootikSession=session,site:String="a")=BootikBusinessDraft.receipt(draft(),s,site,reply)
  assertEquals("acknowledged",verify())
  for(s in listOf(session.copy(member="other"),session.copy(organization="other"),session.copy(scopeStamp="x"),session.copy(expiresAt=0L)))
   assertTrue(runCatching{verify(s)}.isFailure)
  reply.put("site_id","b")
  assertTrue(runCatching{verify(site="b")}.isFailure)
  reply.put("site_id","a").getJSONObject("result").put("receipt_id",id())
  assertTrue(runCatching{verify()}.isFailure)
 }
}
