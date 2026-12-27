package cm.naxa.btp

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private enum class ChangeKind(val fr: String, val en: String, vararg val labels: Pair<String,String>) {
    COST("Impact", "Impact", "Marché initial (XAF)" to "Original contract (XAF)",
        "Écart estimé (XAF)" to "Estimated change (XAF)", "Écart en jours" to "Change in days",
        "Jalons dépendants" to "Dependent milestones"),
    ADD("Avenant", "Amendment", "Contrat et clause" to "Contract and clause",
        "Référence de la preuve d’accord" to "Agreement evidence reference",
        "SHA-256 attendu du document" to "Expected document SHA-256",
        "SHA-256 du document lu" to "Document SHA-256"),
    CLAIM("Réclamation", "Claim", "Objet" to "Subject",
        "Référence de pièce" to "Evidence reference", "Réponse proposée" to "Proposed response",
        "Justification" to "Rationale", "SHA-256 du document lu" to "Document SHA-256");

    fun title(english: Boolean) = if (english) en else fr
    fun field(i: Int, english: Boolean) = if (english) labels[i].second else labels[i].first
}

private val referencePattern = Regex("[A-Z0-9][A-Z0-9./_-]{0,39}")
private val deltaPattern = Regex("0|-?[1-9][0-9]{0,14}")

internal enum class ChangeIssue(val fr: String, val en: String) {
    FIELD("Renseignez chaque champ sur une ligne de 160 caractères maximum.",
        "Complete every field on one line of up to 160 characters."),
    REF("Référence attendue, par exemple BAT-A/01. Maximum 40 caractères.",
        "Enter a reference such as BAT-A/01. Maximum 40 characters."),
    BASE("Conservez le montant et les dates du marché initial.", "Keep the original amount and milestone dates."),
    DATES("Chaque jalon doit avoir un nom unique et une date valide.", "Each milestone needs a unique name and valid date."),
    PROOF("La pièce est absente ou son empreinte ne correspond pas.", "Evidence is missing or the digest differs."),
    IMPACT("Chiffrez la dernière variation avant de préparer l’avenant.",
        "Estimate the latest variation before drafting the amendment."),
    NUMBER("Utilisez des entiers signés sans séparateurs, 15 chiffres maximum pour le coût et 5 pour les jours.",
        "Use whole numbers without separators, up to 15 digits for cost and 5 for days. Negative values are allowed."),
    SAME("Cette version est déjà enregistrée.", "This version is already saved."),
    CONFLICT("Le dossier a changé. Relisez la dernière version.", "The file changed. Review the latest revision."),
    INVALID("Historique incohérent. Saisie suspendue.", "Inconsistent history. Entry suspended.")
}

// A file is an ordered stream. Amendments refer to the most recent estimate at their revision.
private val digestPattern = Regex("[a-f0-9]{64}")

internal fun projectedMilestones(input: String, days: Long): List<String>? = runCatching {
    val names = mutableSetOf<String>()
    input.split(',').map { item ->
        val name = item.substringBefore('=').trim()
        require(name.isNotEmpty() && names.add(name.uppercase()))
        val date = java.time.LocalDate.parse(item.substringAfter('=', "").trim())
        val projected = date.plusDays(days)
        require(date.year in 1..9999 && projected.year in 1..9999)
        "$name · $date → $projected"
    }
}.getOrNull()

private class ChangeFile {
    var revision = 0
    val latest = mutableMapOf<ChangeKind, List<String>>()
    fun accept(row: List<String>): ChangeIssue? {
        if (row.size < 3) return ChangeIssue.INVALID
        val kind = ChangeKind.entries.find { it.name == row[0] } ?: return ChangeIssue.INVALID
        if (!referencePattern.matches(row[1])) return ChangeIssue.REF
        if (row[2] != (revision + 1).toString()) return ChangeIssue.CONFLICT
        val values = row.drop(3)
        if (values.size != kind.labels.size || values.any { value ->
                value.isBlank() || value != value.trim() || value.length > 160 || value.any { it.isISOControl() }
            }) return ChangeIssue.FIELD
        val cost = latest[ChangeKind.COST]
        if (kind == ChangeKind.COST) {
            val base = values[0].toLongOrNull()
            if (values.take(3).any { !deltaPattern.matches(it) } ||
                values[2].removePrefix("-").length > 5 || base == null || base <= 0 ||
                base + values[1].toLong() < 0) return ChangeIssue.NUMBER
            if (projectedMilestones(values[3], values[2].toLong()) == null) return ChangeIssue.DATES
            if (cost != null && (cost[0] != values[0] || cost[3] != values[3])) return ChangeIssue.BASE
        } else {
            if (!digestPattern.matches(values.last())) return ChangeIssue.PROOF
            if (kind == ChangeKind.ADD) {
                if (cost == null) return ChangeIssue.IMPACT
                if (!values[2].equals(values[3], ignoreCase = true)) return ChangeIssue.PROOF
            }
        }
        if (latest[kind] == values) return ChangeIssue.SAME
        if (kind == ChangeKind.COST) latest.remove(ChangeKind.ADD)
        latest[kind] = values
        revision++
        return null
    }
}

