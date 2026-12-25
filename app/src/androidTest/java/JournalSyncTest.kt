package cm.naxa.btp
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
  rows=rows+listOf(propose(rows,id,0,listOf("Est","Ciment","Sacs","20","BR1","8")))
  rows=rows+listOf(propose(rows,id,1,listOf("14","BS1","Dalle")))
  rows=rows+listOf(propose(rows,id,2,listOf("2","Ouest","BT1")))
  rows=rows+listOf(propose(rows,id,3,listOf("3","INV1")))
  rows=rows+listOf(propose(rows,id,4,listOf("BT1","PR1")))
  rows=rows+listOf(propose(rows,id,5,listOf("4","BR2")))
  assertEquals(rows.size,session.syncBook(rows))
  assertEquals(rows.size,session.syncBook(rows))
  val west=UUID.randomUUID().toString()
  rows=rows+listOf(propose(rows,west,0,listOf("Ouest","Ciment","Sacs","0","BR3","0")))
  rows=rows+listOf(propose(rows,west,1,listOf("2","BS2","Chape")))
  assertEquals(rows.size,session.syncBook(rows))
  assertEquals(rows.size,session.syncBook(rows))
  assertTrue(balanceText(inventory(rows).history.getValue(west)).startsWith("0 Sacs"))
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
  var existing=listOf(propose(emptyList(),there,0,listOf("Ouest2","Sable","kg","7","GR-C1","1")))
  var candidate=listOf(propose(emptyList(),here,0,listOf("Centre2","Sable","kg","9","GR-C2","1")))
  existing=existing+listOf(propose(existing,there,5,listOf("10","BR-C90")))
  candidate=candidate+listOf(propose(candidate,here,5,listOf("20","BR-C90")))
  val local=Vault(ins.targetContext,partition="sync-"+session.actor+"-"+session.site+"-correction").business()
  try{
   assertEquals(existing.size,other.syncBook(existing))
   local.save(candidate)
   assertEquals(setOf(here),session.syncIndependent(candidate).conflicts)
   val corrected=session.saveCorrection(local,candidate,here,"BR-C91")
   assertEquals(candidate.dropLast(1),corrected.dropLast(1))
   assertEquals(candidate.last(),local.rejected().read().single().take(candidate.last().size))
   assertEquals(candidate.size,session.syncBook(corrected))
   assertEquals(candidate.size,session.syncBook(corrected))
   assertEquals(existing.size,other.syncBook(existing))
   assertTrue(runCatching{session.saveCorrection(local,corrected,here,"BR-C91-2")}.isFailure)
   assertEquals(corrected,local.read())
   assertEquals(1,local.rejected().read().size)
  }finally{
   local.rejected().erase()
   local.erase()
  }
 }
}
