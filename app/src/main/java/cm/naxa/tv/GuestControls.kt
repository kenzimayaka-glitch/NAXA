package cm.naxa.tv

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.*

@Composable fun StageConsent(t:TranslateTV,busy:Boolean,accept:(StageAction)->Unit){
 Text(t("Aucun appareil ne démarre à l’acceptation.","Accepting does not start your devices.","لا يبدأ تشغيل الأجهزة عند القبول"))
 TextButton(enabled=!busy,onClick={accept(StageAction.ACCEPT_AUDIO)}){
  Text(t("Accepter l’invitation audio","Accept audio invitation","قبول الدعوة الصوتية"))
 }
 TextButton(enabled=!busy,onClick={accept(StageAction.ACCEPT_VIDEO)}){
  Text(t("Accepter avec vidéo","Accept with video","قبول مع الفيديو"))
 }
}

@Composable fun GuestControls(token:String,room:String,video:Boolean,t:TranslateTV,slot:MutableState<String?>){
 key(token,room,video){
  val app=LocalContext.current
  val owner=LocalLifecycleOwner.current
  val scope=rememberCoroutineScope()
  var pending by remember{mutableStateOf(false)}
  var denied by remember{mutableStateOf(false)}
  var onAir by remember{mutableStateOf(false)}
  var connection by remember{mutableStateOf<StageConnection?>(null)}
  var job by remember{mutableStateOf<Job?>(null)}
  val required=if(video)arrayOf(Manifest.permission.RECORD_AUDIO,Manifest.permission.CAMERA) else arrayOf(Manifest.permission.RECORD_AUDIO)
  fun allowed()=required.all{app.checkSelfPermission(it)==PackageManager.PERMISSION_GRANTED}
  fun stop(){
   pending=false
   if(slot.value==room)slot.value=null
   connection?.close()
   connection=null
   job?.cancel()
   job=null
   onAir=false
  }
  fun start(){
   if(!pending||slot.value!=room)return
   if(!allowed()||!owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)){
    stop();denied=true;return
   }
   pending=false
   job=scope.launch{
    try{
     val conn=StageConnection(StudioSignal(token,room),AndroidStagePeer(app),video)
     connection=conn
     conn.run{onAir=true}
    }catch(e:CancellationException){if(!isActive)throw e;denied=true}
    catch(_:Exception){denied=true}
    finally{
     if(isActive&&slot.value==room){
      slot.value=null;onAir=false;connection=null;job=null
     }
    }
   }
  }
  val launcher=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){
   // A permission result never activates a device. The user starts from a fresh foreground view.
   if(pending){stop();denied=!allowed()}
  }
  DisposableEffect(owner){
   val observer=LifecycleEventObserver{_,event->
    if(event==Lifecycle.Event.ON_STOP||(event==Lifecycle.Event.ON_PAUSE&&!pending))stop()
   }
   owner.lifecycle.addObserver(observer)
   onDispose{owner.lifecycle.removeObserver(observer);stop()}
  }
  if(denied)Text(t("Accès interrompu. Vérifiez les autorisations et la régie.","Access interrupted. Check permissions and studio.","انقطع الاتصال. تحقق من الأذونات والاستوديو"))
  if(slot.value==room){
   Text(if(pending)t("Autorisation en attente","Permission pending","بانتظار الإذن")
    else if(onAir)t("Partage actif vers la régie","Sharing with studio","مشاركة مع الاستوديو")
    else t("Connexion à la régie","Connecting to studio","الاتصال بالاستوديو"))
   TextButton(onClick={stop()}){Text(t("Arrêter le partage","Stop sharing","إيقاف المشاركة"))}
  }else{
   val ready=allowed()
   TextButton(enabled=slot.value==null,onClick={
    if(slot.value==null){
     denied=false;slot.value=room;pending=true
     if(ready)start() else launcher.launch(required)
    }
   }){
    Text(if(!ready)t("Autoriser les appareils","Allow devices","السماح بالأجهزة")
     else if(video)t("Partager mon micro et ma caméra","Share mic and camera","مشاركة الميكروفون والكاميرا")
     else t("Partager mon micro","Share microphone","مشاركة الميكروفون"))
   }
  }
 }
}
