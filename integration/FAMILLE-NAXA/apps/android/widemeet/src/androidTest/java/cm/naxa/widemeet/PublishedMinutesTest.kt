package cm.naxa.widemeet
import org.junit.Test
import org.junit.Assert.*
import org.json.JSONObject
import java.io.*
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.platform.app.InstrumentationRegistry

class PublishedMinutesTest {
 private fun data()=JSONObject().put("version_id","V2").put("verification_id","V2").put("room_id","R")
  .put("body","Mémoire de séance et décisions\n".repeat(160)).put("version",2)
  .put("recipient_name","Recipient A").put("approved_at","2026-12-25T10:00:00Z")
  .put("published_at","2026-12-25T10:01:00Z")
 @Test fun rejectBeforeOpeningFile(){
  for((key,value) in listOf("revoked_at" to "2026-12-25T10:02:00Z","verification_id" to "V3",
   "version_id" to "","recipient_name" to " ","version" to 0,"body" to " ","status" to "revoked",
   "published_at" to "2026-12-25T09:59:59Z")){
    val sink=ByteArrayOutputStream()
    assertTrue(key,runCatching{writeMinutesPdf(data().put(key,value),false,sink)}.isFailure)
    assertEquals(0,sink.size())
  }
  assertTrue(runCatching{checkMinutesExport(data(),"V1","R")}.isFailure)
  assertTrue(runCatching{checkMinutesExport(data(),"V2","Other")}.isFailure)
 }
 @Test fun failureAndRetryProduceReadablePagesInBothLanguages(){
  val source=data()
  val broken=object:OutputStream(){override fun write(b:Int){throw IOException("cancelled")}}
  assertTrue(runCatching{writeMinutesPdf(source,true,broken)}.isFailure)
  val full=object:ByteArrayOutputStream(){override fun flush(){throw IOException("storage full")}}
  assertTrue(runCatching{writeMinutesPdf(source,false,full)}.exceptionOrNull() is IOException)
  for(en in listOf(false,true)){
   val path=File.createTempFile("minutes-",".pdf",InstrumentationRegistry.getInstrumentation().targetContext.cacheDir)
   try{
    checkMinutesExport(source,"V2","R")
    path.outputStream().use{writeMinutesPdf(source,en,it)}
    PdfRenderer(ParcelFileDescriptor.open(path,ParcelFileDescriptor.MODE_READ_ONLY)).use{pdf->
     assertTrue(pdf.pageCount>=3)
     repeat(pdf.pageCount){i->pdf.openPage(i).use{assertEquals(595,it.width);assertEquals(842,it.height)}}
    }
   }finally{path.delete()}
  }
 }
}
