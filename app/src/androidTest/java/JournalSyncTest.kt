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
}