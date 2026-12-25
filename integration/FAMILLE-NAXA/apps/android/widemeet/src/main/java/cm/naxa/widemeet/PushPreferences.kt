package cm.naxa.widemeet
import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import cm.naxa.widemeet.auth.AuthGateway
import cm.naxa.widemeet.auth.Session
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

private const val Channel="widemeet-notices"
private fun prefs(context:Context)=context.getSharedPreferences("wm-push-consent",Context.MODE_PRIVATE)
private fun scopeKey(s:Session)=s.memberId+":"+s.activeWorkspaceId
private fun permission(context:Context)=Build.VERSION.SDK_INT<33||ContextCompat.checkSelfPermission(context,Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED
private fun configured()=BuildConfig.WIDEMEET_PUSH_ENABLED&&BuildConfig.WM_FIREBASE_PROJECT_ID=="naxameet"&&BuildConfig.WM_FIREBASE_SENDER_ID=="404923635551"&&BuildConfig.WM_FIREBASE_APP_ID=="1:404923635551:android:6d8d1bc318ef1c72ab88ea"&&BuildConfig.WM_FIREBASE_API_KEY.isNotBlank()
private fun channel(context:Context){context.getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(Channel,"WideMeet",NotificationManager.IMPORTANCE_DEFAULT))}
internal fun messaging(context:Context):FirebaseMessaging{
 require(configured())
 val app=FirebaseApp.getApps(context).firstOrNull{it.name==FirebaseApp.DEFAULT_APP_NAME}?:FirebaseApp.initializeApp(context,FirebaseOptions.Builder().setApiKey(BuildConfig.WM_FIREBASE_API_KEY).setApplicationId(BuildConfig.WM_FIREBASE_APP_ID).setProjectId(BuildConfig.WM_FIREBASE_PROJECT_ID).setGcmSenderId(BuildConfig.WM_FIREBASE_SENDER_ID).build())
 require(app.options.projectId==BuildConfig.WM_FIREBASE_PROJECT_ID&&app.options.applicationId==BuildConfig.WM_FIREBASE_APP_ID)
 channel(context);return FirebaseMessaging.getInstance()
}
private fun transientTokenFailure(error: Exception): Boolean {
    val seen = java.util.Collections.newSetFromMap(java.util.IdentityHashMap<Throwable, Boolean>())
    var cause: Throwable? = error
    var transient = false
    while (cause != null && seen.add(cause)) {
        when (cause) {
            is CancellationException, is IllegalStateException, is IllegalArgumentException,
            is SecurityException, is Error -> return false
            is TimeoutException, is java.net.SocketTimeoutException -> transient = true
        }
        when (cause.message?.trim()) {
            "AUTHENTICATION_FAILED", "SERVICE_NOT_AVAILABLE", "INTERNAL_SERVER_ERROR" -> transient = true
            "BAD_CONFIG", "API_KEY_INVALID", "INVALID_SENDER", "INVALID_PARAMETERS",
            "TOO_MANY_REGISTRATIONS", "MISSING_INSTANCEID_SERVICE" -> return false
        }
        cause = cause.cause
    }
    return transient
}

internal suspend fun acquireWideMeetToken(context: Context): String {
    val app = context.applicationContext
    repeat(3) { attempt ->
        currentCoroutineContext().ensureActive()
        require(permission(app) && configured())
        try {
            val token = runInterruptible(Dispatchers.IO) {
                Tasks.await(messaging(app).token, 60, TimeUnit.SECONDS)
            }
            currentCoroutineContext().ensureActive()
            require(permission(app) && token.isNotBlank())
            return token
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            if (attempt == 2 || !transientTokenFailure(e)) throw e
            require(permission(app))
            delay(20_000L * (attempt + 1))
        }
    }
    error("FCM registration exhausted")
}

// A local opt-out must survive a network failure, including an old server status.
internal fun disableLocalPush(context:Context, consentKey:String) {
    prefs(context).edit().putBoolean(consentKey, false).putBoolean("device-enabled", false).apply()
    val manager=context.getSystemService(NotificationManager::class.java)
    manager.activeNotifications.filter { it.notification.channelId == Channel }.forEach {
        manager.cancel(it.tag, it.id)
    }
}

@Composable fun PushPreferences(english:Boolean,gateway:AuthGateway,session:Session){
 key(session.accessToken,scopeKey(session)) {
  PushConsentPanel(english,gateway,session)
 }
}

