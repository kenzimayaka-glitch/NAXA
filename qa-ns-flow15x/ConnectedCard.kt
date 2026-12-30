package cm.naxa.naxaservices

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import cm.naxa.naxaservices.auth.*
import cm.naxa.naxaservices.data.ServiceCard
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.util.UUID
import kotlinx.coroutines.*
import org.json.JSONObject

internal class CardBridge(
    private val auth:AuthSession,private val site:String,private val program:String,
    private val send:suspend (JSONObject,String)->JSONObject
) {
    private suspend fun post(action:String,card:String?=null,source:String?=null,cycle:Long?=null):JSONObject {
        val user=auth.account
        require(!auth.requirePasswordChange && auth.accessToken.isNotBlank() &&
            ServiceCard.allowed(user.roleCode,user.organizationId,user.activeSiteIds,site,true) &&
            user.cardGrants.any { it.key.startsWith("$site:") && it.value==program } && ServiceCard.read(program)==program)
        val body=JSONObject().put("app","naxa-services").put("action",action)
            .put("org",user.organizationId).put("site",site).put("program",program)
        if(card!=null)body.put("card",requireNotNull(ServiceCard.read(card)))
        if(source!=null){
            ServiceCard.credit(user.organizationId,site,program,source)
            body.put("kind",source.substringBefore(':')).put("source",source.substringAfter(':')).put("confirm",true)
        }
        if(cycle!=null){
            require(cycle>0)
            val key="services:reward:v1:$site:$program:$card:$cycle"
            body.put("cycle",cycle.toString()).put("request",UUID.nameUUIDFromBytes(key.toByteArray()).toString()).put("confirm",true)
        }
        val result=send(body,auth.accessToken)
        if(card!=null){
            require(result.getString("card")==ServiceCard.read(card))
            validateCardView(result)
        }
        return result
    }
    suspend fun poster():String {
        val link=post("poster").getString("url")
        val token=link.removePrefix("https://services.naxa.cm/card/#")
        require(token!=link && ServiceCard.read(token)==token)
        return link
    }
    suspend fun read(card:String)=post("read",card)
    suspend fun earn(card:String,source:String)=post("earn",card,source)
    suspend fun redeem(card:String,cycle:Long)=post("redeem",card,cycle=cycle)
}

private fun JSONObject.counter(field:String):Long {
    val raw=get(field)
    require(raw is String || raw is Long || raw is Int)
    return requireNotNull(raw.toString().toLongOrNull()).also { require(it>=0) }
}

// An unavailable or inconsistent reply must never expose a reward button.
private fun validateCardView(view:JSONObject) {
    for(field in listOf("brand","site","program","benefit"))require((view.get(field) as? String)?.isNotBlank()==true)
    require(view.get("reminders") is Boolean && view.counter("target")>0)
    require(view.counter("used")<Long.MAX_VALUE)
    val delta=view.counter("cumulative")/view.counter("target")-view.counter("used")
    require(view.counter("available")==maxOf(0L,delta) && view.counter("review")==maxOf(0L,-delta))
    val rows=view.getJSONArray("history")
    require(rows.length()<=20)
    for(i in 0 until rows.length()){
        val row=rows.getJSONObject(i)
        val kind=row.getString("kind")
        require(kind in setOf("earn","reverse","used"))
        require((row.counter("amount")==0L)==(kind=="used"))
        java.time.Instant.parse(row.getString("stamp"))
    }
}

