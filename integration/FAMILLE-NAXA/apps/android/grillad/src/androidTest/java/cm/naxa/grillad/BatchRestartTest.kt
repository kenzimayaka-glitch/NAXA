package cm.naxa.grillad
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.json.JSONArray
import java.util.UUID
import org.junit.Test
import org.junit.Assert.*

class BatchRestartTest {
 private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
 private fun id() = UUID.randomUUID().toString()

 @Test fun twoScreensCannotDropOrDuplicateLines(){
  val a=GrilladUncertainJournal(context)
  val b=GrilladUncertainJournal(context)
  val user=id()
  val org=id()
  val site=id()
  val line="ac3a1412-cb40-47c8-8867-55755fc41f01"
  fun req(key:String)=JSONObject().put("event",id()).put("org",org).put("site",site).put("day","2026-12-25")
    .put("action","offline_batch").put("lines",JSONArray().put(JSONObject().put("event",key)))
  val first=req(line)
  a.appendDraft(user,first)
  b.appendDraft(user,JSONObject(first.toString()))
  assertEquals(1,b.count(user))
  assertTrue(runCatching{b.appendDraft(user,req(line.uppercase()))}.isFailure)
  assertTrue(runCatching{b.appendDraft(user,req(id()).put("site",id()))}.isFailure)
  val pool=java.util.concurrent.Executors.newFixedThreadPool(2)
  try{
   val writes=listOf(a,b).map{j->pool.submit{j.appendDraft(user,req(id()))}}
   writes.forEach{it.get()}
   assertEquals(3,a.count(user))
   assertNull(b.read(id()))
   assertEquals(first.getString("event"),b.read(user)!!.getString("event"))
   repeat(3){a.clear(user,b.read(user)!!.getString("event"))}
   assertEquals(0,b.count(user))
  }finally{pool.shutdownNow()}
 }
}
