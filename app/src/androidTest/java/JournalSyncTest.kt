package cm.naxa.finance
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
  rows=rows+listOf(propose(rows,id,0,listOf("DEV1","Alpha","10000","1925","V1","2099-12-31")))
  rows=rows+listOf(propose(rows,id,1,listOf("FAC1","2026-12-25","2027-01-31")))
  rows=rows+listOf(propose(rows,id,2,listOf("AV1","1000","Retour")))
  rows=rows+listOf(propose(rows,id,3,listOf("REG1","2000","2026-12-26")))
  rows=rows+listOf(propose(rows,id,4,listOf("Quantité","Alice")))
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
  var existing=listOf(propose(emptyList(),there,0,listOf("Q-D01","Test","1000","0","V1","2099-12-31")))
  var candidate=listOf(propose(emptyList(),here,0,listOf("Q-D02","Autre","2000","0","V1","2099-12-31")))
  existing=existing+listOf(propose(existing,there,1,listOf("DUP-0901","2026-12-25","2027-01-31")))
  candidate=candidate+listOf(propose(candidate,here,1,listOf("DUP-0901","2026-12-25","2027-01-31")))
  val local=Vault(ins.targetContext,partition="sync-"+session.actor+"-"+session.site+"-correction").business()
  try{
   assertEquals(existing.size,other.syncBook(existing))
   local.save(candidate)
   assertEquals(setOf(here),session.syncIndependent(candidate).conflicts)
   val corrected=session.saveCorrection(local,candidate,here,"FD-0902")
   assertEquals(candidate.dropLast(1),corrected.dropLast(1))
   assertEquals(candidate.last(),local.rejected().read().single().take(candidate.last().size))
   assertEquals(candidate.size,session.syncBook(corrected))
   assertEquals(candidate.size,session.syncBook(corrected))
   assertEquals(existing.size,other.syncBook(existing))
   assertTrue(runCatching{session.saveCorrection(local,corrected,here,"FD-0902-2")}.isFailure)
   assertEquals(corrected,local.read())
   assertEquals(1,local.rejected().read().size)
  }finally{
   local.rejected().erase()
   local.erase()
  }
 }
}
