package cm.naxa.cotiz

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream

@RunWith(AndroidJUnit4::class)
class Bulk5ReceiptProofTest {
 @Test fun documentalReceiptPreservesDueAmountStateAndMaskWithoutRawReference() {
   val r = JSONObject().put("id", "fixture-r").put("state", "pending")
      .put("due", "2026-12-22").put("amount_xaf", 1700)
      .put("reference_mask", "***891").put("reference", "FIXTURE-PRIVATE-891")
   val lines = cotizReceiptLines(r)
   assertTrue(lines.contains("due : 2026-12-22"))
   assertTrue(lines.contains("amount_xaf : 1700"))
   assertTrue(lines.contains("État / State : pending"))
   assertTrue(lines.contains("reference_mask : ***891"))
   assertFalse(lines.any { it.contains("FIXTURE-PRIVATE-891") })
   assertTrue(lines.any { it.contains("COTIZ ne détient aucun fonds") })
   val bytes = ByteArrayOutputStream()
   writeCotizReceiptStream(bytes, r)
   assertEquals("%PDF-", bytes.toByteArray().take(5).toByteArray().decodeToString())
 }
}