@Composable private fun PushConsentPanel(english:Boolean,gateway:AuthGateway,session:Session){
 fun tr(fr:String,en:String)=if(english)en else fr
 val context=LocalContext.current.applicationContext;val scope=rememberCoroutineScope();val store=prefs(context);val k=scopeKey(session)
  var enabled by remember(k){mutableStateOf(false)}
  var error by remember { mutableStateOf(false) }
  var registration by remember { mutableStateOf<Job?>(null) }
  var revoking by remember { mutableStateOf(false) }
  var asking by remember { mutableStateOf(false) }
  var revision by remember { mutableIntStateOf(0) }

  fun revoke(deleteToken: Boolean) {
      if (revoking) return
      revision++
      revoking = true
      asking = false
      enabled = false
      error = false
      disableLocalPush(context, k)
      val previous = registration
      registration = null
      previous?.cancel()
      scope.launch {
          try {
              // A register POST already in flight must finish before the revoke POST.
              previous?.join()
              require(gateway.push(session, "revoke").optBoolean("revoked"))
              if (deleteToken) {
                  if (configured()) runInterruptible(Dispatchers.IO) {
                      Tasks.await(messaging(context).deleteToken(), 15, TimeUnit.SECONDS)
                  }
              }
          } catch (e: CancellationException) {
              throw e
          } catch (_: Exception) {
              error = true
          } finally {
              revoking = false
          }
      }
  }

  fun register() {
      if (registration != null || revoking || asking) return
      revision++
      val request = revision
      error = false
      val job = scope.launch(start = CoroutineStart.LAZY) {
          try {
              val token = acquireWideMeetToken(context)
              if (request != revision) return@launch
              require(permission(context))
              // Only the SDK call is retried. Send the returned token to the gateway once.
              require(gateway.push(session, "register", token).optBoolean("enabled"))
              currentCoroutineContext().ensureActive()
              if (request != revision) return@launch
              if (!permission(context)) {
                  revoke(false)
                  return@launch
              }
              store.edit().putBoolean(k, true).putBoolean("device-enabled", true).apply()
              enabled = true
          } catch (e: CancellationException) {
              throw e
          } catch (_: Exception) {
              if (request == revision) {
                  enabled = false
                  error = true
              }
          } finally {
              if (request == revision) registration = null
          }
      }
      registration = job
      job.start()
  }

  val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (asking) {
          asking = false
          if (granted) register() else error = true
      }
  }
  DisposableEffect(session.accessToken) {
      onDispose { registration?.cancel() }
  }
  LaunchedEffect(session.accessToken) {
      val start = revision
      try {
          val status = gateway.push(session, "status").optBoolean("enabled")
          if (start == revision && registration == null && !revoking) {
              enabled = status && store.getBoolean(k, false) &&
                  store.getBoolean("device-enabled",false) && permission(context)
          }
      } catch (e: CancellationException) {
          throw e
      } catch (_: Exception) {
          if (start == revision) error = true
      }
      if (start != revision) delay(60_000)
      while (true) {
          if (registration == null && !revoking && !asking && store.getBoolean(k, false)) {
              if (permission(context) && configured()) {
                  register()
                  registration?.join()
              } else revoke(false)
          }
          delay(60_000)
      }
  }
  Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){
  Text(tr("Notifications push","Push notifications"),style=MaterialTheme.typography.titleMedium)
  Text(if(enabled)tr("Activées pour cette session","Enabled for this session")else tr("Désactivées","Disabled"))
  if(!configured())Text(tr("Les notifications sont momentanément indisponibles.","Notifications are temporarily unavailable."))
  if(error)Text(tr("Activation ou révocation non confirmée.","Activation or revocation unconfirmed."),color=MaterialTheme.colorScheme.error)
  Button(enabled = !asking && !revoking && registration == null && configured() && !enabled, onClick = {
      if (permission(context)) register() else {
          asking = true
          ask.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
  }){Text(tr("Activer","Enable"))}
  TextButton(enabled = !revoking, onClick = { revoke(true) }){Text(tr("Désactiver","Disable"))}
 }}
}
class WideMeetMessagingService:FirebaseMessagingService(){
 override fun onMessageReceived(message:RemoteMessage){
  if(!configured()||!permission(this)||!prefs(this).getBoolean("device-enabled",false)||message.data["app_id"]!="WIDEMEET")return
  val id=message.data["notification_id"]?:return
  if(!canonicalNoticeId(id))return
  channel(this);val intent=PendingIntent.getActivity(this,0,noticeTapIntent(this,id),PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE)
  val n=Notification.Builder(this,Channel).setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("WideMeet").setContentText("Nouvelle notification / New notification").setContentIntent(intent).setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE).build()
  val manager=getSystemService(NotificationManager::class.java)
  if (!permission(this) || !prefs(this).getBoolean("device-enabled",false)) return
  try {
   manager.notify(id,1,n)
   if (!prefs(this).getBoolean("device-enabled",false)) manager.cancel(id,1)
  } catch (_: SecurityException) {
   // System notification permission was withdrawn while handling the message.
  }
 }
}

internal fun noticeTapAllowed(context:Context,actor:Session):Boolean =
 configured() && BuildConfig.WIDEMEET_NOTICES_ENABLED && permission(context) &&
 prefs(context).getBoolean("device-enabled",false) && prefs(context).getBoolean(scopeKey(actor),false)
