package cm.naxa.app

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ExpressThermalPdfDeviceTest {
    @Test fun bothThermalFormatsRenderExactRollWidthAndSelectedPages() {
        val matrix = QRCodeWriter().encode("NAXA+ V-TEST",BarcodeFormat.QR_CODE,320,320)
        val qr = Bitmap.createBitmap(IntArray(320*320){if(matrix[it%320,it/320]) 0xff000000.toInt() else 0xffffffff.toInt()},
            320,320,Bitmap.Config.ARGB_8888)
        val receipt = ClientTicket("12200 FCFA", List(61) { i -> "2 × Produit d’essai numéro $i / dosage 500 mg" to "200 FCFA" },"V-TEST")
        val file = File.createTempFile("thermal-receipt",".pdf",InstrumentationRegistry.getInstrumentation().targetContext.cacheDir)
        try {
            for (format in listOf(ExpressPrintFormat.THERMAL_58,ExpressPrintFormat.THERMAL_80)) {
                val adapter=ExpressThermalPrint(receipt,qr,format)
                val count=adapter.pageCount()
                assertTrue(count>1)
                for ((range,expected) in listOf(PageRange.ALL_PAGES to count, PageRange(1,1) to 1)) {
                    file.outputStream().use { adapter.writePdf(it,arrayOf(range),CancellationSignal()) }
                    PdfRenderer(ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY)).use { pdf ->
                        assertEquals(expected,pdf.pageCount)
                        for (index in 0 until pdf.pageCount) {
                            pdf.openPage(index).use { page ->
                                assertEquals(if(format==ExpressPrintFormat.THERMAL_58) 164 else 227,page.width)
                                assertTrue(page.height in 100..567)
                                val rendered=Bitmap.createBitmap(page.width*2,page.height*2,Bitmap.Config.ARGB_8888)
                                try {
                                    rendered.eraseColor(0xffffffff.toInt())
                                    page.render(rendered,null,null,PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                    val pixels=IntArray(rendered.width*rendered.height)
                                    rendered.getPixels(pixels,0,rendered.width,0,0,rendered.width,rendered.height)
                                    assertTrue(pixels.any { (it and 0x00ffffff) < 0x00808080 })
                                    val decoded=QRCodeReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(rendered.width,rendered.height,pixels))))
                                    assertEquals("NAXA+ V-TEST",decoded.text)
                                    // The content never uses the conservative non-printable outer edge.
                                    for(y in 0 until rendered.height){
                                        assertEquals(0xffffffff.toInt(),rendered.getPixel(0,y))
                                        assertEquals(0xffffffff.toInt(),rendered.getPixel(rendered.width-1,y))
                                    }
                                } finally { rendered.recycle() }
                            }
                        }
                    }
                }
                val wrongMedia=PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build()
                assertTrue(runCatching { adapter.pageCount(wrongMedia) }.isFailure)
            }
        } finally { file.delete(); qr.recycle() }
    }

    @Test fun shortReceiptsUseShorterPaperAndKeepLongValues() {
        val qr=Bitmap.createBitmap(320,320,Bitmap.Config.ARGB_8888)
        try {
            val format=ExpressPrintFormat.THERMAL_58
            val short=ExpressThermalPrint(ClientTicket("100 FCFA",listOf("Ticket" to "V-1"),"V-1"),qr,format)
            val long=ExpressThermalPrint(ClientTicket("6200 FCFA",List(62) { "Produit long nom" to "100 FCFA" },"V-2"),qr,format)
            assertEquals(1,short.pageCount())
            assertTrue(short.attributes().mediaSize!!.heightMils<long.attributes().mediaSize!!.heightMils)
            val label="Produit très long avec dosage et référence abc1234567890"
            assertEquals(label,short.wrap(label,60).joinToString(""))
        } finally { qr.recycle() }
    }
}
