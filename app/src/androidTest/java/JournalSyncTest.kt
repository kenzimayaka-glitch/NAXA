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
}