internal fun changeIssue(history: List<List<String>>, candidate: List<String>? = null): ChangeIssue? {
    val files = mutableMapOf<String, ChangeFile>()
    fun checkRow(row: List<String>): ChangeIssue? {
        val ref = row.getOrNull(1) ?: return ChangeIssue.INVALID
        return files.getOrPut(ref) { ChangeFile() }.accept(row)
    }
    for (row in history) if (checkRow(row) != null) return ChangeIssue.INVALID
    return candidate?.let { checkRow(it) }
}

@Composable
private fun ChangeSummary(row: List<String>, english: Boolean, records: List<List<String>>) {
    val kind = ChangeKind.valueOf(row.first())
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("${row[1]} · v${row[2]} · ${kind.title(english)}", style = MaterialTheme.typography.titleSmall)
        val estimate = when (kind) {
            ChangeKind.COST -> row
            ChangeKind.ADD -> records.lastOrNull { it[0] == "COST" && it[2].toInt() < row[2].toInt() }
            ChangeKind.CLAIM -> null
        }
        if (estimate != null) {
            val total = estimate[3].toLong() + estimate[4].toLong()
            val caption = if (english) "Forecast" else "Projection"
            Text("$caption · v${estimate[2]} · $total XAF", color = MaterialTheme.colorScheme.primary)
            projectedMilestones(estimate[6], estimate[5].toLong())?.forEach { Text(it) }
        }
        row.drop(3).forEachIndexed { i, value ->
            Text("${kind.field(i, english)} · $value", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

// Stream the selected document once. Never store the URI or request a persistent grant.
private fun documentDigest(resolver: android.content.ContentResolver, uri: android.net.Uri): String {
    require(uri.scheme == "content")
    val digest = java.security.MessageDigest.getInstance("SHA-256")
    requireNotNull(resolver.openInputStream(uri)).use { stream ->
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val count = stream.read(buffer)
            if (count < 0) break
            total += count
            require(count > 0 && total <= 20 * 1024 * 1024)
            digest.update(buffer, 0, count)
        }
        require(total > 0)
    }
    return digest.digest().joinToString("") { (it.toInt() and 255).toString(16).padStart(2, '0') }
}

@Composable
private fun ChangeEvidence(english: Boolean, onDigest: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val resolver = LocalContext.current.contentResolver
    val latestCallback by rememberUpdatedState(onDigest)
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            busy = true
            latestCallback("")
            scope.launch {
                val hash = withContext(Dispatchers.IO) {
                    runCatching { documentDigest(resolver, uri) }.getOrNull()
                }
                busy = false
                failed = hash == null
                if (hash != null) latestCallback(hash)
            }
        }
    }
    Text(if (english) "PDF or image up to 20 MB. Only the reference and digest are retained."
        else "PDF ou image de 20 Mo maximum. Seules la référence et l’empreinte sont conservées.")
    OutlinedButton(enabled = !busy, onClick = {
        failed = false
        try {
            picker.launch(arrayOf("application/pdf", "image/*"))
        } catch (_: android.content.ActivityNotFoundException) {
            failed = true
        }
    }) { Text(if (english) "Read evidence" else "Lire la pièce") }
    if (busy) LinearProgressIndicator()
    if (failed) Text(if (english) "Cannot read document." else "Lecture de la pièce impossible.",
        color = MaterialTheme.colorScheme.error)
}

