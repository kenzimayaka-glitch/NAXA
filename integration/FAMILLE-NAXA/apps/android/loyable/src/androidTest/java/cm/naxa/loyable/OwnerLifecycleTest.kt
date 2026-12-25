package cm.naxa.loyable

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.atomic.AtomicReference
import org.json.JSONObject
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OwnerLifecycleTest {
    @get:Rule val ui = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val old = "10000000-0000-4000-8000-000000000001"
    private val fresh = "10000000-0000-4000-8000-000000000002"

    private fun waitForText(text: String) {
        ui.waitUntil(timeoutMillis = 12_000) {
            ui.onAllNodesWithText(text).fetchSemanticsNodes().size == 1
        }
    }

    @Test fun revokedQrIsHiddenThenANewCodeCanBeReadWithoutGeneratingOne() {
        val current = AtomicReference<String?>(old)
        val calls = java.util.concurrent.CopyOnWriteArrayList<String>()
        val owner = NativeSession("owner-test", "org-test", "owner", System.currentTimeMillis() + 900_000,
            "test-only", null, "device-test", false, true)
        ui.setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                LandlordQrSession(owner, "fr") { action ->
                    calls.add(action)
                    JSONObject().put("code", current.get() ?: JSONObject.NULL).put("funding_mode", "unconfirmed")
                }
            }
        }
        waitForText(TenantEntry.landlordLink(old))
        current.set(null)
        ui.onNodeWithText("Actualiser").performScrollTo().performClick()
        waitForText("QR non généré ou désactivé")
        ui.onNodeWithText(TenantEntry.landlordLink(old)).assertDoesNotExist()
        ui.onNodeWithTag("landlord-qr-pdf").assertDoesNotExist()
        current.set(fresh)
        ui.onNodeWithText("Actualiser").performScrollTo().performClick()
        waitForText(TenantEntry.landlordLink(fresh))
        ui.onNodeWithText(TenantEntry.landlordLink(old)).assertDoesNotExist()
        check(calls.size >= 3 && calls.all { it == "landlord_qr_status" })
        Log.i("DuoAndroid", "LOYABLE Compose: active / withdrawn / new code. Status reads only. Simulated transport.")
    }

    private fun receipt() = JSONObject("""
        {"document_kind":"quittance","template_version":1,"period_settled":true,
        "lookup_id":"$old","number":"LY-QT-12345678901234567890123456789012",
        "landlord":"Bailleur test","tenant":"Locataire test","site":"Douala","unit":"A1",
        "period":"2026-12","due_on":"2026-12-01","issued_at":"2026-12-01T11:30:00Z",
        "confirmed_at":"2026-12-01T11:29:00Z","confirmed_by":"Gestionnaire test",
        "arrears":0,"rent":50000,"due_balance_before":50000,"total_before":50000,
        "paid":50000,"remaining":0,"channel":"cash","reference":"TEST-02"}
    """)

    @Test fun rejectPartialDischargeAndWrongDocumentEvenIfArithmeticBalances() {
        val invalid = listOf(
            receipt().put("paid", 20000).put("remaining", 30000),
            receipt().put("period_settled", false),
            receipt().put("period_settled", "true"),
            receipt().put("rent", 51000),
            receipt().put("document_kind", "receipt"),
            receipt().put("number", "LY-RCP-" + "0".repeat(32)),
            receipt().put("arrears", 5000).put("due_balance_before", 45000)
        )
        for (r in invalid) {
            val error = runCatching { ReceiptRender.compose(context, r) }.exceptionOrNull()
            check(error is IllegalArgumentException) { "An invalid discharge was accepted: $error" }
        }
        val partial = receipt().put("document_kind", "receipt").put("number", "LY-RCP-" + "0".repeat(32))
            .put("period_settled", false).put("paid", 20000).put("remaining", 30000)
        ReceiptRender.compose(context, partial).recycle()
        check(runCatching { requireRentDischarge(partial, true) }.exceptionOrNull() is IllegalArgumentException)
        Log.i("DuoAndroid", "LOYABLE: seven invalid discharges rejected, partial receipt valid only as a receipt")
    }

    @Test fun exportFullDischargeAndReadArchiveCodeFromEncodedPng() {
        val r = receipt()
        val image = ReceiptRender.compose(context, r)
        val pdf = File.createTempFile("discharge-", ".pdf", context.cacheDir)
        try {
            pdf.outputStream().use { LandlordSticker.pdf(image, it) }
            PdfRenderer(ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY)).use { reader ->
                check(reader.pageCount == 1)
                reader.openPage(0).use { page -> check(page.width == 595 && page.height == 842) }
            }
            val png = ByteArrayOutputStream().also { LandlordSticker.png(image, it) }.toByteArray()
            val decoded = requireNotNull(BitmapFactory.decodeByteArray(png, 0, png.size))
            val pixels = IntArray(255 * 255)
            decoded.getPixels(pixels, 0, 255, 705, 1120, 255, 255)
            decoded.recycle()
            val code = MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(255, 255, pixels))))
            check(code.text == "https://loyable.naxa.cm/?receipt=$old")
            Log.i("DuoAndroid", "LOYABLE: 50000 XAF, one A4 page and PNG decoded to the same archive")
        } finally {
            pdf.delete()
            image.recycle()
        }
    }
}
