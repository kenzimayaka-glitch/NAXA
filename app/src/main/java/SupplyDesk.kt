package cm.naxa.btp

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.math.BigDecimal

private enum class SupplyEvent(val title: String, vararg val labels: String) {
    ORDER("Commande|Order", "Code ligne|Line ID", "Article|Item", "Unité|Unit", "Fournisseur|Supplier",
        "Quantité commandée|Ordered quantity", "Prix unitaire XAF|Unit price XAF", "Proposition éventuelle|Proposal if any"),
    RECEIVE("Livraison|Delivery", "Ligne du bordereau|Delivery line", "Code ligne commandée|Order line",
        "Livré|Delivered", "Accepté|Accepted", "Preuve de livraison|Delivery evidence", "Motif si écart|Reason if disputed"),
    RETURN("Retour|Return", "Bon de retour|Return ID", "Ligne du bordereau|Delivery line",
        "Fournisseur|Supplier", "Retour du disponible|From accepted", "Retour de quarantaine|From quarantine",
        "Motif|Reason", "Preuve du retour|Return evidence"),
    CREDIT("Avoir|Credit note", "Ligne d’avoir|Credit note line", "Bon de retour|Return ID",
        "Fournisseur|Supplier", "Quantité créditée|Credited quantity", "Montant XAF|Amount XAF"),
    ISSUE("Sortie|Issue", "Ligne du bon de sortie|Issue line", "Ligne du bordereau|Delivery line",
        "Quantité sortie|Issued quantity", "Tâche ou zone du bon|Task or zone on slip",
        "Code imputé|Charged code", "Coût imputé XAF|Allocated cost XAF"),
    NEED("Seuil|Threshold", "Code proposition|Proposal ID", "Article|Item", "Seuil bas|Low threshold",
        "Niveau cible|Target level"),
    YES("Avis favorable|Positive review", "Code proposition|Proposal ID", "Décideur|Reviewer", "Référence de décision|Decision record"),
    NO("Avis négatif|Negative review", "Code proposition|Proposal ID", "Décideur|Reviewer", "Référence de décision|Decision record")
}

private fun String.supplyText(en: Boolean) = if (en) substringAfter('|') else substringBefore('|')
private val zeroSupply = BigDecimal.ZERO
private fun BigDecimal.displaySupply() = stripTrailingZeros().toPlainString()
private data class SupplyLine(val item: String, val unit: String, val vendor: String,
    var due: BigDecimal, val price: BigDecimal)
private data class SupplyLot(val line: SupplyLine, var usable: BigDecimal, var held: BigDecimal)
private data class SupplyReturn(val line: SupplyLine, var pending: BigDecimal)
private data class SupplyNeed(val item: String, val quantity: BigDecimal, var state: SupplyEvent)

internal data class SupplyReading(
    val remaining: Map<String, BigDecimal>,
    val usable: Map<String, BigDecimal>,
    val held: Map<String, BigDecimal>,
    val outstanding: Map<String, BigDecimal>,
    val costs: Map<String, BigDecimal>,
    val proposals: Map<String, BigDecimal>
)

