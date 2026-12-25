package cm.naxa.tv
import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.*

@Composable fun Alerts(token:String,t:(String,String,String)->String){
 val ctx=LocalContext.current
 val manager=ctx.getSystemService(NotificationManager::class.java)
 val prefs=ctx.getSharedPreferences("display",0)
 var enabled by remember{mutableStateOf(prefs.getBoolean("alerts",false)&&manager.areNotificationsEnabled())}
 val ask=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){enabled=it}
 val lang=t("fr","en","ar")
 val label=t("Mises à jour","Updates","تحديثات")
 TextButton(onClick={
  if(enabled){enabled=false;manager.cancel(204)}
  else if(Build.VERSION.SDK_INT>=33)ask.launch(android.Manifest.permission.POST_NOTIFICATIONS)
  else enabled=manager.areNotificationsEnabled()
 }){Text(if(enabled)t("Désactiver les alertes","Disable alerts","إيقاف التنبيهات") else t("Activer les alertes","Enable alerts","تشغيل التنبيهات"))}
 LaunchedEffect(enabled,lang,token){
  prefs.edit().putBoolean("alerts",enabled).apply()
  configureReleaseJob(ctx,enabled,lang)
  if(!enabled)return@LaunchedEffect
  while(true){
   val result=withContext(Dispatchers.IO){runCatching{latest(token,lang)}}
   if(prefs.getBoolean("alerts",false)&&Vault(ctx).restore()==token)
    result.onSuccess{publishRelease(ctx,it,lang)}
   delay(900000)
  }
 }
}
fun configureReleaseJob(ctx:Context,enabled:Boolean,lang:String){
 val scheduler=ctx.getSystemService(android.app.job.JobScheduler::class.java)
 if(!enabled){scheduler.cancel(204);ctx.getSystemService(NotificationManager::class.java).cancel(204);return}
 val extras=android.os.PersistableBundle().apply{putString("locale",lang)}
 val job=android.app.job.JobInfo.Builder(204,android.content.ComponentName(ctx,ReleaseJob::class.java))
  .setExtras(extras).setRequiredNetworkType(android.app.job.JobInfo.NETWORK_TYPE_ANY)
  .setPersisted(true).setPeriodic(60*60*1000L).build()
 scheduler.schedule(job)
}
class ReleaseJob:android.app.job.JobService(){
 private var task:Job?=null
 override fun onStartJob(params:android.app.job.JobParameters):Boolean{
  val lang=params.extras.getString("locale")?:"fr"
  task=CoroutineScope(Dispatchers.Main).launch{
   try{
    val vault=Vault(this@ReleaseJob)
    val token=vault.restore()
    fun active()=token.isNotBlank()&&getSharedPreferences("display",0).getBoolean("alerts",false)&&vault.restore()==token
    if(!active()){getSystemService(NotificationManager::class.java).cancel(204);return@launch}
    val release=withContext(Dispatchers.IO){latest(token,lang)}
    if(active())publishRelease(this@ReleaseJob,release,lang)
   }catch(e:CancellationException){throw e}
   catch(_:Exception){ /* Retry on the next scheduled check. */ }
   finally{if(isActive)jobFinished(params,false)}
  }
  return true
 }
 override fun onStopJob(params:android.app.job.JobParameters):Boolean{task?.cancel();return false}
}
@Synchronized fun publishRelease(ctx:Context,release:Release?,lang:String){
 val manager=ctx.getSystemService(NotificationManager::class.java)
 val prefs=ctx.getSharedPreferences("display",0)
 if(release==null||release.code<=BuildConfig.VERSION_CODE||!prefs.getBoolean("alerts",false)){
  manager.cancel(204);return
 }
 val t:TranslateTV={fr,en,ar->when(lang){"ar"->ar;"en"->en;else->fr}}
 manager.createNotificationChannel(NotificationChannel("release",t("Mises à jour","Updates","تحديثات"),NotificationManager.IMPORTANCE_DEFAULT))
    if(prefs.getInt("seen",0)<release.code && manager.areNotificationsEnabled()){
     val open=PendingIntent.getActivity(ctx,204,Intent(ctx,MainActivity::class.java).setAction("cm.naxa.tv.RELEASE").addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
     val body=release.notes.joinToString("\n")
     val notification=Notification.Builder(ctx,"release").setSmallIcon(android.R.drawable.stat_sys_download_done)
      .setContentTitle("NAXA TV "+release.name+" · "+release.size+t(" octets"," bytes"," بايت"))
      .setContentText(body).setStyle(Notification.BigTextStyle().bigText(body)).setContentIntent(open)
      .addAction(Notification.Action.Builder(null as android.graphics.drawable.Icon?,t("Télécharger","Download","تنزيل"),open).build())
      .addAction(Notification.Action.Builder(null as android.graphics.drawable.Icon?,t("Plus tard","Later","لاحقاً"),PendingIntent.getBroadcast(ctx,205,Intent(ctx,Later::class.java),PendingIntent.FLAG_IMMUTABLE)).build())
      .setAutoCancel(true).build()
     runCatching{manager.notify(204,notification)}.onSuccess{prefs.edit().putInt("seen",release.code).apply()}
    }
}
class Later:android.content.BroadcastReceiver(){
 override fun onReceive(context:Context,intent:Intent){context.getSystemService(NotificationManager::class.java).cancel(204)}
}