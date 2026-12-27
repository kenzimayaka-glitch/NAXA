package cm.naxa.naxahotel

import android.app.Application
import java.net.HttpURLConnection
import java.net.URI
import java.io.ByteArrayOutputStream
import java.io.IOException
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import androidx.compose.ui.semantics.*
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

// Only an in-process identity provider may install a session. Nothing comes from
// an exported activity, a deep link or persistent storage. All access decisions
// remain with the API. A cancelled or expired session cannot publish a late read.
internal class ReadSession(val endpoint: String, private val bearer: String, private val expiresAt: Long) {
    private val deadline = android.os.SystemClock.elapsedRealtime() +
        (expiresAt - System.currentTimeMillis()).coerceIn(0L, 86_400_000L)
    init {
        val uri = URI(endpoint)
        require((uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.rawUserInfo == null &&
            uri.rawPath.isNullOrEmpty() && uri.rawQuery == null && uri.rawFragment == null) ||
            (BuildConfig.DEBUG && endpoint == "http://127.0.0.1:17863"))
        require(bearer.length in 1..8192 && bearer.all { it.code in 33..126 && it != ',' })
        require(remaining() > 0)
    }
    @Volatile private var revoked = false
    fun revoke() { revoked = true }
    fun remaining(): Long = if (revoked) 0L else minOf(
        deadline - android.os.SystemClock.elapsedRealtime(), expiresAt - System.currentTimeMillis()
    ).coerceAtLeast(0L)

    fun post(path: String, payload: JSONObject): Pair<Int, JSONObject?> {
        if (remaining() == 0L) return 401 to null
        val connection = URI(endpoint + path).toURL().openConnection() as HttpURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.useCaches = false
            connection.connectTimeout = 6000
            connection.readTimeout = 8000
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Cache-Control", "no-store")
            connection.setRequestProperty("Authorization", "Bearer " + bearer)
            val bytes = payload.toString().toByteArray(Charsets.UTF_8)
            connection.setFixedLengthStreamingMode(bytes.size)
            connection.outputStream.use { it.write(bytes) }
            val status = connection.responseCode
            if (status != 200) return status to null
            if (!connection.contentType?.substringBefore(';')?.trim().equals("application/json", true))
                throw IOException("Invalid response type")
            val body = ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(4096)
                while (true) {
                    val count = input.read(buffer)
                    if (count == -1) break
                    if (count + body.size() > 262144) throw IOException("Response too large")
                    body.write(buffer, 0, count)
                }
            }
            if (remaining() == 0L) return 401 to null
            return status to JSONObject(body.toString("UTF-8"))
        } finally {
            connection.disconnect()
        }
    }
}


