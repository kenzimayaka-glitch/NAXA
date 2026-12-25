package cm.naxa.logistics

import android.content.Context
import androidx.work.*
import java.util.UUID
import java.util.concurrent.TimeUnit
import org.json.JSONArray

class Outbox(private val context:Context,actor:String,site:String){
 private val owner=UUID.fromString(actor).toString()
 private val location=UUID.fromString(site).toString()
 private val scope="sync-$owner-$location"
 private val receipts=Vault(context,partition=scope+"-acks")
 private val credentials=Vault(context,partition=scope+"-auth")
 private val drafts=Vault(context,partition=scope+"-rows")
 private val children=Vault(context,partition=scope+"-links")
 private val manager=WorkManager.getInstance(context)
 companion object{private val lock=Any()}
 fun stage(session:DraftSession,rows:List<List<String>>,links:List<Pair<String,List<String>>>):UUID{
  require(session.actor==owner && session.site==location)
  val items=pending(rows)
  require(items.isNotEmpty() && items.all{it.ready})
  require(links.all{pair->items.any{linkKey(it.row)==pair.second.take(2)}})
  synchronized(lock){
   val old=drafts.read()
   require(rows.containsAll(old))
   val mapped=links.map{listOf(it.first)+it.second}
   require(mapped.containsAll(children.read()))
   credentials.save(listOf(session.snapshot()))
   drafts.save(rows)
   children.save(mapped)
  }
  return schedule()
 }
 fun schedule():UUID{
  val task=OneTimeWorkRequestBuilder<DeliveryWorker>()
   .setInputData(workDataOf("owner" to owner,"site" to location))
   .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
   .setBackoffCriteria(BackoffPolicy.EXPONENTIAL,15,TimeUnit.SECONDS).build()
  manager.enqueueUniqueWork(scope,ExistingWorkPolicy.APPEND_OR_REPLACE,task)
  return task.id
 }
 fun confirmed()=synchronized(lock){receipts.read()}
 fun forgetSession()=synchronized(lock){credentials.erase()}
 fun clear(){
  manager.cancelUniqueWork(scope)
  synchronized(lock){listOf(credentials,drafts,children,receipts).forEach{it.erase()}}
 }
 fun deliver():Int{
  val state=synchronized(lock){
   val snapshot=credentials.read().single()
   Triple(snapshot,drafts.read(),children.read())
  }
  val session=DraftSession.resume(state.first)
  check(session.actor==owner && session.site==location)
  var sent=0
  for(item in pending(state.second)){
   val links=state.third.filter{it[1]==item.doc && it[2]==item.revision.toString()}.map{it.first() to it.drop(1)}
   val stamp=listOf(item.id,JSONArray(item.row).toString(),JSONArray(links.map{listOf(it.first)+it.second}).toString())
   if(confirmed().any{it.take(3)==stamp})continue
   check(synchronized(lock){credentials.read().singleOrNull()==state.first})
   val ack=session.deliverVerified(item,links)
   synchronized(lock){
    check(credentials.read().singleOrNull()==state.first)
    val updated=receipts.read().filterNot{it.first()==item.id}+listOf(stamp+ack.receivedAt)
    receipts.save(updated)
    check(receipts.read()==updated)
   }
   sent++
  }
  return sent
 }
}

class DeliveryWorker(ctx:Context,params:WorkerParameters):Worker(ctx,params){
 override fun doWork():Result{
  val queue=Outbox(applicationContext,inputData.getString("owner")?:return Result.failure(),inputData.getString("site")?:return Result.failure())
  return try{
   Result.success(workDataOf("sent" to queue.deliver()))
  }catch(e:Exception){
   val temporary=e is java.io.IOException || e is RemoteFailure && e.status in listOf(502,503,504)
   if(e is RemoteFailure && e.status in listOf(401,403))queue.forgetSession()
   if(temporary && runAttemptCount<2)Result.retry() else Result.failure()
  }
 }
}