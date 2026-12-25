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
}