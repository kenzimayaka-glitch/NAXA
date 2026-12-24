package cm.naxa.tv
import android.app.*
import android.content.*
import android.os.Build
import androidx.work.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import org.json.*

private val clockFormat=DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(ZoneId.of("Africa/Douala"))
data class Slot(val id:String,val title:String,val start:Long,val end:Long,val recordable:Boolean){
 fun label()=clockFormat.format(Instant.ofEpochMilli(start))+" · "+title
}
data class Plan(val id:String,val kind:String,val title:String,val start:Long,val end:Long,val state:String,val replay:String){
 val key get()=id+kind
 fun due(at:Long)=kind=="reminder" && state=="scheduled" && at>=start-300000L && at<end
}
fun agenda(token:String):List<Plan>{
 val items=JSONArray(Api.request("/rest/v1/tv_agenda?select=event,kind,title,starts_at,ends_at,status,replay&order=starts_at",token=token))
 return List(items.length()){with(items.getJSONObject(it)){
  Plan(getString("event"),getString("kind"),getString("title"),Instant.parse(getString("starts_at")).toEpochMilli(),Instant.parse(getString("ends_at")).toEpochMilli(),getString("status"),optString("replay",""))
 }}
}
fun changePlan(token:String,id:String,kind:String,remove:Boolean):List<Plan>{
 val event=java.util.UUID.fromString(id)
 require(kind=="reminder"||kind=="record")
 if(remove)Api.request("/rest/v1/tv_agenda?event=eq.$event&kind=eq.$kind",token=token,delete=true)
 else Api.request("/rest/v1/tv_agenda",JSONObject().put("event",id).put("kind",kind),token)
 return agenda(token)
}
fun scheduleAlerts(ctx:Context,plans:List<Plan>,enabled:Boolean){
 val work=WorkManager.getInstance(ctx)
 val prefs=ctx.getSharedPreferences("alert-work",0)
 val wanted=if(enabled)plans.filter{it.kind=="reminder" && it.state=="scheduled" && it.end>System.currentTimeMillis()}.associate{it.id to it.start} else emptyMap()
 val edit=prefs.edit()
 for((id,at) in prefs.all)if(wanted[id]!=at){
  work.cancelUniqueWork("tv-"+id)
  ctx.getSystemService(NotificationManager::class.java).cancel(id,25)
  edit.remove(id)
 }
 for((id,start) in wanted)if(prefs.getLong(id,0)!=start){
  val request=OneTimeWorkRequestBuilder<AgendaWorker>()
   .setInputData(workDataOf("event" to id,"start" to start))
   .setInitialDelay((start-300000L-System.currentTimeMillis()).coerceAtLeast(0),TimeUnit.MILLISECONDS)
   .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
  work.enqueueUniqueWork("tv-"+id,ExistingWorkPolicy.REPLACE,request)
  edit.putLong(id,start)
 }
 edit.apply()
}
class AgendaWorker(ctx:Context,params:WorkerParameters):CoroutineWorker(ctx,params){
 override suspend fun doWork():Result{
  val ctx=applicationContext
  val prefs=ctx.getSharedPreferences("display",0)
  val token=Vault(ctx).restore()
  if(token.isBlank() || !prefs.getBoolean("alerts",false))return Result.success()
  val id=inputData.getString("event")?:return Result.failure()
  return try{
   val p=agenda(token).firstOrNull{it.id==id && it.due(System.currentTimeMillis()) && it.start==inputData.getLong("start",0)}
   val manager=ctx.getSystemService(NotificationManager::class.java)
   if(p!=null && Vault(ctx).restore()==token && manager.areNotificationsEnabled() && prefs.getBoolean("alerts",false)){
    val label=listOf("Rappel","Reminder","تذكير")[prefs.getInt("lang",0)]
    manager.createNotificationChannel(NotificationChannel("agenda",label,NotificationManager.IMPORTANCE_DEFAULT))
    val launch=PendingIntent.getActivity(ctx,25,Intent(ctx,MainActivity::class.java).setAction("cm.naxa.tv.RELEASE").addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE)
    manager.notify(id,25,Notification.Builder(ctx,"agenda").setSmallIcon(android.R.drawable.ic_dialog_info)
     .setVisibility(Notification.VISIBILITY_PRIVATE).setContentTitle(label+" · "+clockFormat.format(Instant.ofEpochMilli(p.start)))
     .setContentText(p.title).setAutoCancel(true).setContentIntent(launch).build())
   }
   Result.success()
  }catch(e:java.io.IOException){if(runAttemptCount<4)Result.retry() else Result.failure()}
  catch(e:Exception){Result.failure()}
 }
}