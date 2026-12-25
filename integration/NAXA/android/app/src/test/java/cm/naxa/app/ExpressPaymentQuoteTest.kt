package cm.naxa.app

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ExpressPaymentQuoteTest {
    private val sale = "11111111-1111-4111-8111-111111111111"
    private val pharmacy = "22222222-2222-4222-8222-222222222222"
    private fun quote() = JSONObject().put("sale_id", sale).put("pharmacy_id", pharmacy)
        .put("amount", 5750).put("currency","XAF").put("channel","mtn_momo")
        .put("status","provider_confirmation_required").put("merchant_name","Pharmacie de recette")
        .put("merchant_code", JSONObject.NULL).put("settlement_available",false)
    private fun parse(row: JSONObject) = ExpressPaymentQuote.from(row,sale,pharmacy,5750,"mtn_momo")

    @Test fun preparationHasNoPayableQrNorConfirmation() {
        assertNull(parse(quote()).diallerUri())
        assertFalse(parse(quote()).settlementAvailable)
        assertTrue(runCatching { parse(quote().put("settlement_available",true)) }.isFailure)
        assertTrue(runCatching { parse(quote().put("merchant_code","123456")) }.isFailure)
    }

    @Test fun staleOrForeignQuoteRejected() {
        assertTrue(runCatching { parse(quote().put("amount",5700)) }.isFailure)
        assertTrue(runCatching { parse(quote().put("pharmacy_id",sale)) }.isFailure)
        assertTrue(runCatching { parse(quote().put("sale_id",pharmacy)) }.isFailure)
        assertTrue(runCatching { parse(quote().put("channel","orange_money")) }.isFailure)
        assertTrue(runCatching { parse(quote().put("currency","INR")) }.isFailure)
    }

    @Test fun qrDiallerPayloadRoundTripUsesExactMtnAmountButOrangeIsMenuOnly() {
        // Synthetic, never opened on a real phone and not a live activation.
        val fixture = ExpressPaymentQuote(sale,pharmacy,5750,"mtn_momo","Fictif","123456",true)
        val payload = requireNotNull(fixture.diallerUri())
        assertEquals("tel:*126*4*123456*5750%23",payload)
        val matrix = QRCodeWriter().encode(payload,BarcodeFormat.QR_CODE,256,256)
        val pixels = IntArray(256*256) { if (matrix[it%256,it/256]) 0xff000000.toInt() else -1 }
        val decoded = MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(256,256,pixels))))
        assertEquals(payload,decoded.text)
        assertEquals("tel:%23150*47%23",fixture.copy(channel="orange_money").diallerUri())
        assertNull(fixture.copy(merchantCode="12#456").diallerUri())
        assertNull(fixture.copy(amount=0).diallerUri())
    }

    @Test fun requireExactSaleStatusAndIntentAfterFinalization() {
        val id = "33333333-3333-4333-8333-333333333333"
        fun row() = quote().put("id",id).put("status","settled")
        fun checkStatus(r: JSONObject) = ExpressIntentPolicy.state(r,id,sale,5750)
        assertEquals("settled",checkStatus(row()))
        for ((key,wrong) in listOf("id" to pharmacy, "sale_id" to pharmacy, "status" to "paid",
            "amount" to 5750.75, "amount" to "5750", "amount" to 0)) {
            assertTrue(key,runCatching { checkStatus(row().put(key,wrong)) }.isFailure)
        }
        assertTrue(runCatching { parse(quote().put("amount",5750.5)) }.isFailure)
    }
    @Test fun recoveredQrMustCarryItsOwnMerchantAndChannel() {
        fun row() = quote().put("id",pharmacy).put("expires_at","2026-12-20T00:00:00Z")
        fun read(r: JSONObject) = ExpressIntentPolicy.details(r,sale,5750,"mtn_momo")
        assertEquals("2026-12-20T00:00:00Z",read(row()).toString())
        for ((key,wrong) in listOf("currency" to "EUR","channel" to "orange_money",
            "merchant_name" to " ", "expires_at" to "tomorrow"))
            assertTrue(key,runCatching { read(row().put(key,wrong)) }.isFailure)
    }
}
