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
}