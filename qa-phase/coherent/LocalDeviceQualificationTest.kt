package cm.naxa.naxaservices

import android.os.ParcelFileDescriptor
import android.graphics.pdf.PdfRenderer
import android.graphics.Bitmap
import android.content.res.Configuration
import android.content.pm.ActivityInfo
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import org.json.JSONObject
import org.junit.Test
import org.junit.Assert.*

class LocalDeviceQualificationTest {
 private fun probe(v:String){File(app.filesDir,"device-checks.txt").appendText(v+"\n")}
 private val ins = InstrumentationRegistry.getInstrumentation()
 private val app = ins.targetContext
 private fun out(s:String)=File(app.filesDir,"qa-"+s)

 @Test fun reportsToSpool() {
  val rows=listOf(listOf("QA","Douala","2026-12-27"),listOf("Site","Montant XAF","Note"),
     listOf("TEST-A",3000,"=1+2"),listOf("TEST-B",6000,"A & B"))
  out("sample.xlsx").outputStream().use { NativeReportExport.writeXlsx(it,rows) }
  out("sample.pdf").outputStream().use { NativeReportExport.writePdf(it,rows) }
  for(locale in listOf("fr","en","ff-CM")) {
   val c=reportLanguage(locale)
   val localized=listOf(listOf("NAXA SERVICES", "QA", c.period("month")), c.headers,
     listOf("TEST-A",3000,100,200,null,null,98,1,3,4))
   out("$locale.pdf").outputStream().use { NativeReportExport.writePdf(it,localized,c) }
   out("$locale.xlsx").outputStream().use { NativeReportExport.writeXlsx(it,localized,c) }
  }
  PdfRenderer(ParcelFileDescriptor.open(out("sample.pdf"), ParcelFileDescriptor.MODE_READ_ONLY)).use { doc ->
    assertEquals(2,doc.pageCount)
    repeat(2){idx->doc.openPage(idx).use{p->
      val bmp=Bitmap.createBitmap(p.width,p.height,Bitmap.Config.ARGB_8888)
      bmp.eraseColor(android.graphics.Color.WHITE)
      p.render(bmp,null,null,PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
      var dark=0
      for(y in 0 until p.height) for(x in 0 until p.width) if(android.graphics.Color.red(bmp.getPixel(x,y))<160)dark++
      assertTrue(dark>250)
      bmp.recycle()
    }}
  }
  probe("PASS ANDROID_PDF_RENDER_TWO_PRINT_PAGES XLSX_WRITTEN")
 }

 @Test fun localReport() {
  val r=JSONObject("""{"day":"2026-11-27","generated_at":"2026-11-27T12:00:00Z","scope":"personal","coverage":"partial_confirmed_server_facts","finance":null,"appointments":{"scheduled_count":2,"completed_count":1},"personal_clock_events":{"event_count":3}}""")
  validateNativeBriefing(r,"2026-11-27")
  val msg=briefingText(r,"fr",false)
  assertTrue(msg.contains("2")&&msg.contains("1"))
  out("voice.txt").writeText(msg)
  for (language in listOf("es","it","zh-CN","ff-CM")) {
    val words = briefingText(r,language,false)
    check(words!=msg && words.contains("2") && words.contains("1"))
    out("voice-$language.txt").writeText(words)
  }
  probe("PASS PERSONAL_REPORT_TEXT")
  val latch=CountDownLatch(1)
  val ok=AtomicBoolean()
  val tts=TextToSpeech(app) { status->ok.set(status==TextToSpeech.SUCCESS); latch.countDown() }
  try{
   if(!latch.await(12,TimeUnit.SECONDS)||!ok.get()){probe("RESERVE ANDROID_TTS_ENGINE");return}
   val available=tts.voices.orEmpty().filter{!it.isNetworkConnectionRequired}
   for(lang in listOf("fr","en","ff","es","it","zh")){
    val options=available.filter{it.locale.language==lang}
    val installed=options.filter{!it.features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)}
    probe("TTS language="+lang+" offline="+options.size+" installed="+installed.size)
    val words=briefingText(r,if(lang=="ff")"ff-CM" else if(lang=="zh")"zh-CN" else lang,false)
    var spoken=false
    for((index,voice) in installed.take(4).withIndex()){
     if(tts.setVoice(voice)!=TextToSpeech.SUCCESS)continue
     val done=CountDownLatch(1)
     val success=AtomicBoolean()
     val err=java.util.concurrent.atomic.AtomicInteger(-100)
     tts.setOnUtteranceProgressListener(object:UtteranceProgressListener(){
      override fun onStart(id:String){}
      override fun onDone(id:String){success.set(true);done.countDown()}
      @Deprecated("legacy") override fun onError(id:String){done.countDown()}
      override fun onError(id:String,code:Int){err.set(code);done.countDown()}
     })
     val audio=out("local-"+lang+index+".wav")
     if(tts.synthesizeToFile(words,android.os.Bundle(),audio,"report-"+lang+index)!=TextToSpeech.SUCCESS)continue
     assertTrue(done.await(30,TimeUnit.SECONDS))
     probe("TTS attempt="+index+" "+lang+" error="+err.get()+" bytes="+audio.length())
     if(success.get()){
      assertTrue(audio.length()>500)
      check(audio.inputStream().use{it.skip(64);it.readBytes()}.any{kotlin.math.abs(it.toInt())>4})
      spoken=true
      probe("PASS ANDROID_TTS_LOCAL_"+lang+" index="+index)
      break
     }
    }
    if(!spoken)probe("RESERVE ANDROID_TTS_UNAVAILABLE_"+lang)
   }
  }finally{tts.stop();tts.shutdown()}
 }
 @Test fun rotationAndAccessibility() {
  val ui=ins.getUiAutomation(android.app.UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
  fun walk(n:AccessibilityNodeInfo):List<AccessibilityNodeInfo> =
    listOf(n)+(0 until n.childCount).mapNotNull{n.getChild(it)}.flatMap{walk(it)}
  ActivityScenario.launch(MainActivity::class.java).use{scenario->
   for(direction in listOf(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,ActivityInfo.SCREEN_ORIENTATION_PORTRAIT)){
    scenario.onActivity{it.requestedOrientation=direction}
    val expected=if(direction==ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)Configuration.ORIENTATION_LANDSCAPE else Configuration.ORIENTATION_PORTRAIT
    var found=false
    for(i in 1..40){
     Thread.sleep(400)
     if(app.resources.configuration.orientation!=expected)continue
     val root=ui.rootInActiveWindow?:continue
     if(root.packageName?.toString()!=app.packageName)continue
     val nodes=walk(root)
     val labels=nodes.count{!it.text.isNullOrBlank()||!it.contentDescription.isNullOrBlank()}
     if(labels<2||nodes.none{it.isClickable})continue
     val manager=app.getSystemService(android.content.Context.ACCESSIBILITY_SERVICE) as android.view.accessibility.AccessibilityManager
     val reader=manager.getEnabledAccessibilityServiceList(android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK).any{it.resolveInfo.serviceInfo.packageName=="com.google.android.marvin.talkback"}
     val focus=nodes.any{(!it.text.isNullOrBlank()||!it.contentDescription.isNullOrBlank())&&it.isVisibleToUser&&(it.isAccessibilityFocused||it.performAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS))}
     if(!reader || !focus || !manager.isTouchExplorationEnabled) continue
     probe("TalkBack bound="+reader+" focus="+focus+" exploration="+manager.isTouchExplorationEnabled)
     probe("PASS ROTATION orientation="+expected+" labels="+labels+" actions="+nodes.count{it.isClickable})
     found=true;break
    }
    assertTrue("Labels et commandes de la fenêtre après rotation",found)
   }
  }
 }
}
