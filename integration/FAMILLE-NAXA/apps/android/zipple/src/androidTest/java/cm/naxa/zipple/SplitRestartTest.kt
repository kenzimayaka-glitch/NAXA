package cm.naxa.zipple
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.json.JSONArray
import java.util.UUID
import org.junit.Test
import org.junit.Assert.*

class SplitRestartTest {
 private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
 private fun id() = UUID.randomUUID().toString()

 @Test fun oldAcknowledgmentCannotEraseAnotherPayment(){
  val a=SessionVault(context)
  val site=id()
  val other=id()
  val first=JSONObject().put("amount_xaf",1500).toString() to id()
  val next=JSONObject().put("amount_xaf",1300).toString() to id()
  a.savePendingSplit(site,first.first,first.second)
  val b=SessionVault(context)
  assertEquals(first,b.loadPendingSplit(site))
  b.savePendingSplit(site,first.first,first.second)
  assertTrue(runCatching{b.savePendingSplit(site,next.first,next.second)}.isFailure)
  b.savePendingSplit(other,next.first,next.second)
  a.clearPendingSplit(site,first)
  b.savePendingSplit(site,next.first,next.second)
  assertTrue(runCatching{a.clearPendingSplit(site,first)}.isFailure)
  assertEquals(next,a.loadPendingSplit(site))
  b.clearPendingSplit(site,next)
  assertNull(b.loadPendingSplit(site))
  assertEquals(next,b.loadPendingSplit(other))
  a.clearPendingSplit(other,next)
 }
}
