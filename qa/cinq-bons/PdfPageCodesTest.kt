package cm.naxa.bootik

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Inspect the actual PDF output. No input bitmap is provided to the reader. */
@RunWith(AndroidJUnit4::class)
class PdfPageCodesTest {
 private val order="18abb63d-3b04-44d6-a86e-2c58903568dc"

 private fun verify(kind:String) {
  val number="$kind-62501"
  val expected="bootik://verification/bon/$order/$number"
  val signer="Agent "+kind.uppercase()
  val doc=JSONObject().put("order_id",order).put("document_type",kind).put("document_no",number)
   .put("issued_at","2026-12-20T12:00:00Z").put("fiscal",false)
   .put("item","Carton").put("unit","unit").put("quantity","2")
   .put("lines",JSONArray().put(JSONObject().put("item","Carton").put("unit","unit").put("quantity","2")))
   .put("issuer_header",JSONObject().put("display_name","Organisation témoin").put("purchase_order_label","bon_achat"))
   .put("verification_uri",expected)
   .put("signature",JSONObject().put("signer_name",signer).put("signed_at","2026-12-20T13:15:00+01:00"))
  val record=bootikLogisticsDocuments(order,JSONObject().put("order_id",order)
   .put("logistics_documents",JSONArray().put(doc))).single()
  val context=InstrumentationRegistry.getInstrumentation().targetContext
  val file=File.createTempFile("bootik-$kind-",".pdf",context.cacheDir)
  try{
   file.outputStream().use{writeBootikBusinessPdf(record,it)}
   assertTrue(file.length()>0)
   val descriptor=ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY)
   PdfRenderer(descriptor).use{pdf->
    assertEquals(1,pdf.pageCount)
    pdf.openPage(0).use{page->
     // Print rendering at 4 pixels per PDF point (~288 dpi), not a physical printer.
     val width=page.width*4
     val height=page.height*4
     val pageImage=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888)
     try{
      pageImage.eraseColor(Color.WHITE)
      page.render(pageImage,null,null,PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
      val headerHeight=height/4
      val pixels=IntArray(width*headerHeight)
      pageImage.getPixels(pixels,0,width,0,0,width,headerHeight)
      val input=BinaryBitmap(HybridBinarizer(RGBLuminanceSource(width,headerHeight,pixels)))
      val result=QRCodeReader().decode(input,mapOf(DecodeHintType.TRY_HARDER to true))
      assertEquals(number,expected,result.text)
      assertTrue(result.resultPoints.size>=3)
     }finally{pageImage.recycle()}
     // Android 15 text is extracted from this exported page, independently of the QR.
     val words=page.textContents.joinToString(" "){it.text}.filterNot{it.isWhitespace()}
     assertTrue("Missing document number on $kind page",words.contains(number))
     assertTrue("Missing signer on $kind page",words.contains(signer.replace(" ","")))
     assertTrue("Missing signature date on $kind page",words.contains("2026-12-20T13:15:00+01:00"))
    }
   }
  }finally{file.delete()}
 }
 @Test fun purchaseOrder()=verify("bc")
 @Test fun internalPurchase()=verify("ba")
 @Test fun delivery()=verify("bl")
 @Test fun reception()=verify("br")
}
