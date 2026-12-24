package cm.naxa.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONObject

/** A preparation is bound to one exact cash-desk sale. It cannot mark the sale paid. */
internal data class ExpressPaymentQuote(
    val sale: String, val pharmacy: String, val amount: Long,
    val channel: String, val merchantName: String?, val merchantCode: String?,
    val settlementAvailable: Boolean
) {
    // Existing merchant USSD contract (src/lib/merchant-payment.ts).
    // Dialler-launch URIs, not native operator QR payloads.
    fun diallerUri(): String? {
        if (!settlementAvailable || amount !in 1L..Int.MAX_VALUE.toLong() ||
            merchantName.isNullOrBlank() || merchantCode?.matches(Regex("[0-9]{6}")) != true) return null
        return when (channel) {
            "mtn_momo" -> "tel:*126*4*$merchantCode*$amount%23"
            "orange_money" -> "tel:%23150*47%23"
            else -> null
        }
    }

    companion object {
        fun from(row: JSONObject, expectedSale: String, expectedPharmacy: String,
                 expectedAmount: Long, expectedChannel: String): ExpressPaymentQuote {
            require(isNaxaUuid(expectedSale) && isNaxaUuid(expectedPharmacy))
            require(expectedAmount in 1L..Int.MAX_VALUE.toLong())
            require(expectedChannel in setOf("mtn_momo", "orange_money"))
            require(row.getString("sale_id") == expectedSale &&
                row.getString("pharmacy_id") == expectedPharmacy &&
                row.getLong("amount") == expectedAmount &&
                row.getString("currency") == "XAF" && row.getString("channel") == expectedChannel)
            val status = row.getString("status")
            require(status in setOf("provider_confirmation_required", "destination_unavailable"))
            // This native version has no provider-backed POS finalizer. Do not enable
            // a live QR from an arbitrary flag or expose a payment that cannot be reconciled.
            require(!row.getBoolean("settlement_available"))
            require(row.isNull("merchant_code"))
            val name = if (row.isNull("merchant_name")) null else row.getString("merchant_name")
            require(name == null || name.length in 2..120)
            require(status != "destination_unavailable" || name == null)
            return ExpressPaymentQuote(expectedSale, expectedPharmacy, expectedAmount, expectedChannel, name, null, false)
        }
    }
}

@Composable
internal fun ExpressMobileMoneyDialog(ops: NativeOperations, sale: String, amount: Long,
                                      onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var quote by remember(sale) { mutableStateOf<ExpressPaymentQuote?>(null) }
    var pending by remember(sale) { mutableStateOf(false) }
    var notice by remember(sale) { mutableStateOf<String?>(null) }
    fun prepare(selected: String) {
        if (pending) return
        quote = null
        notice = null
        pending = true
        scope.launch {
            try {
                val raw = JSONObject(ops.counterCall("naxa_counter_payment_prepare",
                    JSONObject().put("p_vente", sale).put("p_canal", selected)))
                quote = ExpressPaymentQuote.from(raw, sale, ops.scopeId(), amount, selected)
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                notice = "Préparation indisponible. Vérifiez la caisse avant tout paiement."
            } finally { pending = false }
        }
    }
    AlertDialog(onDismissRequest = { if (!pending) onClose() },
        title = { Text("Règlement Mobile Money") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("$amount FCFA", style = MaterialTheme.typography.headlineSmall)
                Text("Vérification du bénéficiaire marchand et de l'éligibilité au paiement.")
                OutlinedButton({ prepare("mtn_momo") }, enabled = !pending,
                    modifier = Modifier.fillMaxWidth()) { Text("MTN MoMo") }
                OutlinedButton({ prepare("orange_money") }, enabled = !pending,
                    modifier = Modifier.fillMaxWidth()) { Text("Orange Money") }
                if (pending) LinearProgressIndicator(Modifier.fillMaxWidth())
                quote?.let { checked ->
                    checked.merchantName?.let { Text("Bénéficiaire : $it") }
                    Text(if (checked.merchantName == null)
                        "Aucun compte marchand actif pour cet opérateur."
                        else "QR non disponible : la confirmation de règlement au comptoir doit être raccordée.",
                        color = MaterialTheme.colorScheme.error)
                    Text("Ne payez pas cette vente par ce parcours. Aucun débit ni reçu n'a été déclenché.")
                }
                notice?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClose, enabled = !pending) { Text("Retour au règlement") } })
}
