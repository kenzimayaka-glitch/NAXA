package cm.naxa.app

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

// Reject truncation, coercion of arbitrary JSON and overflow before a basket can be replayed.
private fun JSONObject.exactCounterLong(key: String): Long {
    val n = get(key)
    require(n is Number || n is String)
    val token = n.toString()
    require(token.length in 1..64 && token.matches(Regex("[0-9]+(?:[.]0+)?")))
    return token.substringBefore('.').toLong()
}

/** Only a confirmed, scoped server draft can seed an offline journal. No offline sale or receipt. */
internal data class ExpressOfflineCheckpoint(
    val sessionId: String, val saleId: String, val fingerprint: String, val confirmedTotal: Long
) {
    companion object {
        fun of(state: CounterState): ExpressOfflineCheckpoint? {
            val session = state.session ?: return null
            val draft = state.draft ?: return null
            val sessionId = session.getString("id")
            val saleId = draft.getString("id")
            require(isNaxaUuid(sessionId) && isNaxaUuid(saleId))
            val total = draft.exactCounterLong("total_net")
            require(total >= 0)
            val lines = draft.getJSONArray("vente_lignes")
            val canonical = (0 until lines.length()).map {
                val row = lines.getJSONObject(it)
                val product = row.getString("produit_id")
                val qty = row.exactCounterLong("quantite").also { require(it <= Int.MAX_VALUE) }
                val amount = row.exactCounterLong("total_ligne")
                require(isNaxaUuid(product) && qty > 0 && amount >= 0)
                "$product:$qty:$amount"
            }.sorted().joinToString("|")
            val raw = "$sessionId|$saleId|$total|" + draft.optString("client_id") + "|" + canonical
            val hash = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it.toInt() and 255) }
            return ExpressOfflineCheckpoint(sessionId, saleId, hash, total)
        }
    }
}

internal data class ExpressOfflineJournal(
    val checkpoint: ExpressOfflineCheckpoint,
    val codes: List<String> = emptyList(),
    // Written BEFORE the non-idempotent RPC. It can never be retried automatically.
    val attempted: Boolean = false
) {
    init {
        require(isNaxaUuid(checkpoint.sessionId) && isNaxaUuid(checkpoint.saleId))
        require(checkpoint.fingerprint.matches(Regex("[0-9a-f]{64}")) && checkpoint.confirmedTotal >= 0)
        require(codes.size <= CAPACITY && codes.all { it.isNotBlank() && it.length <= 512 })
        require(!attempted || codes.isNotEmpty())
    }
    fun append(code: String): ExpressOfflineJournal {
        require(!attempted && codes.size < CAPACITY)
        val cleaned = code.trim()
        require(cleaned.isNotBlank() && cleaned.length <= 512)
        return copy(codes = codes + cleaned)
    }
    fun begin(): ExpressOfflineJournal {
        require(!attempted && codes.isNotEmpty())
        return copy(attempted = true)
    }
    fun reject(): ExpressOfflineJournal {
        require(!attempted && codes.isNotEmpty())
        return copy(codes = codes.drop(1))
    }
    fun confirmed(next: ExpressOfflineCheckpoint): ExpressOfflineJournal {
        require(attempted && next.saleId == checkpoint.saleId && next.sessionId == checkpoint.sessionId)
        return ExpressOfflineJournal(next, codes.drop(1))
    }
    fun matches(state: CounterState): Boolean = checkpoint == ExpressOfflineCheckpoint.of(state)
    fun encode(): String = JSONObject().put("v", 1).put("session", checkpoint.sessionId)
        .put("sale", checkpoint.saleId).put("hash", checkpoint.fingerprint).put("total", checkpoint.confirmedTotal)
        .put("attempted", attempted).put("codes", JSONArray(codes)).toString()
    companion object {
        const val CAPACITY = 100
        fun decode(raw: String): ExpressOfflineJournal {
            val j = JSONObject(raw)
            require(j.get("v") == 1)
            val entries = j.getJSONArray("codes")
            require(entries.length() <= CAPACITY)
            return ExpressOfflineJournal(
                ExpressOfflineCheckpoint(j.getString("session"), j.getString("sale"), j.getString("hash"), j.exactCounterLong("total")),
                (0 until entries.length()).map { entries.get(it) as String }, j.get("attempted") as Boolean
            )
        }
    }
}

