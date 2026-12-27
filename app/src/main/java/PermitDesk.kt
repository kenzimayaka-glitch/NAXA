package cm.naxa.btp

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.util.Locale

private enum class PermitAction(val fr: String, val en: String) {
    PERMIT("Permis délivré", "Issued permit"),
    POLICY("Police d’assurance", "Insurance policy"),
    CHECK("Contrôle favorable déclaré", "Reported favourable review"),
    RETURN("Pièce à corriger", "Document requiring correction"),
    TENDER("Dossier de marché", "Tender file"),
    ATTACH("Pièce du marché", "Tender document"),
    AWARD("Attribution déclarée", "Reported award"),
    LOST("Non-attribution déclarée", "Reported unsuccessful tender"),
    CONTRACT("Contrat référencé", "Contract reference"),
    PLAN("Révision de plan", "Plan revision"),
    ASK("Question technique", "Technical query"),
    ANSWER("Réponse reçue", "Response received");

    fun title(english: Boolean) = if (english) en else fr
    val usesDate get() = this in listOf(PERMIT, POLICY, TENDER, ATTACH, ASK)
    val linked get() = this !in listOf(PERMIT, POLICY, TENDER, PLAN)

    fun names(english: Boolean): List<String> {
        val fields = when (this) {
            PERMIT -> listOf("Autorité émettrice", "Titulaire", "Fin de validité", "Référence du permis émis")
            POLICY -> listOf("Assureur", "Assuré", "Fin de validité", "Justificatif de police")
            CHECK, RETURN -> listOf("Code de la pièce", "Contrôleur déclaré", "Référence du contrôle", "Constat ou motif")
            TENDER -> listOf("Objet du marché", "Acheteur", "Date limite", "Avis de marché")
            ATTACH -> listOf("Code du marché", "Intitulé de la pièce", "Validité de la pièce", "Justificatif")
            AWARD, LOST -> listOf("Code du marché", "Autorité de décision", "Référence de décision", "Objet ou motif")
            CONTRACT -> listOf("Code d’attribution", "Attributaire", "Référence du contrat", "Pièce signée déclarée")
            PLAN -> listOf("Code du plan", "Responsable du plan", "Indice de révision", "Référence de la pièce")
            ASK -> listOf("Code de la révision", "Responsable du plan", "Réponse attendue le", "Question")
            ANSWER -> listOf("Code de la question", "Responsable du plan", "Référence de réponse", "Réponse déclarée")
        }
        if (!english) return fields
        return when (this) {
            PERMIT -> listOf("Issuing authority", "Holder", "Expiry", "Issued permit reference")
            POLICY -> listOf("Insurer", "Policyholder", "Expiry", "Policy evidence")
            CHECK, RETURN -> listOf("Document ID", "Reported reviewer", "Review reference", "Finding or reason")
            TENDER -> listOf("Scope", "Buyer", "Closing date", "Tender notice")
            ATTACH -> listOf("Tender ID", "Document title", "Document expiry", "Evidence")
            AWARD, LOST -> listOf("Tender ID", "Decision authority", "Decision reference", "Scope or reason")
            CONTRACT -> listOf("Award ID", "Contractor", "Contract reference", "Reported signed document")
            PLAN -> listOf("Plan ID", "Plan owner", "Revision index", "Document reference")
            ASK -> listOf("Revision ID", "Plan owner", "Response due", "Question")
            ANSWER -> listOf("Query ID", "Plan owner", "Response reference", "Reported response")
        }
    }
}

private enum class FilingError(val fr: String, val en: String) {
    INPUT("Vérifiez les champs et les codes.", "Check the required fields and IDs."),
    DATES("Date impossible, future ou hors délai.", "Invalid, future or out-of-sequence date."),
    EXISTING("Référence déjà enregistrée.", "Reference already recorded."),
    MISSING("Référence inconnue ou de type incorrect.", "Unknown or incompatible reference."),
    DONE("Ce dossier a déjà reçu une décision.", "A decision was already recorded."),
    EVIDENCE("Vérifiez les pièces du marché et leurs contrôles avant attribution.", "Check the tender documents and their reviews before award."),
    PLAN("Vérifiez la révision et son responsable.", "Check the revision and plan owner.")
}