@Composable
private fun CardHistory(view:JSONObject) {
    val locale=LocalConfiguration.current.locales[0]
    val dates=remember(locale){java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM,java.text.DateFormat.SHORT,locale)}
    val amounts=remember(locale){java.text.NumberFormat.getIntegerInstance(locale)}
    val rows=view.getJSONArray("history")
    Text(localizedArabic("آخر العمليات","Dernières opérations","Recent activity","Golle cakkitiiɗe"),
        Modifier.semantics { heading() },style=MaterialTheme.typography.titleMedium)
    if(rows.length()==0)Text(localizedArabic("لا توجد عمليات بعد","Aucune opération pour le moment","No activity yet","Alaa golle tawo"))
    for(i in 0 until rows.length()){
        val row=rows.getJSONObject(i)
        val kind=row.getString("kind")
        val label=when(kind){
            "earn"->localizedArabic("عملية مؤهلة","Opération créditée","Credit recorded","Ɓeydaama")
            "reverse"->localizedArabic("تصحيح","Régularisation","Correction","Feewnitam")
            else->localizedArabic("مكافأة مستخدمة","Avantage utilisé","Reward used","Njariñ huutoraama")
        }
        val date=dates.format(java.util.Date.from(java.time.Instant.parse(row.getString("stamp"))))
        Column(Modifier.fillMaxWidth().testTag("card-row-$i").semantics(mergeDescendants=true) {}.padding(vertical=6.dp)){
            Text(label,style=MaterialTheme.typography.titleSmall)
            Text(date,style=MaterialTheme.typography.bodyMedium)
            if(kind!="used")Text("\u2066"+amounts.format(row.counter("amount"))+" XAF\u2069")
        }
    }
}

internal fun posterBitmap(url:String):android.graphics.Bitmap {
    val matrix=QRCodeWriter().encode(url,BarcodeFormat.QR_CODE,480,480)
    return android.graphics.Bitmap.createBitmap(IntArray(480*480){i->if(matrix[i%480,i/480]) -16777216 else -1},
        480,480,android.graphics.Bitmap.Config.ARGB_8888)
}

