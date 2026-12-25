package cm.naxa.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import android.graphics.Bitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.security.SecureRandom
import java.time.Instant
import kotlinx.coroutines.delay
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONObject

/** Validate the response belonging to this cashier's order, including the intent on every status read. */
internal object ExpressIntentPolicy {
    private val states = setOf("prepared","claimed","payment_started","waiting_merchant","paired_review","expired","cancelled","settled")

    fun sameAmount(row: JSONObject, total: Long): Boolean {
        val number = row.opt("amount") as? Number ?: return false
        return total > 0 && number.toString().toBigDecimalOrNull()?.compareTo(total.toBigDecimal()) == 0
    }

    fun details(row: JSONObject, sale: String, total: Long, channel: String? = null): Instant {
        require(isNaxaUuid(sale) && isNaxaUuid(row.getString("id")) && row.get("sale_id") == sale)
        require(sameAmount(row,total) && row.get("currency") == "XAF")
        require(row.get("channel") in setOf<Any>("mtn_momo","orange_money"))
        require(channel == null || row.get("channel") == channel)
        require((row.opt("merchant_name") as? String)?.isNotBlank() == true)
        return Instant.parse(row.getString("expires_at"))
    }

    fun state(row: JSONObject, id: String, sale: String, total: Long): String {
        require(isNaxaUuid(id) && row.get("id") == id && row.get("sale_id") == sale && sameAmount(row,total))
        return row.getString("status").also { require(it in states) }
    }
}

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
                ExpressIntentPolicy.sameAmount(row, expectedAmount) &&
                row.getString("currency") == "XAF" && row.getString("channel") == expectedChannel)
            val status = row.getString("status")
            require(status in setOf("provider_confirmation_required", "destination_unavailable"))
            // This native version has no provider-backed POS finalizer. Do not enable
            // a live QR from an arbitrary flag or expose a payment that cannot be reconciled.
            require(row.opt("settlement_available") == false)
            require(row.isNull("merchant_code"))
            val name = if (row.isNull("merchant_name")) null else row.getString("merchant_name")
            require(name == null || name.length in 2..120)
            require(status != "destination_unavailable" || name == null)
            return ExpressPaymentQuote(expectedSale, expectedPharmacy, expectedAmount, expectedChannel, name, null, false)
        }
    }
}


