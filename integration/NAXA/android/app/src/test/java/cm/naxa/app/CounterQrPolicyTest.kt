package cm.naxa.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class CounterQrPolicyTest {
    private val id="11111111-1111-4111-8111-111111111111"
    private val pharmacy="22222222-2222-4222-8222-222222222222"
    @Test fun opaqueTokenAndDurablePermissionAreRequired() {
        val token="a".repeat(64)
        assertEquals(token,counterToken("NAXA-POS:$token"))
        assertNull(counterToken("tel:*126*4*123456*5750%23"))
        assertNull(counterToken("NAXA-POS:"+token+"x"))
        val now=Instant.parse("2026-12-22T10:00:00Z")
        val quote=JSONObject().put("id",id).put("amount",5750).put("currency","XAF").put("channel","mtn_momo")
            .put("merchant_name","Officine fictive").put("merchant_code","123456").put("expires_at","2026-12-22T10:10:00Z").put("may_initiate_payment",true)
        assertTrue(counterQuoteMayOpenDialler(quote,now))
        assertFalse(counterQuoteMayOpenDialler(quote,now.plusSeconds(601)))
        quote.put("may_initiate_payment",false)
        assertFalse(counterQuoteMayOpenDialler(quote,now))
        quote.put("may_initiate_payment",true).put("merchant_code","unsafe")
        assertFalse(counterQuoteMayOpenDialler(quote,now))
    }
    @Test fun mobileReceiptRequiresActualModeAndReference() {
        val row=JSONObject().put("vente_id",id).put("pharmacie_id",pharmacy).put("numero_vente","V-1").put("statut","payee")
            .put("total_net",5750).put("total_brut",5750).put("remise",0).put("produit_id",id).put("quantite",1)
            .put("total_ligne",5750).put("produit_nom","Produit").put("mode_paiement","mtn_momo").put("paiement_ref","SYNTH-7781")
        val ticket=verifiedExpressReceipt(JSONArray().put(row),id,pharmacy,"mtn_momo")
        assertTrue(ticket.rows.contains("Mode" to "MTN MoMo"))
        assertTrue(ticket.rows.contains("Référence du règlement" to "SYNTH-7781"))
        assertTrue(runCatching { verifiedExpressReceipt(JSONArray().put(row),id,pharmacy,"orange_money") }.isFailure)
        assertTrue(runCatching { verifiedExpressReceipt(JSONArray().put(row.put("paiement_ref","")),id,pharmacy,"mtn_momo") }.isFailure)
    }
}