/** All mutations and payment preparation wait for a healthy, reconciled local journal. */
internal fun expressCounterReady(healthy: Boolean, journal: ExpressOfflineJournal?): Boolean =
    healthy && journal?.attempted != true && journal?.codes.orEmpty().isEmpty()

internal fun expressOfflinePreference(owner: String, pharmacy: String, till: String): String {
    require(listOf(owner, pharmacy, till).all(::isNaxaUuid))
    return "naxa.express.queue.v1.$owner.$pharmacy.$till"
}

internal interface ExpressOfflinePreferences {
    fun read(name: String): String?
    fun write(name: String, value: String)
    fun remove(name: String)
}

/** Reuses the existing Android Keystore AEAD store; AAD binds each record to owner/pharmacy/till. */
internal class ExpressOfflineStore(private val prefs: ExpressOfflinePreferences, private val key: String) {
    constructor(context: Context, owner: String, pharmacy: String, till: String) :
        this(SecureTokenStore(context).let { secure ->
            object : ExpressOfflinePreferences {
                override fun read(name: String) = secure.preference(name)
                override fun write(name: String, value: String) = secure.sealPreference(name, value)
                override fun remove(name: String) = secure.removePreference(name)
            }
        }, expressOfflinePreference(owner, pharmacy, till))

    fun load(): ExpressOfflineJournal? = prefs.read(key)?.let(ExpressOfflineJournal::decode)
    fun save(journal: ExpressOfflineJournal?) {
        if (journal == null) prefs.remove(key) else prefs.write(key, journal.encode())
    }
}

/** No claim of a payment, stock movement, or price for unverified codes. */
@Composable
internal fun ExpressOfflinePanel(
    journal: ExpressOfflineJournal,
    busy: Boolean,
    onCode: (String) -> Unit,
    onSync: () -> Unit,
    onClose: () -> Unit,
    onDiscard: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Ticket express · lectures en attente", style = MaterialTheme.typography.titleMedium)
        Text("Dernier total confirmé : ${journal.checkpoint.confirmedTotal} FCFA")
        Text("${journal.codes.size} lecture(s) locale(s), non ajoutée(s) au total confirmé.")
        Text("Les prix et disponibilités seront vérifiés auprès de la pharmacie. Aucun règlement hors connexion.")
        if (journal.attempted) {
            Text("Un ajout a pu atteindre le serveur. Ne rescanez pas ce produit. Vérifiez le panier réel avant d’écarter les lectures locales.",
                color = MaterialTheme.colorScheme.error)
        } else {
            val enabled = !busy && journal.codes.size < ExpressOfflineJournal.CAPACITY
            if (enabled) ExpressLiveCamera(enabled = true, onCode = onCode, modifier = Modifier.fillMaxWidth().height(190.dp), allowScannerFallback = false)
            OutlinedTextField(input, { input = it.take(512) }, enabled = enabled, singleLine = true,
                label = { Text("Code-barres en attente") }, modifier = Modifier.fillMaxWidth())
            OutlinedButton({ val code = input; onCode(code); input = "" },
                enabled = enabled && input.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Garder la lecture") }
            Button(onSync, enabled = !busy && journal.codes.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                Text("Vérifier et transmettre")
            }
        }
        if (journal.codes.isNotEmpty()) OutlinedButton(onDiscard, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Text("Écarter les lectures locales")
        }
        if (journal.attempted) Text("La lecture incertaine n’est jamais renvoyée automatiquement.")
        if (journal.codes.isEmpty()) TextButton(onClose, enabled = !busy) { Text("Fermer les lectures locales") }
    }
}
