package cm.naxa.app

import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CounterPaymentQrDeviceTest {
    @Test fun opaqueIntentQrRoundTripNeverContainsPaymentOrReceiptData() {
        val token="a".repeat(64)
        val bitmap=counterIntentQr(token).asAndroidBitmap()
        try {
            val pixels=IntArray(bitmap.width*bitmap.height)
            bitmap.getPixels(pixels,0,bitmap.width,0,0,bitmap.width,bitmap.height)
            val decoded=QRCodeReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(bitmap.width,bitmap.height,pixels)))).text
            assertEquals("NAXA-POS:$token",decoded)
            assertEquals(token,counterToken(decoded))
            assertFalse(decoded.contains("tel:"))
            assertFalse(decoded.contains("FCFA"))
        } finally { bitmap.recycle() }
    }
}