internal fun counterIntentQr(token:String):ImageBitmap {
    require(token.matches(Regex("[a-f0-9]{64}")))
    val matrix=QRCodeWriter().encode("NAXA-POS:"+token,BarcodeFormat.QR_CODE,384,384)
    val pixels=IntArray(384*384){p->if(matrix[p%384,p/384]) android.graphics.Color.BLACK else android.graphics.Color.WHITE}
    return Bitmap.createBitmap(pixels,384,384,Bitmap.Config.ARGB_8888).asImageBitmap()
}
@Composable
internal fun ExpressMobileMoneyDialog(ops: NativeOperations, sale: String, amount: Long,
                                      onClose: () -> Unit, onSettled:(String)->Unit={}) {
    key(ops.profile.userId, sale, amount) {
        ExpressIntentDialog(ops, sale, amount, onClose, onSettled)
    }
}
@Composable
private fun ExpressIntentDialog(ops: NativeOperations, sale: String, amount: Long,
                                onClose: () -> Unit, onSettled: (String) -> Unit) {
    val scope=rememberCoroutineScope()
    var reconciled by remember { mutableStateOf(false) }
    val repo=remember(ops){NativePatientOrderActionsRepository(ops.auth)}
    var intent by remember(sale){mutableStateOf<JSONObject?>(null)}
    var qr by remember(sale){mutableStateOf<ImageBitmap?>(null)}
    var pending by remember(sale){mutableStateOf(false)}
    var notice by remember(sale){mutableStateOf("")}
    var state by remember(sale){mutableStateOf("prepared")}
    var clock by remember(sale){mutableStateOf(Instant.now())}
    LaunchedEffect(sale){while(true){clock=Instant.now();delay(1000)}}
    fun run(block:suspend()->Unit){
        if(pending)return
        pending=true
        notice=""
        scope.launch{
            try{block()}catch(e:CancellationException){throw e}catch(_:Exception){notice="Vérification indisponible. Ne relancez pas le paiement."}
            finally{pending=false}
        }
    }
    fun prepare(channel:String)=run{
        val token=ByteArray(32).apply{SecureRandom().nextBytes(this)}.joinToString(""){"%02x".format(it.toInt() and 255)}
        val q=JSONObject(ops.send("naxa_counter_qr_prepare_qa",JSONObject().put("p_sale",sale).put("p_channel",channel).put("p_token",token)))
        require(ExpressIntentPolicy.details(q,sale,amount,channel).isAfter(Instant.now()))
        intent=q;qr=counterIntentQr(token)
        notice="À scanner dans le compte client NAXA+. Ce QR ne déclenche aucun débit."
    }
    fun recover(){
        run{
            val raw=ops.send("naxa_counter_qr_recover_qa",JSONObject().put("p_sale",sale))
            if(raw.trim()!="null"){
                val q=JSONObject(raw)
                ExpressIntentPolicy.details(q,sale,amount)
                state=ExpressIntentPolicy.state(q,q.getString("id"),sale,amount)
                if(state!="prepared")intent=q
                if(state=="settled")onSettled(q.getString("channel"))
            }
            reconciled=true
        }
    }
    LaunchedEffect(sale) { recover() }
    AlertDialog(onDismissRequest={if(!pending)onClose()},
        title={Text("Règlement Mobile Money")},
        text={Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement=Arrangement.spacedBy(10.dp)){
            Text("$amount FCFA",style=MaterialTheme.typography.headlineSmall)
            if(!reconciled){
                OutlinedButton({recover()},enabled=!pending){Text("Vérifier la vente en cours")}
            } else if(intent==null){
                OutlinedButton({prepare("mtn_momo")},enabled=!pending,modifier=Modifier.fillMaxWidth()){Text("MTN MoMo")}
                OutlinedButton({prepare("orange_money")},enabled=!pending,modifier=Modifier.fillMaxWidth()){Text("Orange Money")}
            }
            intent?.let{q->
                Text("Bénéficiaire : "+q.getString("merchant_name"))
                val valid=runCatching{Instant.parse(q.getString("expires_at")).isAfter(clock)}.getOrDefault(false)
                if(valid && state=="prepared") qr?.let{Image(it,contentDescription="QR de rattachement au paiement",modifier=Modifier.fillMaxWidth().heightIn(max=190.dp))}
                if(!valid&&state!="settled") Text("Intention expirée. Aucun nouveau débit ; vérifier avec le client.")
                OutlinedButton({run{
                    repo.counterRefresh(q.getString("id"))
                    val checked=JSONObject(ops.send("naxa_counter_qr_status_qa",JSONObject().put("p_intent",q.getString("id"))))
                    state=ExpressIntentPolicy.state(checked,q.getString("id"),sale,amount)
                    if(state=="settled"){onSettled(q.getString("channel"));return@run}
                    notice=if(state=="paired_review")"Preuves rapprochées. Enregistrer le ticket." else "Paiement en vérification."
                    if(state!="prepared")qr=null
                }},enabled=!pending){Text("Vérifier le règlement")}
                if(valid&&state=="paired_review")Button({run{
                    require(ExpressIntentPolicy.details(q,sale,amount).isAfter(Instant.now()))
                    val id=q.getString("id")
                    val payment=ops.send("naxa_counter_qr_finalize_qa",JSONObject().put("p_intent",id)).trim().trim('"')
                    require(isNaxaUuid(payment))
                    val checked=JSONObject(ops.send("naxa_counter_qr_status_qa",JSONObject().put("p_intent",id)))
                    require(ExpressIntentPolicy.state(checked,id,sale,amount)=="settled")
                    state="settled"
                    qr=null
                    onSettled(q.getString("channel"))
                }},enabled=!pending){Text("Finaliser et ouvrir le reçu")}
            }
            if(pending)NaxaOperationProgress("Vérification du règlement…")
            NaxaOperationNotice(notice)
        }},
        confirmButton={TextButton(onClose,enabled=!pending){Text(ui("Fermer"))}})
}
