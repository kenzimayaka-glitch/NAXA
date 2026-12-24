package cm.naxa.app

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.time.Instant
import kotlinx.coroutines.delay

internal fun counterToken(raw:String):String? =
    raw.trim().takeIf { it.matches(Regex("NAXA-POS:[a-f0-9]{64}")) }?.substringAfter(":")

internal fun checkedCounterClientQuote(q:JSONObject):JSONObject = q.apply {
    require(isNaxaUuid(getString("id")) && getLong("amount") in 1L..Int.MAX_VALUE.toLong() && getString("currency")=="XAF")
    require(getString("channel") in setOf("orange_money","mtn_momo") && getString("merchant_code").matches(Regex("[0-9]{6}")))
    require(getString("merchant_name").isNotBlank())
    Instant.parse(getString("expires_at"))
}
internal fun counterQuoteMayOpenDialler(q:JSONObject,now:Instant):Boolean = runCatching {
    checkedCounterClientQuote(q).getBoolean("may_initiate_payment") && Instant.parse(q.getString("expires_at")).isAfter(now)
}.getOrDefault(false)

@Composable internal fun CounterClientPayment(ops:NativeOperations,back:()->Unit) {
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    val repo=remember(ops){NativePatientOrderActionsRepository(ops.auth)}
    var code by remember(ops){mutableStateOf("")}
    var quote by remember(ops){mutableStateOf<JSONObject?>(null)}
    var sms by remember(ops){mutableStateOf("")}
    var busy by remember(ops){mutableStateOf(false)}
    var dialAttempted by remember(ops){mutableStateOf(false)}
    var clock by remember(ops){mutableStateOf(Instant.now())}
    var paymentStatus by remember(ops){mutableStateOf("claimed")}
    var notice by remember(ops){mutableStateOf("")}
    fun perform(block:suspend()->Unit) {
        if(busy)return
        busy=true
        scope.launch {
            try{block()}catch(e:CancellationException){throw e}catch(_:Exception){notice="Vérification indisponible. Ne payez pas une seconde fois."}
            finally{busy=false}
        }
    }
    LaunchedEffect(ops){
        while(true){clock=Instant.now();delay(1000)}
    }
    LaunchedEffect(ops){
        perform{
            val existing=ops.send("naxa_counter_qr_recover_qa",JSONObject().put("p_sale",JSONObject.NULL))
            if(existing.trim()!="null"){quote=checkedCounterClientQuote(JSONObject(existing));paymentStatus=requireNotNull(quote).optString("status","claimed");dialAttempted=paymentStatus!="claimed"}
        }
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        TextButton(back){Text(ui("Fermer"))}
        Text(ui("Payer au comptoir"),style=MaterialTheme.typography.headlineMedium)
        if(quote==null){
            Button({
                try {
                    GmsBarcodeScanning.getClient(context,GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build())
                        .startScan().addOnSuccessListener{scan->code=scan.rawValue.orEmpty()}
                        .addOnFailureListener{notice="Scanner indisponible. Réessayez."}
                }catch(_:Exception){notice="Scanner indisponible."}
            },enabled=!busy){Text("Scanner le QR de caisse")}
            if(counterToken(code)!=null){
                Text("Autoriser le rattachement de ce panier à votre compte. Aucun débit ne sera déclenché.")
                Button({perform{
                    quote=checkedCounterClientQuote(JSONObject(ops.send("naxa_counter_qr_claim_qa",JSONObject().put("p_token",counterToken(code)).put("p_consent",true))))
                    paymentStatus="claimed";dialAttempted=false;code=""
                }},enabled=!busy){Text("Autoriser et lire le montant")}
            }
        }
        quote?.let{q->
            val amount=q.getLong("amount")
            val channel=q.getString("channel")
            Text("$amount FCFA",style=MaterialTheme.typography.headlineSmall)
            Text("Bénéficiaire : "+q.getString("merchant_name"))
            Text("Vérifiez le montant sur votre téléphone avant de valider chez l'opérateur.")
            val merchant=q.optString("merchant_code")
            val dial=when(channel){"mtn_momo"->"tel:*126*4*$merchant*$amount%23";"orange_money"->"tel:%23150*47%23";else->null}
            val canOpen=!dialAttempted && paymentStatus=="claimed" && counterQuoteMayOpenDialler(q,clock) && dial!=null
            if(canOpen) Button({
                // A durable server marker precedes the user's external dialler action. Never re-open on ambiguity.
                dialAttempted=true
                perform{
                    val started=ops.send("naxa_counter_qr_start_qa",JSONObject().put("p_intent",q.getString("id"))).trim()
                    if(started!="true"){notice="Ouverture déjà enregistrée ou indisponible. Ne payez pas une seconde fois.";return@perform}
                    paymentStatus="payment_started"
                    if(!counterQuoteMayOpenDialler(q,Instant.now())){notice="Intention expirée. Vérifiez avec la caisse.";return@perform}
                    context.startActivity(Intent(Intent.ACTION_DIAL,Uri.parse(requireNotNull(dial))))
                }
            },enabled=!busy){Text("Ouvrir le composeur Mobile Money")}
            else if(paymentStatus!="settled") Text("Règlement déjà amorcé, à vérifier ou intention expirée. Ne payez pas une seconde fois.")
            if(channel=="orange_money" && canOpen) Text("Code marchand : $merchant. Montant : $amount FCFA.")
            OutlinedTextField(sms,{sms=it.take(8000)},label={Text("Coller le SMS de débit reçu")},modifier=Modifier.fillMaxWidth())
            Text("Le SMS sert uniquement à vérifier ce paiement. Il ne confirme pas à lui seul le règlement.")
            Button({perform{
                val evidence=repo.counterProof(q.getString("id"),channel,sms)
                val status=evidence.getString("status")
                require(status in setOf("waiting_merchant","paired_review_not_paid","already_paired_review"))
                paymentStatus=if(status=="waiting_merchant")status else "paired_review"
                dialAttempted=true
                sms=""
                notice="Preuve enregistrée. Attendez la vérification par la caisse."
            }},enabled=!busy&&sms.isNotBlank()&&paymentStatus !in setOf("settled","paired_review","expired","cancelled")&&runCatching{Instant.parse(q.getString("expires_at")).isAfter(clock)}.getOrDefault(false)){Text("Partager volontairement le SMS")}
            OutlinedButton({perform{
                repo.counterRefresh(q.getString("id"))
                val state=JSONObject(ops.send("naxa_counter_qr_status_qa",JSONObject().put("p_intent",q.getString("id"))))
                paymentStatus=state.getString("status");if(paymentStatus!="claimed")dialAttempted=true
                notice=when(paymentStatus){"settled"->"Encaissement confirmé par la caisse.";"paired_review"->"Preuves rapprochées. Ticket en attente de la caisse.";else->"Vérification en cours. Ne payez pas une seconde fois."}
            }},enabled=!busy){Text("Actualiser le règlement")}
        }
        if(busy)NaxaOperationProgress("Vérification du paiement…")
        NaxaOperationNotice(notice)
    }
}