// All counts are reconstructed from this local reconciliation register alone.
internal fun replaySupply(history: List<List<String>>, english: Boolean = false): SupplyReading {
    val lines = linkedMapOf<String, SupplyLine>()
    val lots = linkedMapOf<String, SupplyLot>()
    val returns = linkedMapOf<String, SupplyReturn>()
    val costs = linkedMapOf<String, BigDecimal>()
    val needs = linkedMapOf<String, SupplyNeed>()
    val used = mutableSetOf<Pair<SupplyEvent, String>>()
    val decisions = mutableSetOf<String>()
    val replenishments = mutableSetOf<String>()
    fun checkRow(ok: Boolean, message: String) = require(ok) { message.supplyText(english) }
    fun invalid(message: String): Nothing = throw IllegalArgumentException(message.supplyText(english))
    fun number(s: String, allowZero: Boolean = false, total: Boolean = false): BigDecimal {
        val pattern = if (total) "[0-9]{1,24}([.,][0-9]{1,6})?" else "[0-9]{1,12}([.,][0-9]{1,3})?"
        checkRow(s.matches(Regex(pattern)),
            "Format numérique invalide.|Invalid number format.")
        val n = s.replace(',', '.').toBigDecimal()
        checkRow(allowZero || n.signum() > 0, "Valeur positive requise.|A positive value is required.")
        return n
    }
    fun code(s: String): String {
        checkRow(s.matches(Regex("[a-zA-Z0-9][a-zA-Z0-9._/-]{0,63}")),
            "Code invalide. Utilisez un identifiant sans espaces.|Invalid ID. Use an ID without spaces.")
        return s
    }
    fun balance(item: String) = lots.values.filter { it.line.item == item }.fold(zeroSupply) { a, b -> a + b.usable }
    fun lot(id: String) = lots[id] ?: invalid("Bordereau inconnu.|Unknown delivery.")
    for (r in history) {
        val kind = SupplyEvent.entries.find { it.name == r.firstOrNull() }
            ?: invalid("Événement inconnu.|Unknown event.")
        checkRow(r.size == kind.labels.size + 1, "Ligne incomplète.|Incomplete entry.")
        kind.labels.forEachIndexed { i, label ->
            val s = r[i + 1]
            val optional = (kind == SupplyEvent.ORDER || kind == SupplyEvent.RECEIVE) && i == kind.labels.lastIndex
            require((optional || s.isNotBlank()) && s == s.trim() && s.length <= 160 && s.none { it.isISOControl() }) {
                label.supplyText(english) + " · " + "Champ vide ou invalide.|Missing or invalid field.".supplyText(english)
            }
        }
        val id = code(r[1])
        checkRow(used.add(kind to id), "Référence déjà utilisée.|Reference already used.")
        when (kind) {
            SupplyEvent.ORDER -> {
                val item = code(r[2])
                val qty = number(r[5])
                checkRow(replenishments.none { lines.getValue(it).let { line -> line.item == item && line.due > zeroSupply } },
                    "Réapprovisionnement déjà en cours.|Replenishment already in progress.")
                checkRow(lines.values.none { it.item == item && it.unit != r[3] },
                    "Unité différente pour cet article.|Unit mismatch for this item.")
                val active = needs.entries.find { it.value.item == item && it.value.state in listOf(SupplyEvent.NEED, SupplyEvent.YES) }
                if (active != null || r[7].isNotEmpty()) {
                    checkRow(active != null && active.key == r[7] && active.value.state == SupplyEvent.YES &&
                        active.value.quantity.compareTo(qty) == 0,
                        "Proposition absente, déjà traitée ou non conforme à l’avis.|Missing, consumed or unmatched proposal.")
                    active!!.value.state = SupplyEvent.ORDER
                    replenishments.add(id)
                }
                lines[id] = SupplyLine(item, r[3], code(r[4]), qty, number(r[6]))
            }
            SupplyEvent.RECEIVE -> {
                val line = lines[r[2]] ?: invalid("Ligne inconnue.|Unknown order line.")
                val delivered = number(r[3])
                val accepted = number(r[4], true)
                checkRow(delivered <= line.due && accepted <= delivered,
                    "Dépassement du reliquat ou du livré.|Exceeds outstanding or delivered quantity.")
                checkRow(delivered.compareTo(accepted) == 0 || r[6].isNotBlank(),
                    "Motif de quarantaine requis.|Quarantine reason required.")
                line.due -= delivered
                lots[id] = SupplyLot(line, accepted, delivered - accepted)
            }
            SupplyEvent.RETURN -> {
                val stock = lot(r[2])
                val good = number(r[4], true)
                val held = number(r[5], true)
                checkRow(stock.line.vendor == r[3] && good <= stock.usable && held <= stock.held && good + held > zeroSupply,
                    "Vérifiez fournisseur et quantités du lot.|Check supplier and lot quantities.")
                stock.usable -= good
                stock.held -= held
                returns[id] = SupplyReturn(stock.line, good + held)
            }
            SupplyEvent.CREDIT -> {
                val back = returns[r[2]] ?: invalid("Retour inconnu.|Unknown return.")
                val qty = number(r[4])
                checkRow(back.line.vendor == r[3] && qty <= back.pending && number(r[5], total = true).compareTo(qty * back.line.price) == 0,
                    "Avoir incompatible avec le retour ou le prix.|Credit note does not match return or price.")
                back.pending -= qty
            }
            SupplyEvent.ISSUE -> {
                val stock = lot(r[2])
                val qty = number(r[3])
                val cost = number(r[6], total = true)
                checkRow(qty <= stock.usable, "Quantité acceptée insuffisante.|Insufficient accepted quantity.")
                checkRow(code(r[4]) == r[5] && cost.compareTo(qty * stock.line.price) == 0,
                    "Vérifiez la destination du bon et le coût.|Check slip destination and cost.")
                stock.usable -= qty
                costs[r[5]] = (costs[r[5]] ?: zeroSupply) + cost
            }
            SupplyEvent.NEED -> {
                val item = code(r[2])
                val current = balance(item)
                val low = number(r[3], true)
                val target = number(r[4])
                checkRow(lines.values.any { it.item == item } && current <= low && target > low,
                    "Vérifiez article, seuil atteint et cible supérieure.|Check item, reached threshold and higher target.")
                checkRow(lines.values.none { it.item == item && it.due > zeroSupply } &&
                    needs.values.none { it.item == item && it.state in listOf(SupplyEvent.NEED, SupplyEvent.YES) },
                    "Livraison ou proposition en attente.|Delivery or proposal already pending.")
                needs[id] = SupplyNeed(item, target - current, kind)
            }
            SupplyEvent.YES, SupplyEvent.NO -> {
                val need = needs[id] ?: invalid("Proposition inconnue.|Unknown proposal.")
                checkRow(need.state == SupplyEvent.NEED && decisions.add(r[3]),
                    "Proposition traitée ou décision déjà utilisée.|Already reviewed or decision already used.")
                need.state = kind
            }
        }
    }
    return SupplyReading(lines.mapValues { it.value.due }, lots.mapValues { it.value.usable },
        lots.mapValues { it.value.held }, returns.mapValues { it.value.pending }, costs,
        needs.mapValues { it.value.quantity })
}

