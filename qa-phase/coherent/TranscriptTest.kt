package cm.naxa.naxaservices

import android.app.DatePickerDialog
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import java.text.Normalizer
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.speech.tts.UtteranceProgressListener
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.compose.ui.unit.dp
import cm.naxa.naxaservices.auth.AuthSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.json.JSONArray
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import java.util.UUID
import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

// Independent copy of the composable only in the instrumentation APK. Inject transcripts,
// not microphone samples. Keep permission checks, dispatch, lifecycle and production evaluator.
private class TranscriptSource {
 private lateinit var callback:RecognitionListener
 fun setRecognitionListener(listener:RecognitionListener){callback=listener}
 fun cancel(){}
 fun destroy(){}
 fun startListening(intent:Intent){
  check(intent.getBooleanExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,false))
  check(!intent.getBooleanExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true))
  check(intent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE)==language)
  val b=Bundle().apply { putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION,arrayListOf("?",transcript)) }
  pending={callback.onResults(b)}
 }
 companion object {
  var language=""
  var transcript=""
  var pending:(()->Unit)?=null
 }
}

class TranscriptTest {
 @get:Rule val screen=createAndroidComposeRule<MainActivity>()
 @Test fun transcripts(){
  val active=mutableStateOf(true)
  val answer=java.util.concurrent.atomic.AtomicReference<String?>()
  val langs=mapOf("fr" to "Rendez-vous","en" to "Appointments","ff-CM" to "Kawrital","es" to "Citas","it" to "Appuntamenti","zh-CN" to "预约")
  val index=mutableStateOf("fr")
  val activity=screen.activity
  fun has(s:String)=screen.onAllNodesWithText(s).fetchSemanticsNodes().isNotEmpty()
  fun submit(query:String){
   TranscriptSource.pending=null
   TranscriptSource.transcript=query
   screen.onNodeWithText("ASK").performClick()
   screen.waitUntil(5000){TranscriptSource.pending!=null}
  }
  fun result()=screen.runOnIdle{checkNotNull(TranscriptSource.pending).invoke()}
  try{
   screen.runOnUiThread { activity.setContent {
    key(index.value){
     Column {
      SyntheticQuestion(mapOf("appointments" to langs.getValue(index.value),"revenue" to "XAF"),
        mapOf("appointments" to 12L,"revenue" to null),index.value,active.value,false,"ASK","DENIED",{answer.set(it)},{answer.set(null)})
     }
    }
   } }
   for((language,label)in langs){
    screen.runOnIdle{index.value=language;active.value=true;TranscriptSource.language=language}
    screen.waitForIdle()
    submit(label+"?");result()
    screen.waitUntil(5000){has(label+": 12")}
    assertEquals(label+": 12",answer.get())
    submit("XAF?");result()
    screen.waitUntil(5000){has("DENIED")}
    assertNull(answer.get())
    check(!has(label+": 12"))
    submit(label+"?")
    screen.runOnIdle{active.value=false}
    screen.waitForIdle()
    result()
    screen.waitForIdle()
    check(!has(label+": 12")&&!has("DENIED"))
    assertNull(answer.get())
   }
  }finally{screen.runOnUiThread{activity.setContent{}}}
 }
}
@Composable
private fun SyntheticQuestion(labels:Map<String,String>,values:Map<String,Long?>,language:String,foreground:Boolean,busy:Boolean,buttonText:String,errorText:String,onSpeak:(String)->Unit,onStop:()->Unit){
 val context=LocalContext.current
 val latestForeground by rememberUpdatedState(foreground)
 val latestBusy by rememberUpdatedState(busy)
 val latestSpeak by rememberUpdatedState(onSpeak)
 var recognizer by remember{mutableStateOf<TranscriptSource?>(null)}
 var listening by remember{mutableStateOf(false)}
 var error by remember{mutableStateOf(false)}
 var answer by remember{mutableStateOf<String?>(null)}
 var alive by remember{mutableStateOf(true)}
 fun stopRecognition(){val r=recognizer;recognizer=null;listening=false;r?.cancel();r?.destroy()}
 DisposableEffect(Unit){alive=true;onDispose{alive=false;stopRecognition()}}
 LaunchedEffect(foreground,busy){if(!foreground||busy){stopRecognition();answer=null;error=false}}
 fun start(){
  if(!alive||!latestForeground||latestBusy||recognizer!=null)return
  if(Build.VERSION.SDK_INT<31||false){error=true;return}
  try{
   onStop();error=false;answer=null
   val r=TranscriptSource();recognizer=r;listening=true
   r.setRecognitionListener(object:RecognitionListener{
    override fun onReadyForSpeech(params:Bundle?){}
    override fun onBeginningOfSpeech(){}
    override fun onRmsChanged(rmsdB:Float){}
    override fun onBufferReceived(buffer:ByteArray?){}
    override fun onEndOfSpeech(){}
    override fun onPartialResults(partialResults:Bundle?){}
    override fun onEvent(eventType:Int,params:Bundle?){}
    override fun onError(errorCode:Int){if(alive&&recognizer===r){stopRecognition();if(latestForeground)error=true}}
    override fun onResults(results:Bundle?){
     if(!alive||recognizer!==r)return
     val questions=results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
     stopRecognition()
     if(!latestForeground||latestBusy)return
     val result=questions.firstNotNullOfOrNull{nativeBriefingQuestion(it,labels,values)}
     if(result==null)error=true else{answer=result;latestSpeak(result)}
    }
   })
   r.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE,language).putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true).putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,false).putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,3))
  }catch(_:Exception){stopRecognition();error=true}
 }
 val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->if(alive&&latestForeground&&!latestBusy){if(granted)start() else error=true}}
 OutlinedButton(onClick={if(listening)stopRecognition() else if(ContextCompat.checkSelfPermission(context,Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)start() else permission.launch(Manifest.permission.RECORD_AUDIO)},enabled=foreground&&!busy){Text(buttonText+(if(listening)" …" else ""))}
 answer?.let{Text(it)}
 if(error)Text(errorText,color=MaterialTheme.colorScheme.error)
}