internal data class Stay(val arrival:String, val departure:String, val guests:Int) {
    init {
        require(arrival.length==10 && departure.length==10 && guests>0)
        require(ChronoUnit.DAYS.between(LocalDate.parse(arrival), LocalDate.parse(departure)) in 1L..366L)
    }
}
internal data class StayQuote(val stay:Stay,val amount:Long,val id:String,val confirmed:Boolean=false)
internal class RoomDesk(val roomId:String,private val organizationId:String,private val siteId:String,
                        private val connection:ReadSession) {
    // Retain only for this grant, never in saved-instance state or on disk.
    // An interrupted confirmation must reuse the same ID, even after recreation.
    val arrival = mutableStateOf("")
    val departure = mutableStateOf("")
    val guests = mutableStateOf("1")
    val lastQuote = mutableStateOf<StayQuote?>(null)
    val confirmationUncertain = mutableStateOf(false)
    fun close()=connection.revoke()
    suspend fun readReceipts(reference:String?=null):List<StayQuote> = withContext(Dispatchers.IO) {
        val request=JSONObject().put("action","receipts").put("organizationId",organizationId)
            .put("siteId",siteId).put("roomId",roomId)
        if(reference!=null)request.put("requestId",reference)
        val (status,body)=connection.post("/api/hotel/reservation",request)
        if(status==401 || status==403)ReservationSession.signOut(this@RoomDesk)
        require(status==200 && body!=null)
        for(key in listOf("organizationId","siteId","roomId")) require(body.get(key)==request.get(key))
        val list=body.getJSONArray("receipts")
        require(list.length()<=20)
        val seen=mutableSetOf<String>()
        List(list.length()){i->
            val row=list.getJSONObject(i)
            val id=row.get("bookingId") as String
            require(UUID.fromString(id).toString()==id && seen.add(id) && (reference==null||id==reference))
            val amount=row.get("baseTotal")
            require((amount is Long || amount is Int) && row.get("confirmed")==true && row.get("taxesIncluded")==false)
            val total=(amount as Number).toLong()
            require(total in 0..9007199254740991L)
            StayQuote(Stay(row.get("arrival") as String,row.get("departure") as String,row.get("guests") as Int),total,id,true)
        }
    }
    suspend fun check(stay: Stay) = exchange(stay,null)
    suspend fun confirm(quote: StayQuote): StayQuote? {
        require(!quote.confirmed)
        return exchange(quote.stay,quote)
    }
    private suspend fun exchange(stay: Stay,quote: StayQuote?): StayQuote? = withContext(Dispatchers.IO) {
        val data = JSONObject().put("organizationId",organizationId).put("siteId",siteId).put("roomId",roomId)
            .put("arrival",stay.arrival).put("departure",stay.departure).put("guests",stay.guests)
            .put("action",if (quote==null) "availability" else "confirm")
        if (quote!=null) data.put("requestId",quote.id).put("expectedTotal",quote.amount)
        val (status,body)=connection.post("/api/hotel/reservation",data)
        if(status==401 || status==403) ReservationSession.signOut(this@RoomDesk)
        if(status==409) return@withContext null
        require(status==200 && body!=null)
        for(key in listOf("organizationId","siteId","roomId","arrival","departure","guests"))
            require(body.get(key)==data.get(key))
        val amount=body.get("baseTotal")
        require(amount is Int || amount is Long)
        val number=(amount as Number).toLong()
        require(number in 0L..9007199254740991L && body.get("taxesIncluded")==false)
        if(quote==null) {
            require(body.get("status")=="available" && body.get("confirmed")==false)
            StayQuote(stay,number,UUID.randomUUID().toString())
        } else {
            require(body.get("status")=="committed" && body.get("bookingId")==quote.id &&
                number==quote.amount && body.get("confirmed")==true)
            quote.copy(confirmed=true)
        }
    }
}

// A separate booking grant is required. Permission to read tasks never grants room access.
internal object ReservationSession {
    private val state=MutableStateFlow<RoomDesk?>(null)
    val desk=state.asStateFlow()
    private val timer=CoroutineScope(SupervisorJob()+Dispatchers.Default)
    private var expiry:Job?=null
    @Synchronized fun signOut(previous:RoomDesk?=state.value) {
        if(state.value !== previous) return
        state.value?.close()
        state.value=null
        expiry?.cancel();expiry=null
    }
    @Synchronized fun useRoom(organization:String,site:String,room:String,token:String,until:Long,origin:String=BuildConfig.API_ORIGIN) {
        signOut()
        require(origin==BuildConfig.API_ORIGIN || (BuildConfig.DEBUG && origin=="http://127.0.0.1:17863"))
        require(listOf(organization,site,room).all { UUID.fromString(it).toString()==it })
        val access=ReadSession(origin,token,until)
        val active=RoomDesk(room,organization,site,access)
        state.value=active
        expiry=timer.launch { delay(access.remaining());signOut(active) }
    }
}

