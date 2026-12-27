package cm.naxa.btp

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.*
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.util.Locale

private enum class HStep(val fr: String, val en: String) {
    CHECK("Référence de contrôle sans réserve", "Check reference without defects"),
    ISSUE("Référence de réserve ouverte", "Open defect reference"),
    CLEAR("Recontrôle déclaré", "Reported reinspection"),
    REFUSED("PV de refus", "Rejection record"),
    CONDITIONAL("PV avec réserves", "Conditional acceptance record"),
    ACCEPTED("PV sans réserve", "Acceptance record without defects"),
    PLAN("Plan de récolement", "As-built drawing"),
    FILE("Pièce du dossier ouvrage", "Handover document"),
    TERM("Garantie contractuelle", "Contract warranty"),
    CLAIM("Signalement de garantie", "Warranty report"),
    REVIEW("Revue documentaire déclarée", "Reported document review"),
    COVER("Prise en charge déclarée", "Reported coverage"),
    DENY("Refus de garantie déclaré", "Reported denial");

    fun label(enMode: Boolean) = if (enMode) en else fr
}

private enum class HError(val fr: String, val en: String) {
    FIELDS("Complétez les champs et vérifiez les références.", "Complete the fields and check the references."),
    DATE("Vérifiez la date et l’ordre des événements du lot.", "Check the date and event order for this lot."),
    REPEAT("Cette référence existe déjà dans le lot.", "This reference already exists in this lot."),
    BLOCK("Vérifiez la liste de contrôle, les réserves et le dernier PV.", "Check the checklist, outstanding defects and latest record."),
    LINK("La référence ne correspond à aucun élément admissible du lot.", "No eligible item matches this reference in the lot."),
    INVALID_LOG("Historique incohérent. Saisie bloquée.", "Inconsistent history. Entry blocked.")
}

private fun hCode(value: String) = value.trim().uppercase(Locale.ROOT)
private val hId = Regex("[A-Z0-9][A-Z0-9._/-]{0,47}")
private fun hDate(value: String) = runCatching { LocalDate.parse(value) }.getOrNull()
    ?.takeIf { it.year in 1..9999 && it.toString() == value }
private data class HLot(
    val references: MutableSet<String> = mutableSetOf(),
    val defects: MutableSet<String> = linkedSetOf(),
    val terms: MutableMap<String, LocalDate> = mutableMapOf(),
    val documents: MutableMap<String, String> = linkedMapOf(),
    val reviewed: MutableSet<String> = linkedSetOf(),
    val claims: MutableSet<String> = linkedSetOf(),
    val signed: MutableSet<String> = mutableSetOf(),
    var last: LocalDate? = null,
    var inspected: Boolean = false,
    var record: String? = null,
    var closed: Boolean = false
)

// Events are local declarations. A document reference never constitutes a signature.
private class HBook {
    val lots = mutableMapOf<String, HLot>()
    fun applyRow(row: List<String>): HError? {
        if (row.size != 7 || row.any { it.isBlank() || it != it.trim() ||
                    it.length > 4096 || it.any { c -> c.isISOControl() } }) return HError.FIELDS
        val type = HStep.values().firstOrNull { it.name == row[0] } ?: return HError.FIELDS
        val lot = row[1]
        val date = hDate(row[2]) ?: return HError.DATE
        val id = row[3]
        val link = row[4]
        if (!hId.matches(lot) || !hId.matches(id)) return HError.FIELDS
        val state = lots[lot] ?: HLot()
        if (state.last?.isAfter(date) == true) return HError.DATE
        if (id in state.references) return HError.REPEAT
        if (type in listOf(HStep.REFUSED, HStep.CONDITIONAL, HStep.ACCEPTED)) {
            if (!Regex("[0-9a-f]{64}").matches(row[5]) || row[5] in state.signed) return HError.FIELDS
            if (state.defects.isNotEmpty() && type != HStep.ACCEPTED &&
                !row[6].endsWith(" [" + state.defects.sorted().joinToString(",") + "]")) return HError.BLOCK
        }
        when (type) {
            HStep.CHECK, HStep.ISSUE -> {
                if (state.record != null) return HError.BLOCK
                state.inspected = true
                if (type == HStep.ISSUE) state.defects.add(id)
            }
            HStep.CLEAR -> {
                if (!state.defects.remove(link)) return HError.LINK
            }
            HStep.REFUSED -> {
                if (!state.inspected || state.record != null) return HError.BLOCK
                state.signed.add(row[5])
                state.inspected = false
            }
            HStep.CONDITIONAL, HStep.ACCEPTED -> {
                if (!state.inspected || state.closed ||
                    (type == HStep.CONDITIONAL && state.record != null) ||
                    (type == HStep.ACCEPTED) != state.defects.isEmpty()) return HError.BLOCK
                state.signed.add(row[5])
                state.record = id
                state.closed = type == HStep.ACCEPTED
            }
            HStep.PLAN, HStep.FILE -> {
                if (state.record != link) return HError.LINK
                state.documents[id] = row[6] + " · " + row[5]
            }
            HStep.REVIEW -> {
                if (link !in state.documents || !state.reviewed.add(link)) return HError.LINK
            }
            HStep.TERM -> {
                if (state.record != link) return HError.LINK
                val clause = row[6].split("|")
                if (clause.size != 2 || clause.any { it.isBlank() }) return HError.FIELDS
                val end = hDate(row[5]) ?: return HError.DATE
                if (end.isBefore(date)) return HError.DATE
                state.terms[id] = end
            }
            HStep.CLAIM -> {
                if (link !in state.terms) return HError.LINK
                state.claims.add(id)
            }
            HStep.COVER, HStep.DENY -> if (!state.claims.remove(link)) return HError.LINK
        }
        state.last = date
        state.references.add(id)
        lots[lot] = state
        return null
    }
}

