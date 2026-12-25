package cm.naxa.logistics
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Test
import org.junit.Assert.*
import java.util.UUID

class JournalSyncTest{
 @Test fun sendAndVerifyJournal(){
  val ins=InstrumentationRegistry.getInstrumentation()
  val cfg=JSONObject(ins.context.assets.open("fixture.json").bufferedReader().use{it.readText()})
  val session=DraftSession.signIn("http://127.0.0.1:54321",cfg.getString("key"),cfg.getString("email"),cfg.getString("password"),cfg.getString("site"))
  session.verifyAccess()
  val id=UUID.randomUUID().toString()
  var rows:Journal=emptyList()
  rows=rows+listOf(propose(rows,id,0,listOf("Douala","Yaoundé","2099-05-01","08:30","BUS1","24","5000")))
  rows=rows+listOf(propose(rows,id,1,listOf("1,2","GR1","2")))
  rows=rows+listOf(propose(rows,id,2,listOf("GR1","Report")))
  rows=rows+listOf(propose(rows,id,3,listOf("Indisponible")))
  assertEquals(2,session.syncBook(rows.take(2)))
  val inventory=session.seats(id)
  assertEquals(setOf("1","2"),inventory.busy)
  assertEquals(2,inventory.own.size)
  assertEquals(3,session.syncBook(rows.take(3)))
  assertTrue(session.seats(id).busy.isEmpty())
  assertEquals(rows.size,session.syncBook(rows))
  assertEquals(rows.size,session.syncBook(rows))
  val modified=rows.first().toMutableList().apply{set(3,"Autre")}
  val failure=runCatching{session.syncBook(listOf(modified))}.exceptionOrNull()
  assertTrue(failure is RemoteFailure)
 }

 @Test fun replayAfterVerifiedCorrection(){
  val ins=InstrumentationRegistry.getInstrumentation()
  val cfg=JSONObject(ins.context.assets.open("fixture.json").bufferedReader().use{it.readText()})
  val session=DraftSession.signIn("http://127.0.0.1:54321",cfg.getString("key"),cfg.getString("email"),cfg.getString("password"),cfg.getString("site"))
  val peer=cfg.getJSONObject("peer")
  val other=DraftSession.signIn("http://127.0.0.1:54321",cfg.getString("key"),peer.getString("email"),peer.getString("password"),cfg.getString("site"))
  other.verifyAccess()
  assertNotEquals(session.actor,other.actor)
  val here=UUID.randomUUID().toString()
  val there=UUID.randomUUID().toString()
  var existing=listOf(propose(emptyList(),there,0,listOf("Douala","Limbé","2099-05-01","08:30","BUS901","24","5000")))
  var candidate=listOf(propose(emptyList(),here,0,listOf("Douala","Limbé","2099-05-01","08:30","BUS901","24","5000")))
  existing=existing+listOf(propose(existing,there,1,listOf("1","Counter-A","1")))
  candidate=candidate+listOf(propose(candidate,here,1,listOf("1","Counter-B","1")))
  val local=Vault(ins.targetContext,partition="sync-"+session.actor+"-"+session.site+"-correction").business()
  try{
   assertEquals(existing.size,other.syncBook(existing))
   local.save(candidate)
   assertEquals(setOf(here),session.syncIndependent(candidate).conflicts)
   val corrected=session.saveCorrection(local,candidate,here,"2")
   assertEquals(candidate.dropLast(1),corrected.dropLast(1))
   assertEquals(candidate.last(),local.rejected().read().single().take(candidate.last().size))
   assertEquals(candidate.size,session.syncBook(corrected))
   assertEquals(candidate.size,session.syncBook(corrected))
   assertEquals(existing.size,other.syncBook(existing))
   assertTrue(runCatching{session.saveCorrection(local,corrected,here,"3")}.isFailure)
   assertEquals(setOf("1","2"),session.seats(here).busy)
   assertEquals(1,session.seats(here).own.size)
   assertEquals(1,other.seats(there).own.size)
   assertEquals(corrected,local.read())
   assertEquals(1,local.rejected().read().size)
  }finally{
   local.rejected().erase()
   local.erase()
  }
 }
}