private fun filingDate(value: String) = runCatching { LocalDate.parse(value) }.getOrNull()
    ?.takeIf { it.year in 1..9999 && it.toString() == value }
private fun filingId(value: String) = value.trim().uppercase(Locale.ROOT)
private val filingCode = Regex("[A-Z0-9][A-Z0-9./_-]{0,47}")

// Each row has an action, an event ID, a declared date and four action-specific fields.
private class FilingBook {
    val rows = linkedMapOf<String, List<String>>()
    val latestPlans = mutableMapOf<String, String>()
    val reviews = mutableMapOf<String, List<String>>()
    val results = mutableMapOf<String, List<String>>()
    val signed = mutableMapOf<String, List<String>>()
    val replies = mutableMapOf<String, List<String>>()

    fun add(row: List<String>, today: LocalDate? = null): FilingError? {
        if (row.size != 7 || row.any { field -> field.isBlank() || field.length > 220 ||
                field.trim() != field || field.any { it.isISOControl() } }) return FilingError.INPUT
        val kind = PermitAction.values().firstOrNull { it.name == row[0] } ?: return FilingError.INPUT
        val id = row[1]
        val date = filingDate(row[2]) ?: return FilingError.DATES
        if (today != null && date > today) return FilingError.DATES
        val key = row[3]
        if (!filingCode.matches(id) || (kind.linked || kind == PermitAction.PLAN) && !filingCode.matches(key))
            return FilingError.INPUT
        if (id in rows) return FilingError.EXISTING
        val parent = if (kind.linked) rows[key] ?: return FilingError.MISSING else null
        if (parent != null && row[2] < parent[2]) return FilingError.DATES
        if (kind.usesDate) {
            val end = filingDate(row[5]) ?: return FilingError.DATES
            if (end < date) return FilingError.DATES
        }
        val target = parent?.let { PermitAction.valueOf(it[0]) }
        val same = rows.values.filter { it[0] == kind.name }
        when (kind) {
            PermitAction.PERMIT, PermitAction.POLICY, PermitAction.TENDER -> {
                if (same.any { it[3].equals(key, true) && it[6].equals(row[6], true) })
                    return FilingError.EXISTING
            }
            PermitAction.ATTACH -> {
                if (target != PermitAction.TENDER) return FilingError.MISSING
                if (key in results) return FilingError.DONE
                if (row[2] > parent!![5] || row[5] < parent[5]) return FilingError.DATES
                if (same.any { it[3] == key && it[6].equals(row[6], true) }) return FilingError.EXISTING
            }
            PermitAction.CHECK, PermitAction.RETURN -> {
                if (target !in listOf(PermitAction.PERMIT, PermitAction.POLICY, PermitAction.ATTACH))
                    return FilingError.MISSING
                if (target == PermitAction.ATTACH) {
                    if (parent!![3] in results) return FilingError.DONE
                    if (row[2] > rows.getValue(parent[3])[5]) return FilingError.DATES
                }
                if (kind == PermitAction.CHECK && row[2] > parent!![5]) return FilingError.DATES
                if (reviews[key]?.let { row[2] < it[2] } == true) return FilingError.DATES
                if (rows.values.any { it[3] == key && it[0] in listOf("CHECK", "RETURN") &&
                        it[5].equals(row[5], true) }) return FilingError.EXISTING
                reviews[key] = row
            }
            PermitAction.AWARD, PermitAction.LOST -> {
                if (target != PermitAction.TENDER) return FilingError.MISSING
                if (key in results) return FilingError.DONE
                if (row[2] < parent!![5]) return FilingError.DATES
                val docs = rows.values.filter { it[0] == "ATTACH" && it[3] == key }
                if (kind == PermitAction.AWARD && (docs.isEmpty() ||
                        docs.any { reviews[it[1]]?.get(0) != "CHECK" })) return FilingError.EVIDENCE
                results[key] = row
            }
            PermitAction.CONTRACT -> {
                if (target != PermitAction.AWARD) return FilingError.MISSING
                if (key in signed) return FilingError.DONE
                if (same.any { it[5].equals(row[5], true) }) return FilingError.EXISTING
                signed[key] = row
            }
            PermitAction.PLAN -> {
                if (same.any { it[3] == key && it[5].equals(row[5], true) }) return FilingError.EXISTING
                val previous = latestPlans[key]?.let { rows[it] }
                if (previous != null && row[2] < previous[2]) return FilingError.DATES
                if (previous != null && rows.values.any {
                        it[0] == "ASK" && it[3] == previous[1] && it[2] > row[2]
                    }) return FilingError.DATES
                latestPlans[key] = id
            }
            PermitAction.ASK -> {
                if (target != PermitAction.PLAN) return FilingError.MISSING
                if (latestPlans[parent!![3]] != key || parent[4] != row[4]) return FilingError.PLAN
                if (same.any { it[3] == key && it[6].equals(row[6], true) }) return FilingError.EXISTING
            }
            PermitAction.ANSWER -> {
                if (target != PermitAction.ASK) return FilingError.MISSING
                if (key in replies) return FilingError.DONE
                if (parent!![4] != row[4]) return FilingError.PLAN
                replies[key] = row
            }
        }
        rows[id] = row
        return null
    }
}

