package cm.naxa.kiosko

import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class TreasuryReceiptPdfTest {
 @Test fun verifiedClosureDataRendersToOneOfflinePageWithoutScopeIdentifiers(){
  val uuid=UUID.randomUUID().toString()
  val receipt=TreasuryReceipt("internal-org","internal-app","internal-site","internal-actor",uuid,"close",null,90L,7L,8L,"recorded_unverified",100L,200L,300L,false,90L,-10L,"cash_missing")
  val lines=treasuryReceiptPdfLines(receipt)
  assertTrue(lines.any{it.contains(uuid)})
  assertTrue(lines.contains("Espèces comptées : 90 FCFA"))
  assertTrue(lines.contains("Écart déclaré : -10 FCFA"))
  assertTrue(lines.none{it.contains("internal-")})
  assertTrue(lines.any{it.contains("ne confirme aucun paiement opérateur")})
  val file=File.createTempFile("kiosko-receipt-qa-",".pdf",InstrumentationRegistry.getInstrumentation().targetContext.cacheDir)
  try{
   file.outputStream().use{writeTreasuryReceiptPdf(receipt,it)}
   assertTrue(file.length()>500)
   ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY).let{descriptor->
    PdfRenderer(descriptor).use{renderer->
     assertEquals(1,renderer.pageCount)
     renderer.openPage(0).use{page->assertEquals(595,page.width);assertEquals(842,page.height)}
    }
   }
  }finally{file.delete()}
 }
 @Test fun declaredDepositRegeneratesTheSameReceiptFromReadbackWithoutOperatorConfirmation(){
  val receipt=TreasuryReceipt("internal-org","internal-app","internal-site","internal-actor","e067dae2-a096-4e6a-a1ff-83718e4068d1","deposit",null,410L,7L,8L,"recorded_unverified",100L,200L,300L,false,null,null,null)
  val expected=listOf("KIOSKO — Reçu déclaratif","Référence : ${receipt.eventId}","Montant déclaré : 410 FCFA","Ce document ne confirme aucun paiement opérateur.")
  val rendered=mutableListOf<List<String>>()
  repeat(2){
   val file=File.createTempFile("kiosko-deposit-qa-",".pdf",InstrumentationRegistry.getInstrumentation().targetContext.cacheDir)
   try{
    val reopened=receipt.copy()
    rendered.add(treasuryReceiptPdfLines(reopened))
    file.outputStream().use{writeTreasuryReceiptPdf(reopened,it)}
    PdfRenderer(ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY)).use{renderer->
     assertEquals(1,renderer.pageCount)
     renderer.openPage(0).use{page->
      val image=android.graphics.Bitmap.createBitmap(page.width,page.height,android.graphics.Bitmap.Config.ARGB_8888)
      try{
       image.eraseColor(android.graphics.Color.WHITE)
       page.render(image,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
       for(index in expected.indices){
        val baseline=60+index*26
        assertTrue("Line ${index+1} must render visible ink", (40..380).any{x->(baseline-15..baseline).any{z->android.graphics.Color.red(image.getPixel(x,z))<150}})
       }
      }finally{image.recycle()}
     }
    }
   }finally{file.delete()}
  }
  assertEquals(listOf(expected,expected),rendered)
 }
}