private fun hReplay(history: List<List<String>>): HBook? {
    val book = HBook()
    for (row in history) if (book.applyRow(row) != null) return null
    return book
}

internal fun handoverAllowed(history: List<List<String>>, row: List<String>): Boolean {
    val book = hReplay(history) ?: return false
    return book.applyRow(row) == null
}

@Composable
fun HandoverDesk(english: Boolean, history: List<List<String>>, append: (List<String>) -> Unit) {
    fun tr(fr: String, en: String) = if (english) en else fr
    val book = hReplay(history)
    var lotInput by remember { mutableStateOf("") }
    val lot = hCode(lotInput)
    var step by remember { mutableStateOf(HStep.CHECK) }
    var expanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(tr("Réception par lot", "Handover by work package"), style = MaterialTheme.typography.titleLarge)
        Text(tr("Registre local. Reportez les références du contrôle et des réserves ouvertes du lot. Aucune synchronisation, vérification de signature ou autorisation de travaux.",
            "Local log. Enter the inspection and outstanding defect references for this package. No sync, signature verification or work authorisation."))
        if (book == null) {
            Text(if (english) HError.INVALID_LOG.en else HError.INVALID_LOG.fr, color = MaterialTheme.colorScheme.error)
            return@Column
        }
        if (book.lots.isNotEmpty()) {
            Text(tr("Lots enregistrés", "Recorded packages"), style = MaterialTheme.typography.titleSmall)
            book.lots.keys.sorted().forEach { code ->
                TextButton(onClick = { lotInput = code }) { Text(code) }
            }
        }
        HInput(tr("Code lot", "Work package ID"), "lot", lotInput) { lotInput = it }
        val state = book.lots[lot]
        if (state != null) {
            Text(tr("Réserves ouvertes", "Outstanding defects") + " · " + state.defects.size +
                if (state.defects.isEmpty()) "" else " — " + state.defects.joinToString())
            if (state.reviewed.isNotEmpty()) {
                Text(tr("Index des pièces à revue déclarée", "Index of reviewed documents"), style = MaterialTheme.typography.titleSmall)
                state.reviewed.forEach { id -> Text(id + " · " + state.documents[id]) }
            }
            if (state.claims.isNotEmpty()) Text(tr("Signalements en attente", "Pending reports") + " · " + state.claims.joinToString())
            state.record?.let { Text(tr("Dernier PV de réception", "Latest acceptance record") + " · " + it) }
        }
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.testTag("handover.step")) {
                Text(step.label(english))
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                HStep.values().forEach { choice ->
                    DropdownMenuItem(text = { Text(choice.label(english)) },
                        onClick = { step = choice; expanded = false })
                }
            }
        }
        key(lot, step, history.size) {
            var date by remember { mutableStateOf("") }
            var ref by remember { mutableStateOf("") }
            var subject by remember { mutableStateOf("") }
            var evidence by remember { mutableStateOf("") }
            var notes by remember { mutableStateOf("") }
            var contract by remember { mutableStateOf("") }
            var problem by remember { mutableStateOf<HError?>(null) }
            val field = when (step) {
                HStep.CHECK, HStep.ISSUE -> tr("Point de contrôle et zone", "Checklist item and area")
                HStep.CLEAR -> tr("Référence de la réserve", "Defect reference")
                HStep.REFUSED, HStep.ACCEPTED, HStep.CONDITIONAL -> tr("Signataire déclaré", "Reported signatory")
                HStep.PLAN, HStep.FILE, HStep.TERM -> tr("Référence du PV de réception", "Acceptance record reference")
                HStep.CLAIM -> tr("Référence de garantie", "Warranty reference")
                HStep.REVIEW -> tr("Référence du plan ou de la pièce", "Drawing or document ID")
                HStep.COVER, HStep.DENY -> tr("Référence du signalement", "Report ID")
            }
            val proof = when (step) {
                HStep.TERM -> tr("Échéance contractuelle (AAAA-MM-JJ)", "Contract expiry (YYYY-MM-DD)")
                HStep.REFUSED, HStep.ACCEPTED, HStep.CONDITIONAL -> tr("Référence du document signé", "Signed document reference")
                HStep.PLAN, HStep.FILE -> tr("Indice de révision", "Revision index")
                else -> tr("Référence de preuve", "Evidence reference")
            }
            HInput(tr("Date (AAAA-MM-JJ)", "Date (YYYY-MM-DD)"), "date", date) { date = it }
            HInput(tr("Référence unique du lot pour cette entrée", "Unique entry ID within this package"), "ref", ref) { ref = it }
            HInput(field, "subject", subject) { subject = it }
            val isRecord = step in listOf(HStep.REFUSED, HStep.ACCEPTED, HStep.CONDITIONAL)
            if (isRecord) {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                var reading by remember { mutableStateOf(false) }
                val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                    if (uri != null) {
                        evidence = ""
                        reading = true
                        scope.launch {
                            val hash = withContext(Dispatchers.IO) {
                                runCatching {
                                    context.contentResolver.openInputStream(uri)!!.use { stream ->
                                        val digest = MessageDigest.getInstance("SHA-256")
                                        val data = ByteArray(8192)
                                        var length = 0
                                        val header = ByteArray(5)
                                        java.io.DataInputStream(stream).readFully(header)
                                        require(String(header, Charsets.US_ASCII) == "%PDF-")
                                        digest.update(header)
                                        while (true) {
                                            val n = stream.read(data)
                                            if (n < 0) break
                                            require(n > 0)
                                            length += n
                                            require(length <= 5 * 1024 * 1024 - 5)
                                            digest.update(data, 0, n)
                                        }
                                        require(length > 0)
                                        digest.digest().joinToString("") { "%02x".format(it) }
                                    }
                                }.getOrNull()
                            }
                            evidence = hash.orEmpty()
                            reading = false
                            problem = if (hash == null) HError.FIELDS else null
                        }
                    }
                }
                Text(tr("PV signé au format PDF, 5 Mio maximum. Seule son empreinte est conservée.",
                    "Signed PDF, up to 5 MiB. Only the fingerprint is stored."))
                OutlinedButton(enabled = !reading, onClick = { picker.launch(arrayOf("application/pdf")) }) {
                    Text(tr("Sélectionner le PV", "Select record"))
                }
                if (reading) LinearProgressIndicator()
                if (evidence.isNotEmpty()) Text("SHA-256 · " + evidence)
            } else HInput(proof, "proof", evidence) { evidence = it }
            if (step == HStep.TERM) {
                HInput(tr("Référence du contrat", "Contract ID"), "contract", contract) { contract = it }
                Text(tr("Clause et échéance déclarées, à vérifier sur le contrat signé.", "Check the declared clause and expiry against the signed contract."))
            }
            HInput(if (step == HStep.TERM) tr("Clause de garantie", "Warranty clause") else tr("Description ou motif", "Description or reason"),
                "notes", notes) { notes = it }
            val link = when (step) {
                HStep.CLEAR, HStep.PLAN, HStep.FILE, HStep.TERM, HStep.CLAIM, HStep.COVER, HStep.DENY, HStep.REVIEW -> hCode(subject)
                else -> subject.trim()
            }
            if (step == HStep.CLAIM) {
                history.firstOrNull { it[0] == HStep.TERM.name && it[1] == lot && it[3] == link }?.let { Text(it[6]) }
                state?.terms?.get(link)?.let { end ->
                    Text(tr("Échéance déclarée", "Reported expiry") + " · " + end)
                    if (hDate(date)?.isAfter(end) == true) Text(tr("Signalement après échéance. Couverture à vérifier.",
                        "Reported after expiry. Coverage requires review."))
                }
            }
            problem?.let {
                Text(if (english) it.en else it.fr, color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            Button(onClick = {
                val reserves = state?.defects.orEmpty()
                val suffix = if (isRecord && reserves.isNotEmpty() && notes.isNotBlank())
                    " [" + reserves.sorted().joinToString(",") + "]" else ""
                val detail = if (step == HStep.TERM) contract.trim() + " | " + notes.trim() else notes.trim() + suffix
                val row = listOf(step.name, lot, date.trim(), hCode(ref), link, evidence.trim(), detail)
                val fresh = hReplay(history)
                problem = if (fresh == null) HError.INVALID_LOG else fresh.applyRow(row)
                if (problem == null) append(row)
            }, modifier = Modifier.fillMaxWidth().testTag("handover.save")) {
                Text(tr("Inscrire au registre local", "Add to local log"))
            }
        }
        if (state != null) {
            HorizontalDivider()
            Text(tr("Historique du lot", "Package history"), style = MaterialTheme.typography.titleMedium)
            history.asReversed().filter { it[1] == lot }.forEach { row ->
                Text(row[2] + " · " + HStep.valueOf(row[0]).label(english) + " · " + row[3],
                    style = MaterialTheme.typography.titleSmall)
                Text(row.drop(4).joinToString(" · "))
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun HInput(label: String, tag: String, value: String, set: (String) -> Unit) {
    OutlinedTextField(value, { if (it.length <= 240) set(it) }, label = { Text(label) },
        singleLine = true, modifier = Modifier.fillMaxWidth().testTag("handover." + tag))
}

