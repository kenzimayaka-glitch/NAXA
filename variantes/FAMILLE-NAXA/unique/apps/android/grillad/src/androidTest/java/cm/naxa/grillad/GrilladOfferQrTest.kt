package cm.naxa.grillad

import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.json.JSONObject

@RunWith(AndroidJUnit4::class)
class GrilladOfferQrTest {
 @Test fun qrIdentifiesRevisionWithoutEmbeddingFinancialData(){
  val id="d13cd2f2-2693-404b-bfd5-de7f78229914"
  val offer=JSONObject().put("offer",id).put("revision",7).put("net_total",1500)
  val reference=offerReference(offer)
  val source=RGBLuminanceSource(512,512,offerQrPixels(reference))
  val decoded=QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source))).text
  assertEquals("GRILLAD:OFFRE:1:$id:7",decoded)
  assertNotEquals(decoded,offerReference(offer.put("revision",8)))
 }
}
