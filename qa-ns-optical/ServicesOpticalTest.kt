package cm.naxa.naxaservices
import cm.naxa.naxaservices.data.ServiceCard as Card
import org.junit.Assert.*
import org.junit.Test
import cm.naxa.naxaservices.data.*
import cm.naxa.naxaservices.auth.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[26,35],application=android.app.Application::class)
class ServicesOpticalTest {
    private val id = "312aee41-04f1-47e2-b24d-19ec2084be46"

    private fun frame(value:String):android.graphics.Bitmap{
        val code=com.google.zxing.qrcode.QRCodeWriter().encode(value,com.google.zxing.BarcodeFormat.QR_CODE,192,192)
        return android.graphics.Bitmap.createBitmap(IntArray(192*192){ if(code[it%192,it/192])android.graphics.Color.BLACK else android.graphics.Color.WHITE },192,192,android.graphics.Bitmap.Config.ARGB_8888)
    }
    @Test fun cameraContract(){
        val data=android.content.Intent().putExtra("data",frame("NSC1:"+id))
        val capture=androidx.activity.result.contract.ActivityResultContracts.TakePicturePreview()
        assertEquals(id,cardFrame(capture.parseResult(android.app.Activity.RESULT_OK,data)))
        assertNull(cardFrame(capture.parseResult(android.app.Activity.RESULT_CANCELED,data)))
    }
    @Test fun refuseForeign(){
        assertNull(cardFrame(frame("https://example.invalid/"+id)))
        assertNull(cardFrame(frame("NSC2:"+id)))
        assertNull(cardFrame(frame("NSC1:"+id+"x")))
        assertNull(cardFrame(frame(id)))
    }
    @Test fun noImage(){
        assertNull(cardFrame(null))
        assertNull(cardFrame(android.graphics.Bitmap.createBitmap(256,256,android.graphics.Bitmap.Config.ARGB_8888)))
    }
}
