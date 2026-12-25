package cm.naxa.collect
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
  rows=rows+listOf(propose(rows,id,0,listOf("C1","2026-12-20","À rappeler","Téléphone","2026-12-28")))
  rows=rows+listOf(propose(rows,id,1,listOf("5000","2026-12-29","Oui")))
  rows=rows+listOf(propose(rows,id,2,listOf("Disponibilité","Reporter","Superviseur")))
  rows=rows+listOf(propose(rows,id,3,listOf("2026-12-30","Indisponible")))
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
  var existing=listOf(propose(emptyList(),there,0,listOf("C901","2026-12-20","À rappeler","SMS","2026-12-29")))
  var candidate=listOf(propose(emptyList(),here,0,listOf("C901","2026-12-20","À rappeler","SMS","2026-12-29")))
  val local=Vault(ins.targetContext,partition="sync-"+session.actor+"-"+session.site+"-correction").business()
  try{
   assertEquals(existing.size,other.syncBook(existing))
   local.save(candidate)
   assertEquals(setOf(here),session.syncIndependent(candidate).conflicts)
   val corrected=session.saveCorrection(local,candidate,here,"C-ACCESS-42")
   assertEquals(candidate.dropLast(1),corrected.dropLast(1))
   assertEquals(candidate.last(),local.rejected().read().single().take(candidate.last().size))
   assertEquals(candidate.size,session.syncBook(corrected))
   assertEquals(candidate.size,session.syncBook(corrected))
   assertEquals(existing.size,other.syncBook(existing))
   assertTrue(runCatching{session.saveCorrection(local,corrected,here,"C-ACCESS-42-2")}.isFailure)
   assertEquals(corrected,local.read())
   assertEquals(1,local.rejected().read().size)
  }finally{
   local.rejected().erase()
   local.erase()
  }
 }
}