private fun filingReplay(history: List<List<String>>): FilingBook? {
    val book = FilingBook()
    history.forEach { if (book.add(it) != null) return null }
    return book
}

internal fun permitAllowed(history: List<List<String>>, row: List<String>, today: LocalDate): Boolean {
    val book = filingReplay(history) ?: return false
    return book.add(row, today) == null
}

@Composable
fun PermitDesk(english: Boolean, history: List<List<String>>, append: (List<String>) -> Unit) {
    fun tr(fr: String, en: String) = if (english) en else fr
    val today = LocalDate.now()
    val book = filingReplay(history)
    var action by remember { mutableStateOf(PermitAction.PERMIT) }
    var menu by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(tr("Pièces et échéances", "Documents and deadlines"), style = MaterialTheme.typography.titleLarge)
        Text(tr("Suivi local par référence. Aucun dépôt, envoi, permis ou garantie émis. Contrôles et décisions déclarés uniquement.",
            "Local references only. Nothing is submitted, sent, issued or guaranteed. Reviews and decisions are reported only."))
        if (book == null) {
            Text(tr("Historique incohérent. Saisie bloquée.", "Invalid history. Entry disabled."),
                color = MaterialTheme.colorScheme.error)
            return@Column
        }
        Text(tr("Date de l’appareil", "Device date") + " · " + today)
        Box {
            OutlinedButton(onClick = { menu = true }, modifier = Modifier.testTag("permit.action")) {
                Text(action.title(english))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                PermitAction.values().forEach { option ->
                    DropdownMenuItem(text = { Text(option.title(english)) }, onClick = {
                        action = option
                        menu = false
                    })
                }
            }
        }
        key(action, history.size) {
            val names = action.names(english)
            val dateHint = tr(" (AAAA-MM-JJ)", " (YYYY-MM-DD)")
            val values = remember { mutableStateListOf("", "", "", "", "", "") }
            var error by remember { mutableStateOf<FilingError?>(null) }
            val titles = listOf(tr("Code unique de l’entrée", "Unique entry ID"),
                tr("Date de l’événement", "Event date") + dateHint) + names
            titles.forEachIndexed { index, title ->
                val linked = book.rows[filingId(values[2])]
                val auto = index == 3 && ((action == PermitAction.ASK && linked?.get(0) == "PLAN") ||
                    (action == PermitAction.ANSWER && linked?.get(0) == "ASK"))
                val value = if (auto) linked!![4] else values[index]
                OutlinedTextField(value = value, onValueChange = { input ->
                    if (input.length <= 220) {
                        values[index] = input
                        error = null
                    }
                }, label = { Text(title + if (index == 4 && action.usesDate) dateHint else "") },
                    readOnly = auto, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("permit." + index))
                if (index == 2 && action.linked && linked != null) {
                    Text(PermitAction.valueOf(linked[0]).title(english) + " · " + linked[3] + " · " + linked[5])
                }
            }
            error?.let {
                Text(if (english) it.en else it.fr, color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            Button(onClick = {
                val fields = values.map { it.trim() }.toMutableList()
                fields[0] = filingId(fields[0])
                if (action.linked || action == PermitAction.PLAN) fields[2] = filingId(fields[2])
                if (action == PermitAction.ASK || action == PermitAction.ANSWER) {
                    fields[3] = book.rows[fields[2]]?.get(4).orEmpty()
                }
                val row = listOf(action.name) + fields
                val fresh = filingReplay(history)
                error = if (fresh == null) FilingError.MISSING else fresh.add(row, LocalDate.now())
                if (error == null) append(row)
            }, modifier = Modifier.fillMaxWidth().testTag("permit.save")) {
                Text(tr("Consigner localement", "Add to local log"))
            }
        }
        if (history.isNotEmpty()) {
            HorizontalDivider()
            Text(tr("Historique", "History"), style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(filter, { filter = it }, label = {
                Text(tr("Filtrer par code ou texte", "Filter by ID or text"))
            }, singleLine = true, modifier = Modifier.fillMaxWidth())
            val matches = history.asReversed().filter { row -> row.any { it.contains(filter.trim(), true) } }
            if (matches.isEmpty()) Text(tr("Aucun résultat", "No results"))
            matches.forEach { row ->
                val kind = PermitAction.valueOf(row[0])
                val id = row[1]
                val names = kind.names(english)
                val date = today.toString()
                val status = when (kind) {
                    PermitAction.PERMIT, PermitAction.POLICY, PermitAction.ATTACH -> {
                        val review = book.reviews[id]
                        val label = if (review == null) tr("À contrôler", "Awaiting review")
                            else PermitAction.valueOf(review[0]).title(english) + " · " + review[1]
                        if (row[5] < date) tr("Échéance dépassée", "Past expiry") + " · " + label else label
                    }
                    PermitAction.TENDER -> {
                        val decision = book.results[id]
                        when {
                            decision != null -> PermitAction.valueOf(decision[0]).title(english) + " · " + decision[1]
                            row[5] < date -> tr("Date limite passée", "Deadline passed")
                            else -> tr("Date limite", "Deadline") + " · " + row[5]
                        }
                    }
                    PermitAction.AWARD -> book.signed[id]?.get(5) ?: tr("Contrat attendu", "Contract pending")
                    PermitAction.PLAN -> if (book.latestPlans[row[3]] == id)
                        tr("Dernière révision saisie", "Latest recorded revision")
                        else tr("Révision antérieure", "Previous revision")
                    PermitAction.ASK -> {
                        val answer = book.replies[id]
                        when {
                            answer != null -> answer[2] + " · " + answer[6] +
                                if (answer[2] > row[5]) tr(" (hors délai)", " (late)") else ""
                            row[5] < date -> tr("Réponse en retard", "Response overdue")
                            else -> tr("Réponse attendue", "Response pending")
                        }
                    }
                    PermitAction.ANSWER -> tr("Révision", "Revision") + " · " + book.rows.getValue(row[3])[3]
                    else -> ""
                }
                Text(id + " · " + kind.title(english) + " · " + row[2], style = MaterialTheme.typography.titleSmall)
                if (status.isNotBlank()) Text(status, color = MaterialTheme.colorScheme.primary)
                names.forEachIndexed { i, name -> Text(name + " · " + row[i + 3]) }
                HorizontalDivider()
            }
        }
    }
}