@Composable
fun ChangeDesk(english: Boolean, history: List<List<String>>, append: (List<String>) -> Unit) {
    fun tr(fr: String, en: String) = if (english) en else fr
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    var ref by remember { mutableStateOf(history.lastOrNull()?.getOrNull(1).orEmpty()) }
    var mode by remember { mutableStateOf(ChangeKind.COST) }
    var menu by remember { mutableStateOf(false) }
    var drafts by remember(ref) { mutableStateOf(mapOf<ChangeKind, List<String>>()) }
    var review by remember { mutableStateOf<List<String>?>(null) }
    var issue by remember { mutableStateOf<ChangeIssue?>(null) }
    var expanded by remember(ref) { mutableStateOf(false) }
    val id = ref.trim().uppercase()
    val records = history.filter { it.getOrNull(1) == id }
    val values = drafts[mode] ?: List(mode.labels.size) { "" }
    val candidate = listOf(mode.name, id, (records.size + 1).toString()) + values.map { it.trim() }
    val invalid = changeIssue(history)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(tr("Impacts et avenants", "Impacts and amendments"), Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge)
        Text(tr("Brouillons locaux. Les références de preuves restent à vérifier. Aucun accord, budget ou délai n’est modifié.",
            "Local drafts. Evidence references require verification. Agreements, budgets and deadlines remain unchanged."),
            style = MaterialTheme.typography.bodyMedium)
        if (invalid != null) {
            Text(tr(invalid.fr, invalid.en), color = MaterialTheme.colorScheme.error)
            return@Column
        }
        OutlinedTextField(ref, {
            ref = it
            issue = null
            review = null
        }, Modifier.fillMaxWidth().testTag("change-ref"), singleLine = true,
            label = { Text(tr("Référence de variation ou dossier", "Variation or file reference")) })
        if (history.isNotEmpty() && id.isEmpty()) {
            history.asReversed().distinctBy { it[1] }.forEach { row ->
                TextButton(onClick = { ref = row[1]; issue = null; review = null }) {
                    Text("${row[1]} · v${row[2]} · ${ChangeKind.valueOf(row[0]).title(english)}")
                }
            }
        }
        if (records.isNotEmpty()) {
            Text(tr("Dernière écriture locale", "Latest local entry"), style = MaterialTheme.typography.labelLarge)
            ChangeSummary(records.last(), english, records)
            if (records.size > 1) {
                TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) tr("Replier", "Collapse") else tr("Versions précédentes", "Previous revisions"))
                }
                if (expanded) records.dropLast(1).asReversed().forEach { ChangeSummary(it, english, records) }
            }
        }
        Box {
            OutlinedButton(onClick = { menu = true }, modifier = Modifier.testTag("change-kind")) {
                Text(tr("Document · ", "Record · ") + mode.title(english))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                ChangeKind.entries.forEach { entry ->
                    DropdownMenuItem(text = { Text(entry.title(english)) }, onClick = {
                        mode = entry
                        issue = null
                        review = null
                        menu = false
                    })
                }
            }
        }
        val previous = records.lastOrNull { it[0] == mode.name }
        if (previous != null && mode !in drafts) {
            TextButton(onClick = {
                drafts = drafts + (mode to if (mode == ChangeKind.COST) previous.drop(3) else previous.drop(3).dropLast(1).plus(""))
                review = null
                issue = null
            }) { Text(tr("Corriger la version ", "Revise version ") + previous[2]) }
        }
        if (mode == ChangeKind.COST) {
            Text(tr("Dates initiales, par exemple Dalle=2027-03-05, Toit=2027-04-09. Le même écart s’applique à chaque jalon.",
                "Original dates, e.g. Slab=2027-03-05, Roof=2027-04-09. The change applies to each milestone."))
        }
        if (mode == ChangeKind.ADD) Text(tr(
            "La comparaison des empreintes ne valide ni la signature ni l’autorité du signataire. L’accord reste à contrôler.",
            "A digest match confirms neither signature nor authority. Agreement still requires review."))
        values.forEachIndexed { i, value ->
            if (mode != ChangeKind.COST && i == values.lastIndex) {
                key(ref, mode) {
                    ChangeEvidence(english) { hash ->
                        val current = drafts[mode] ?: List(mode.labels.size) { "" }
                        drafts = drafts + (mode to current.dropLast(1).plus(hash))
                        review = null
                        issue = null
                    }
                }
                if (value.isNotEmpty()) Text("SHA-256 · $value")
                return@forEachIndexed
            }
            OutlinedTextField(value, { next ->
                drafts = drafts + (mode to values.toMutableList().also { it[i] = next })
                issue = null
                review = null
            }, Modifier.fillMaxWidth().testTag("change-field-$i"), singleLine = true,
                label = { Text(mode.field(i, english)) }, isError = value.length > 160)
        }
        issue?.let { Text(tr(it.fr, it.en), color = MaterialTheme.colorScheme.error) }
        val pending = review
        if (pending == null) {
            Button(onClick = {
                focus.clearFocus()
                issue = changeIssue(history, candidate)
                if (issue == null) review = candidate
            }, modifier = Modifier.testTag("change-review")) {
                Text(tr("Relire le brouillon", "Review draft"))
            }
        } else {
            ChangeSummary(pending, english, records)
            Button(onClick = {
                if (review == pending) {
                    review = null
                    issue = changeIssue(history, pending)
                    if (issue == null) append(pending)
                }
            }, modifier = Modifier.testTag("change-save")) {
                Text(tr("Enregistrer localement", "Save locally"))
            }
        }
        TextButton(onClick = {
            drafts = drafts - mode
            review = null
            issue = null
        }) { Text(tr("Effacer la saisie", "Clear entry")) }
    }
}
