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

 @Test fun linkedReplay(){
  val ins=InstrumentationRegistry.getInstrumentation()
  val cfg=JSONObject(ins.context.assets.open("fixture.json").bufferedReader().use{it.readText()})
  val session=DraftSession.signIn("http://127.0.0.1:54321",cfg.getString("key"),cfg.getString("email"),cfg.getString("password"),cfg.getString("site"))
  val rows=revision(emptyList(),listOf("Douala","Yaoundé","Matin","Fret","10","Quai 2","Dépôt 3","Textile"),null,"T1")
  val vault=Vault(ins.targetContext)
  vault.save(rows)
  val links=mutableListOf<Pair<String,List<String>>>()
  vault.related().save(attach(rows,rows.single(),listOf("Centre","Grille V2","1000","50","200","0","2099-01-02"),emptyList()))
  links.add("P007" to vault.related().read().single())
  vault.extraLedger().save(nextAttach(rows,rows.single(),listOf("2099-01-05","09:00","11:00","Portail ouest","Appeler avant arrivée"),emptyList()))
  links.add("P012" to vault.extraLedger().read().single())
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

 @Test fun backgroundDelivery(){
  val ins=InstrumentationRegistry.getInstrumentation()
  val cfg=JSONObject(ins.context.assets.open("fixture.json").bufferedReader().use{it.readText()})
  val session=DraftSession.signIn("http://127.0.0.1:54321",cfg.getString("key"),cfg.getString("email"),cfg.getString("password"),cfg.getString("site"))
  val rows=revision(emptyList(),listOf("Douala","Yaoundé","Matin","Fret","10","Quai 2","Dépôt 3","Textile"),null,"T1")
  val vault=Vault(ins.targetContext)
  vault.save(rows)
  val links=mutableListOf<Pair<String,List<String>>>()
  vault.related().save(attach(rows,rows.single(),listOf("Centre","Grille V2","1000","50","200","0","2099-01-02"),emptyList()))
  links.add("P007" to vault.related().read().single())
  vault.extraLedger().save(nextAttach(rows,rows.single(),listOf("2099-01-05","09:00","11:00","Portail ouest","Appeler avant arrivée"),emptyList()))
  links.add("P012" to vault.extraLedger().read().single())

  val ctx=ins.targetContext
  val queue=Outbox(ctx,session.actor,session.site)
  val manager=androidx.work.WorkManager.getInstance(ctx)
  fun awaitResult(id:UUID):Int{
   repeat(240){
    val status=manager.getWorkInfoById(id).get()!!
    if(status.state.isFinished){
     assertEquals(androidx.work.WorkInfo.State.SUCCEEDED,status.state)
     return status.outputData.getInt("sent",-1)
    }
    Thread.sleep(250)
   }
   error("WorkManager timeout")
  }
  assertEquals(1,awaitResult(queue.stage(session,rows,links)))
  val reopened=Outbox(ctx,session.actor,session.site)
  assertEquals(pending(rows).single().id,reopened.confirmed().single().first())
  assertEquals(0,awaitResult(reopened.schedule()))
  val other=Outbox(ctx,session.actor,UUID.randomUUID().toString())
  assertTrue(other.confirmed().isEmpty())
  assertTrue(runCatching{other.stage(session,rows,links)}.isFailure)
  assertTrue(Outbox(ctx,UUID.randomUUID().toString(),session.site).confirmed().isEmpty())
  val next=revision(rows,rows.single().take(labels.size).toMutableList().apply{set(0,"Nouvelle version")},rows.single()[labels.size],"T2")
  assertEquals(1,awaitResult(reopened.stage(session,next,links)))
  assertEquals(2,reopened.confirmed().size)
  reopened.clear()
  assertTrue(queue.confirmed().isEmpty())
 }
}