@Composable
fun SupplyDesk(english: Boolean, history: List<List<String>>, append: (List<String>) -> Unit) {
    fun tr(value: String) = value.supplyText(english)
    val reading = remember(history) { runCatching { replaySupply(history) }.getOrNull() }
    if (reading == null) {
        Text(tr("Historique incohérent. Saisie suspendue.|Inconsistent history. Entry paused."),
            color = MaterialTheme.colorScheme.error)
        return
    }
    var kind by remember { mutableStateOf(SupplyEvent.ORDER) }
    var error by remember(english) { mutableStateOf("") }
    var page by remember(history.size) { mutableIntStateOf(0) }
    val drafts = remember { mutableStateMapOf<SupplyEvent, List<String>>() }
    var pending by remember { mutableStateOf<List<String>?>(null) }
    LaunchedEffect(history.size, pending) {
        pending?.takeIf { it in history }?.let { row ->
            val event = SupplyEvent.valueOf(row.first())
            if (drafts[event]?.map { it.trim() } == row.drop(1)) drafts.remove(event)
            pending = null
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(tr("Rapprochement des fournitures|Supply reconciliation"), style = MaterialTheme.typography.titleLarge)
        Text(tr("Déclarations locales. Aucune commande transmise, aucun visa, aucun mouvement de stock officiel.|Local records. No order sent, approval granted or official stock changed."))
        SupplyEvent.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { e ->
                    FilterChip(selected = e == kind, onClick = { kind = e; error = "" },
                        label = { Text(tr(e.title)) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("supply" + e.name))
                }
            }
        }
        Text(tr(when (kind) {
            SupplyEvent.ORDER -> "Une ligne par article. Laissez la proposition vide pour une commande initiale.|One line per item. Leave the proposal blank for an initial order."
            SupplyEvent.RECEIVE -> "Le solde non accepté reste en quarantaine.|Unaccepted quantities remain in quarantine."
            SupplyEvent.RETURN -> "Indiquez zéro pour la catégorie non retournée.|Enter zero for the category not returned."
            SupplyEvent.CREDIT, SupplyEvent.ISSUE -> "Montant exact au prix de la ligne, sans arrondi.|Exact amount at the line price, without rounding."
            SupplyEvent.NEED -> "La proposition complète le disponible jusqu’à la cible, hors quarantaine.|The proposal tops up usable stock to target, excluding quarantine."
            else -> "Consignez une décision humaine déjà documentée.|Record a previously documented human decision."
        }), style = MaterialTheme.typography.bodyMedium)
        val values = drafts[kind] ?: List(kind.labels.size) { "" }
        key(kind) {
            kind.labels.forEachIndexed { index, label ->
                OutlinedTextField(value = values[index], onValueChange = { input ->
                    if (input.length <= 160) {
                        drafts[kind] = (drafts[kind] ?: values).toMutableList().also { it[index] = input }
                        error = ""
                    }
                }, label = { Text(tr(label)) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("supplyField$index"))
            }
        }
        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("supplyError"))
        Button(onClick = {
            val row = listOf(kind.name) + values.map { it.trim() }
            try {
                replaySupply(history + listOf(row), english)
            } catch (failure: IllegalArgumentException) {
                error = failure.message.orEmpty()
                return@Button
            }
            error = ""
            pending = row
            append(row)
        }, modifier = Modifier.fillMaxWidth().testTag("supplySave")) { Text(tr("Consigner|Record")) }
        Text(tr("Historique|History") + " · " + history.size, style = MaterialTheme.typography.titleMedium)
        history.asReversed().drop(page * 4).take(4).forEach { row ->
            val event = SupplyEvent.valueOf(row.first())
            val id = row[1]
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(tr(event.title) + " · " + id, style = MaterialTheme.typography.titleMedium)
                    event.labels.forEachIndexed { i, title ->
                        if (i > 0 && row[i + 1].isNotBlank()) Text(tr(title) + " · " + row[i + 1])
                    }
                    val summary = when (event) {
                        SupplyEvent.ORDER -> tr("Reste à livrer|Outstanding") + " · " + reading.remaining.getValue(id).displaySupply()
                        SupplyEvent.RECEIVE -> tr("Disponible|Usable") + " · " + reading.usable.getValue(id).displaySupply() +
                            "   " + tr("Quarantaine|Quarantine") + " · " + reading.held.getValue(id).displaySupply()
                        SupplyEvent.RETURN -> tr("Quantité sans avoir|Uncredited quantity") + " · " + reading.outstanding.getValue(id).displaySupply()
                        SupplyEvent.ISSUE -> tr("Cumul imputé|Total allocated") + " · " + reading.costs.getValue(row[5]).displaySupply() + " XAF"
                        SupplyEvent.NEED, SupplyEvent.YES, SupplyEvent.NO -> tr("Quantité proposée|Proposed quantity") + " · " + reading.proposals.getValue(id).displaySupply()
                        else -> ""
                    }
                    if (summary.isNotEmpty()) Text(summary, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        if (history.size > 4) Row {
            TextButton(onClick = { page-- }, enabled = page > 0) { Text(tr("Plus récent|Newer")) }
            TextButton(onClick = { page++ }, enabled = (page + 1) * 4 < history.size) { Text(tr("Plus ancien|Older")) }
        }
    }
}