@Composable
internal fun ConnectedCard(session:AuthSession,site:String,program:String,sources:List<Pair<String,String>>,
                           transport:(suspend (JSONObject,String)->JSONObject)?=null){
    val context=LocalContext.current
    val bridge=remember(session,site,program){CardBridge(session,site,program,transport?:AuthApi(context)::connectedCard)}
    val scope=rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var snapshot by remember { mutableStateOf<JSONObject?>(null) }
    var poster by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<String?>(null) }
    var success by remember { mutableStateOf(false) }
    val read=localizedArabic("تحديث البطاقة","Actualiser la carte","Refresh card","Hesɗitin kartal")
    val join=localizedArabic("رمز الانضمام دون حساب","QR d’adhésion sans compte","Join QR without account","QR naatugol alaa konte")
    val earn=localizedArabic("تسجيل العملية","Créditer","Credit","Ɓeydu")
    val redeem=localizedArabic("استخدام المكافأة","Utiliser l’avantage","Use reward","Huutoro njariñ")
    val confirmLabel=localizedArabic("تأكيد","Confirmer","Confirm","Tabbitin")
    val dismissLabel=localizedArabic("إلغاء","Annuler","Cancel","Haaytu")
    val focus=androidx.compose.ui.platform.LocalFocusManager.current
    val status=Modifier.semantics { liveRegion=LiveRegionMode.Polite }
    val control=Modifier.fillMaxWidth().heightIn(min=48.dp)
    fun reset(){snapshot=null;poster=null;pending=null;success=false;error=false}
    fun perform(block:suspend ()->Unit){
        if(busy)return
        focus.clearFocus()
        busy=true
        reset()
        scope.launch {
            try{ block();success=true }
            catch(e:CancellationException){throw e}
            catch(_:Exception){reset();error=true}
            finally{busy=false}
        }
    }
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)){
        Text(localizedArabic("البطاقة المتصلة","Carte connectée","Connected card","Kartal seŋaangal"),style=MaterialTheme.typography.titleLarge)
        OutlinedButton({perform{poster=bridge.poster()}},control,enabled=!busy){Text(join)}
        poster?.let { url->
            Image(remember(url){posterBitmap(url).asImageBitmap()},join,Modifier.size(240.dp))
            androidx.compose.foundation.text.selection.SelectionContainer { Text(url) }
        }
        OutlinedTextField(input,{reset();input=it.take(48)},Modifier.fillMaxWidth().testTag("card-input"),enabled=!busy,
            label={Text(localizedArabic("معرّف البطاقة","Identifiant de carte","Card ID","Innde kartal"))},singleLine=true)
        CardCamera(!busy){value->if(!busy){reset();input=value.orEmpty();error=value==null}}
        Button({perform{snapshot=bridge.read(input)}},control.testTag("card-fetch"),enabled=!busy&&ServiceCard.read(input)!=null){Text(read)}
        if(busy){
            val loading=localizedArabic("جارٍ التحقق من البطاقة","Vérification de la carte","Checking card","Ƴeewtagol kartal")
            LinearProgressIndicator(status.fillMaxWidth().semantics { contentDescription=loading })
            Text(loading)
        }
        if(error)Text(localizedArabic("تعذّر التحقق. حدّث البطاقة قبل المحاولة.","Vérification impossible. Actualisez avant de réessayer.","Unable to verify. Refresh before retrying.","Hesɗitin kartal, fuɗɗito."),status.testTag("card-invalid"),color=MaterialTheme.colorScheme.error)
        if(snapshot?.optBoolean("pendingApproval")==true) Text(localizedArabic(
            "يجب أن يحدّث صاحب البطاقة الصفحة ويؤكد الإيصال ثم أعد تسجيل العملية.",
            "Aucun point ajouté. Le titulaire doit actualiser sa carte et confirmer son reçu. Relancez ensuite le crédit.",
            "No points added. Ask the holder to refresh the card and confirm the receipt, then retry.",
            "Puwane ɓeydaaka. Hesɗitin kartal, tabbitin seedamfaagu, fuɗɗito."),status)
        else if(success)Text(localizedArabic("تم التحديث","Vue actualisée","Updated","Hesɗitinaama"),status)
        snapshot?.let { d->
            val card=d.optString("card")
            val cycle=d.optLong("used")+1
            Text(d.optString("brand")+" · "+d.optString("site")+" · "+d.optString("program"))
            Text(localizedArabic("المجموع","Cumul","Total","Denndaangal")+" "+d.optString("cumulative")+" / "+d.optString("target"))
            Text(d.optString("benefit")+" · "+localizedArabic("المتاح","Disponibles","Available","Woodi")+" "+d.optString("available"))
            Text(localizedArabic("المستخدم","Utilisés","Used","Kuutoraaɗi")+" "+d.optString("used")+" · "+localizedArabic("للمراجعة","À régulariser","Review","Ƴeew")+" "+d.optString("review"))
            Text(if(d.optBoolean("reminders")) localizedArabic("التذكير مفعّل","Rappels actifs","Reminders enabled","Siftinol udditii")
                 else localizedArabic("التذكير متوقف","Rappels inactifs","Reminders off","Siftinol dartii"))
            if(sources.isEmpty()) Text(localizedArabic("لا توجد عملية مؤهلة هنا","Aucune opération éligible ici","No eligible transaction here","Alaa golle ɗe jaɓaa"),color=MaterialTheme.colorScheme.onSurfaceVariant)
            for((src,title) in sources)OutlinedButton({pending=src},control){Text("$earn · $title")}
            if(d.optLong("available")>0)Button({pending="reward"},control){Text(redeem)}
            CardHistory(d)
            LaunchedEffect(pending,sources){
                val requested=pending
                if(requested!=null && requested!="reward" && sources.none{it.first==requested})pending=null
            }
            val chosen=pending
            if(chosen!=null && (chosen=="reward"||sources.any{it.first==chosen})){
                AlertDialog(onDismissRequest={pending=null},title={Text(if(chosen=="reward")redeem else earn)},
                    text={Text(if(chosen=="reward")d.optString("benefit") else sources.first{it.first==chosen}.second)},
                    confirmButton={TextButton({perform{snapshot=if(chosen=="reward")bridge.redeem(card,cycle) else bridge.earn(card,chosen)}},modifier=Modifier.heightIn(min=48.dp)){
                        Text(confirmLabel)}},
                    dismissButton={TextButton({pending=null},modifier=Modifier.heightIn(min=48.dp)){Text(dismissLabel)}})
            }
        }
    }
}