@Composable
internal fun ReservationScreen(desk: RoomDesk) {
    val en=androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language=="en"
    var start by desk.arrival
    var end by desk.departure
    var count by desk.guests
    var quote by desk.lastQuote
    var uncertain by desk.confirmationUncertain
    var pending by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf("") }
    var receipts by remember(desk){ mutableStateOf<List<StayQuote>?>(null) }
    val editable = !pending && !uncertain && quote?.confirmed!=true
    val scope=rememberCoroutineScope()
    fun reset(){quote=null;feedback="";receipts=null}
    val stay=runCatching{Stay(start,end,count.toInt())}.getOrNull()
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Text("SUITE by Naxa",modifier=Modifier.semantics { heading() }, style=MaterialTheme.typography.headlineMedium)
        Text((if(en)"Room " else "Chambre ")+desk.roomId,color=MaterialTheme.colorScheme.primary, style=MaterialTheme.typography.titleMedium)
        OutlinedTextField(start,{start=it.trim();reset()},label={Text(if(en)"Arrival (YYYY-MM-DD)" else "Arrivée (AAAA-MM-JJ)")},
            modifier=Modifier.fillMaxWidth().testTag("arrival"),enabled=editable,singleLine=true)
        OutlinedTextField(end,{end=it.trim();reset()},label={Text(if(en)"Departure (YYYY-MM-DD)" else "Départ (AAAA-MM-JJ)")},
            modifier=Modifier.fillMaxWidth().testTag("departure"),enabled=editable,singleLine=true)
        OutlinedTextField(count,{count=it.trim();reset()},label={Text(if(en)"Guests" else "Occupants")},modifier=Modifier.fillMaxWidth(),enabled=editable,singleLine=true)
        val current=quote
        if(current!=null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(current.amount.toString()+" FCFA · "+(if(en)"before taxes" else "hors taxes"), style = MaterialTheme.typography.titleLarge)
                    Text(if(current.confirmed)(if(en)"Confirmed · " else "Réservation confirmée · ")+current.id
                        else if(uncertain) (if(en)"Request ID · " else "Référence · ")+current.id
                        else if(en)"Available at last check. Room not held." else "Disponible au dernier contrôle. Chambre non bloquée.",
                        Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag(if(current.confirmed)"committed" else "quoted"))
                }
            }
        }
        if(uncertain && !pending) {
            Text(if(en)"Confirmation pending. Check the same request again before making another booking."
                else "Confirmation incertaine. Vérifiez cette même demande avant toute autre réservation.",
                color=MaterialTheme.colorScheme.error, modifier=Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("verify-receipt"))
        }
        if(current?.confirmed!=true) {
            Button(enabled=stay!=null && !pending,onClick={
                if(!pending && stay!=null) {
                    pending=true
                    receipts=null
                    feedback=""
                    if(current!=null) uncertain=true
                    scope.launch {
                        try {
                            quote=if(current==null)desk.check(stay) else desk.confirm(current)
                            uncertain=false
                            if(quote==null)feedback=if(en)"Room or price unavailable. Check again." else "Chambre ou tarif indisponible. Vérifiez à nouveau."
                        } catch(e:CancellationException){throw e}
                        catch(e:Exception){
                            if(!uncertain)feedback=if(en)"Cannot check availability. Try again." else "Vérification impossible. Réessayez."
                        }
                        finally {pending=false}
                    }
                }
            },modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("availability-action")) {
                Text(if(current==null){if(en)"Check availability" else "Vérifier la disponibilité"}
                    else if(uncertain) {if(en)"Retry the same confirmation" else "Relancer la même confirmation"}
                    else if(en)"Confirm this booking" else "Confirmer la réservation")
            }
        }
        if(current?.confirmed==true) {
            OutlinedButton(modifier=Modifier.fillMaxWidth().heightIn(min=48.dp), onClick={ reset();start="";end="";count="1" },enabled=!pending) {
                Text(if(en)"New stay" else "Nouveau séjour")
            }
        }
        if(current==null || uncertain) {
            OutlinedButton(enabled=!pending, modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("read-receipts"),onClick={
                if(!pending) {
                    pending=true
                    receipts=null
                    feedback=""
                    scope.launch {
                        try {
                            val found=desk.readReceipts(current?.id)
                            if(ReservationSession.desk.value!==desk)return@launch
                            if(current!=null && found.isNotEmpty()){
                                require(found.single()==current.copy(confirmed=true))
                                quote=found.single()
                                uncertain=false
                            } else receipts=found
                        } catch(e:CancellationException){throw e}
                        catch(e:Exception) { feedback=if(en)"Unable to verify receipts." else "Vérification des reçus indisponible." }
                        finally { pending=false }
                    }
                }
            }) { Text(if(uncertain) (if(en)"Check this receipt" else "Vérifier ce reçu")
                    else if(en)"My last 20 receipts for this room" else "Mes 20 derniers reçus pour cette chambre") }
            if(receipts?.isEmpty()==true)Text(if(en)"No confirmed receipt found." else "Aucun reçu confirmé trouvé.",
                modifier=Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("no-receipts"))
            receipts.orEmpty().forEach { item ->
                OutlinedButton(modifier=Modifier.fillMaxWidth().testTag("receipt-"+item.id),enabled=!pending,onClick={
                    start=item.stay.arrival;end=item.stay.departure;count=item.stay.guests.toString()
                    quote=item;receipts=null;feedback=""
                }) {
                    Column{
                        Text(item.stay.arrival+" – "+item.stay.departure)
                        Text(item.amount.toString()+" FCFA · "+if(en)"before taxes" else "hors taxes")
                        Text(item.id)
                    }
                }
            }
        }
        if(feedback.isNotEmpty())Text(feedback, modifier=Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color=MaterialTheme.colorScheme.error)
        OutlinedButton(modifier=Modifier.fillMaxWidth().heightIn(min=48.dp), onClick={ReservationSession.signOut(desk)}, enabled=!pending) {Text(if(en)"Close desk" else "Fermer la réception")}
    }
}
