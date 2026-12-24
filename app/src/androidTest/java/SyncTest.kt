package cm.naxa.logistics

import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class SyncTest{
 @Test fun signInReplayAndRead(){
  val instrumentation=InstrumentationRegistry.getInstrumentation()
  val cfg=JSONObject(instrumentation.context.assets.open("fixture.json").bufferedReader().use{it.readText()})
  fun login(site:String)=DraftSession.signIn("http://127.0.0.1:54321",cfg.getString("key"),cfg.getString("email"),cfg.getString("password"),site)
  val site=cfg.getString("site")
  val source=listOf("Douala","Yaoundé","Matin","Fret","10","Quai 2","Dépôt 3","Textile")
  val vault=Vault(instrumentation.targetContext)
  val rows=revision(emptyList(),source,null,"T1")
  vault.save(rows)
  val first=pending(vault.read()).single()
  val denied=runCatching{login(UUID.randomUUID().toString()).submit(first)}.exceptionOrNull()
  assertEquals(403,(denied as RemoteFailure).status)
  val session=login(site)
  assertEquals(cfg.getString("actor"),session.actor)
  val original=session.submit(first)
  val resumed=login(site)
  val retry=pending(Vault(instrumentation.targetContext).read()).single()
  assertEquals(original,resumed.submit(retry))
  val revised=revision(rows,source.toMutableList().apply{set(0,"Révision 2")},first.doc,"T2")
  vault.save(revised)
  val second=pending(vault.read()).last()
  val ack=resumed.submit(second)
  assertEquals(2,ack.revision)
  assertNotEquals(original.event,ack.event)
  assertEquals(original.doc,ack.doc)
 }
}