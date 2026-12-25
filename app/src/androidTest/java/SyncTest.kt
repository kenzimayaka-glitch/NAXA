package cm.naxa.btp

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
  val source=listOf("Alpha","B","Coulage","4","8","2026-12-24","Pluie","Est")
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

 @Test fun linkedReplay(){
  val ins=InstrumentationRegistry.getInstrumentation()
  val cfg=JSONObject(ins.context.assets.open("fixture.json").bufferedReader().use{it.readText()})
  val session=DraftSession.signIn("http://127.0.0.1:54321",cfg.getString("key"),cfg.getString("email"),cfg.getString("password"),cfg.getString("site"))
  val rows=revision(emptyList(),listOf("Alpha","B","Coulage","4","8","2026-12-24","Pluie","Est"),null,"T1")
  val vault=Vault(ins.targetContext)
  vault.save(rows)
  val links=mutableListOf<Pair<String,List<String>>>()
  vault.related().save(attach(rows,rows.single(),listOf("A1","m²","100","35,5"),emptyList()))
  links.add("P033" to vault.related().read().single())
  vault.extraLedger().save(nextAttach(rows,rows.single(),listOf("Ciment","Sac","5","4000","25000","Dalle"),emptyList()))
  links.add("P036" to vault.extraLedger().read().single())
  val parent=pending(vault.read()).single()
  var tries=0
  val count=retryTransient({}){
   val result=session.flush(parent,links)
   if(++tries==1)throw java.io.IOException("Réponse perdue après écriture")
   result
  }
  assertEquals(2,tries)
  assertEquals(links.size,count)
  val bad=links.first().second.toMutableList().apply{set(5,"modifié")}
  val failure=runCatching{session.flush(parent,listOf(links.first().first to bad))}.exceptionOrNull()
  assertTrue(failure is RemoteFailure)
 }
}