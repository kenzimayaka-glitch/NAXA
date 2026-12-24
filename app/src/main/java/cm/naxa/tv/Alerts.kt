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
  if(!enabled)return@LaunchedEffect
  manager.createNotificationChannel(NotificationChannel("release",label,NotificationManager.IMPORTANCE_DEFAULT))
  while(true){
   val r=withContext(Dispatchers.IO){runCatching{latest(token,lang)}}
   if(r.isSuccess && r.getOrNull()==null)manager.cancel(204)
   r.getOrNull()?.let{release->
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
   delay(900000)
  }
 }
}
class Later:android.content.BroadcastReceiver(){
 override fun onReceive(context:Context,intent:Intent){context.getSystemService(NotificationManager::class.java).cancel(204)}
}