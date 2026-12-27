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

private enum class ReviewStep(val title: String, vararg val labels: String) {
    QUOTE("Devis|Quote", "Code devis|Quote ID", "Version|Version", "Auteur|Author", "Relecteur désigné|Assigned reviewer",
        "Référence de saisine|Review request", "Pièce du devis|Quote evidence", "Correction si nouvelle version|Change if revised",
        "Total XAF|Total XAF", "Seuil XAF|Threshold XAF"),
    WORK("Avancement|Progress", "Code relevé|Report ID", "Version|Version", "Auteur|Author", "Valideur désigné|Assigned reviewer",
        "Référence de saisine|Review request", "Justificatif du métré|Measurement evidence", "Correction si nouvelle version|Change if revised",
        "Poste|Work item", "Unité|Unit", "Prévu|Planned", "Déclaré|Reported"),
    ACCEPT("Avis favorable|Positive review", "Code devis ou relevé|Quote or report ID", "Version|Version", "Relecteur|Reviewer",
        "Pièce examinée|Evidence examined", "Motif|Reason", "Référence de l’avis|Review record", "Retenu si avancement|Accepted if progress"),
    REFUSE("Refus|Refusal", "Code devis ou relevé|Quote or report ID", "Version|Version", "Relecteur|Reviewer",
        "Pièce examinée|Evidence examined", "Motif du refus|Reason for refusal", "Référence de l’avis|Review record"),
    PDF("Offre PDF|PDF offer", "Code devis|Quote ID", "Version|Version", "Référence du PDF|PDF reference",
        "SHA-256 déclaré|Reported SHA-256", "Destinataire prévu|Intended recipient", "Référence de contrôle du PDF|PDF review record"),
    SHARE("Remise|Delivery", "Code devis|Quote ID", "Version|Version", "Référence du PDF|PDF reference",
        "SHA-256 déclaré à la remise|SHA-256 at delivery", "Destinataire effectif|Actual recipient",
        "Accord de partage volontaire|Voluntary sharing record", "Référence de remise|Delivery record"),
    CONTRACT("Contrat|Contract", "Code devis|Quote ID", "Version du devis|Quote version", "Référence de remise|Delivery record",
        "Contrat|Contract ID", "Version proposée|Proposed version", "Partie signataire|Signing party", "Pièce du contrat|Contract evidence"),
    AGREEMENT("Accord|Agreement", "Code devis|Quote ID", "Version du devis|Quote version", "Contrat|Contract ID",
        "Version signée|Signed version", "Partie signataire|Signing party", "Preuve d’accord|Agreement evidence",
        "Contrôleur humain|Human reviewer", "Justificatif du contrôle|Human review record")
}

private fun String.reviewText(en: Boolean) = if (en) substringAfter('|') else substringBefore('|')
private data class ReviewFile(
    val submission: List<String>,
    var decision: ReviewStep? = null,
    var pdf: List<String>? = null,
    var delivery: String? = null,
    var contract: List<String>? = null,
    var confirmed: Boolean = false
)

// References document prior human actions. They are not credentials or a mechanism for issuing approvals.
internal fun replayReview(rows: List<List<String>>, english: Boolean = false) {
    val files = mutableMapOf<String, ReviewFile>()
    val proofs = mutableSetOf<String>()
    val contracts = mutableMapOf<String, Pair<String, Int>>()
    fun verify(ok: Boolean, message: String) = require(ok) { message.reviewText(english) }
    fun code(value: String): String {
        verify(value.matches(Regex("[A-Za-z0-9][A-Za-z0-9._/@-]{0,95}")),
            "Utilisez une référence sans espaces.|Use an ID without spaces.")
        return value.lowercase()
    }
    fun claim(value: String) = verify(proofs.add(code(value)),
        "Référence déjà utilisée.|Reference already used.")
    fun version(value: String): Int {
        verify(value.matches(Regex("[1-9][0-9]{0,7}")), "Numéro de version invalide.|Invalid version number.")
        return value.toInt()
    }
    fun amount(s: String, money: Boolean = false): BigDecimal {
        val format = if (money) "[0-9]{1,15}" else "[0-9]{1,12}([.,][0-9]{1,3})?"
        verify(s.matches(Regex(format)), "Montant ou quantité invalide.|Invalid amount or quantity.")
        return s.replace(',', '.').toBigDecimal()
    }
    for (r in rows) {
        val step = ReviewStep.entries.firstOrNull { it.name == r.firstOrNull() }
            ?: throw IllegalArgumentException("Action inconnue.|Unknown action.".reviewText(english))
        verify(r.size == step.labels.size + 1, "Fiche incomplète.|Incomplete entry.")
        step.labels.forEachIndexed { i, label ->
            val s = r[i + 1]
            val optional = i == 6 && step in listOf(ReviewStep.QUOTE, ReviewStep.WORK, ReviewStep.ACCEPT)
            require((optional || s.isNotBlank()) && s == s.trim() && s.length <= 240 && s.none { it.isISOControl() }) {
                label.reviewText(english) + " · " + "Champ vide ou invalide.|Missing or invalid field.".reviewText(english)
            }
        }
        val id = code(r[1])
        val revision = version(r[2])
        val current = files[id]
        if (step == ReviewStep.QUOTE || step == ReviewStep.WORK) {
            verify(code(r[3]) != code(r[4]), "Auteur et relecteur doivent être distincts.|Author and reviewer must differ.")
            if (current == null) {
                verify(revision == 1 && r[7].isEmpty(), "Commencez par la version 1 sans correction.|Start with version 1 without a change note.")
            } else {
                val old = current.submission
                verify(old[0] == r[0] && revision == version(old[2]) + 1 && r[7].isNotBlank() &&
                    current.decision != null && !current.confirmed,
                    "Vérifiez le type, l’avis précédent, la version suivante et la correction.|Check type, prior review, next version and change note.")
                if (step == ReviewStep.WORK) {
                    verify(current.decision == ReviewStep.REFUSE && r[8] == old[8] && r[9] == old[9] &&
                        amount(r[10]).compareTo(amount(old[10])) == 0,
                        "Après refus, conservez le poste, l’unité et le prévu.|After refusal keep the item, unit and planned quantity.")
                }
            }
            if (step == ReviewStep.WORK) {
                val planned = amount(r[10])
                val reported = amount(r[11])
                verify(planned.signum() > 0 && reported <= planned, "Métré supérieur au prévu ou prévu nul.|Reported quantity exceeds plan or plan is zero.")
            } else {
                verify(amount(r[8], true).signum() > 0 && amount(r[9], true).signum() >= 0,
                    "Total positif requis.|Positive total required.")
            }
            claim(r[5])
            claim(r[6])
            files[id] = ReviewFile(r)
            continue
        }
        val file = current ?: throw IllegalArgumentException("Dossier absent.|Unknown file.".reviewText(english))
        val base = file.submission
        verify(base[2] == r[2], "La version n’est pas la version courante.|Version is not current.")
        val work = base[0] == ReviewStep.WORK.name
        if (step == ReviewStep.ACCEPT || step == ReviewStep.REFUSE) {
            verify(file.decision == null && code(r[3]) == code(base[4]) && r[4] == base[6],
                "Vérifiez l’absence d’avis, le relecteur et la pièce.|Check for prior review, assigned reviewer and evidence.")
            if (step == ReviewStep.ACCEPT) {
                verify(if (work) amount(r[7]) <= amount(base[11]) else r[7].isEmpty(),
                    "Le retenu concerne uniquement les travaux et ne dépasse pas le déclaré.|Accepted quantity applies to work only and cannot exceed reported quantity.")
            }
            claim(r[6])
            file.decision = step
            continue
        }
        verify(!work && file.decision == ReviewStep.ACCEPT, "Avis favorable sur le devis requis.|Positive quote review required.")
        when (step) {
            ReviewStep.PDF -> {
                verify(file.pdf == null && r[4].matches(Regex("[0-9a-fA-F]{64}")),
                    "PDF déjà référencé ou empreinte SHA-256 invalide.|PDF already recorded or invalid SHA-256.")
                code(r[5])
                claim(r[3])
                claim(r[6])
                file.pdf = r
            }
            ReviewStep.SHARE -> {
                val pdf = file.pdf
                verify(pdf != null && file.delivery == null && r[3] == pdf[3] && r[4].equals(pdf[4], true) && r[5] == pdf[5],
                    "Vérifiez la remise, le PDF, l’empreinte et le destinataire.|Check prior delivery, PDF, digest and recipient.")
                claim(r[6])
                claim(r[7])
                file.delivery = r[7]
            }
            ReviewStep.CONTRACT -> {
                val key = code(r[4])
                val previous = contracts[key]
                verify(file.delivery == r[3] && !file.confirmed && (previous == null || previous.first == id) &&
                    (file.contract == null || code(file.contract!![4]) == key) &&
                    version(r[5]) == (previous?.second ?: 0) + 1,
                    "Vérifiez la remise, le contrat et sa version suivante.|Check delivery, contract and next contract version.")
                code(r[6])
                claim(r[7])
                contracts[key] = id to version(r[5])
                file.contract = r
            }
            ReviewStep.AGREEMENT -> {
                val contract = file.contract
                verify(contract != null && !file.confirmed && r[3] == contract[4] && r[4] == contract[5] &&
                    r[5] == contract[6] && code(r[7]) !in setOf(code(base[3]), code(r[5])),
                    "Vérifiez contrat, version, signataire et contrôle distinct.|Check contract, version, signer and independent reviewer.")
                claim(r[6])
                claim(r[8])
                file.confirmed = true
            }
            else -> error("Unexpected review step")
        }
    }
}

@Composable
fun ReviewDesk(english: Boolean, history: List<List<String>>, append: (List<String>) -> Unit) {
    fun tr(s: String) = s.reviewText(english)
    if (remember(history) { runCatching { replayReview(history) }.isFailure }) {
        Text(tr("Historique incohérent. Saisie suspendue.|Inconsistent history. Entry paused."),
            color = MaterialTheme.colorScheme.error)
        return
    }
    var step by remember { mutableStateOf(ReviewStep.WORK) }
    val drafts = remember { mutableStateMapOf<ReviewStep, List<String>>() }
    var problem by remember(english) { mutableStateOf("") }
    var page by remember(history.size) { mutableIntStateOf(0) }
    var pending by remember { mutableStateOf<List<String>?>(null) }
    LaunchedEffect(history.size, pending) {
        pending?.takeIf { it in history }?.let { row ->
            val item = ReviewStep.valueOf(row.first())
            if (drafts[item]?.map { it.trim() } == row.drop(1)) drafts.remove(item)
            pending = null
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(tr("Registre des avis|Review records"), style = MaterialTheme.typography.titleLarge)
        Text(tr("Références déclarées localement. Aucune identité ni pièce vérifiée. Aucun envoi, visa ou contrat activé.|Local references only. Identities and documents are unverified. No delivery, approval or contract activation."))
        ReviewStep.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { item ->
                    FilterChip(selected = item == step, onClick = { step = item; problem = "" },
                        label = { Text(tr(item.title)) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("review" + item.name))
                }
            }
        }
        Text(tr(when (step) {
            ReviewStep.QUOTE, ReviewStep.WORK -> "Version 1 sans correction. Après refus, précisez le changement, la nouvelle pièce et la saisine suivante.|Leave changes blank for version 1. After refusal record the change, new evidence and new request."
            ReviewStep.PDF, ReviewStep.SHARE -> "Recopiez la référence et les 64 caractères de l’empreinte du PDF. Aucun fichier ne sera ouvert.|Enter the PDF reference and its 64-character digest. No file will be opened."
            ReviewStep.CONTRACT, ReviewStep.AGREEMENT -> "Indiquez séparément les versions du devis et du contrat. Le contrat reste inactif.|Record quote and contract versions separately. The contract stays inactive."
            else -> "Recopiez la référence exacte de la pièce examinée et le motif de l’avis humain.|Enter the exact evidence reference and the reason for the human decision."
        }), style = MaterialTheme.typography.bodyMedium)
        val values = drafts[step] ?: List(step.labels.size) { "" }
        key(step) {
            step.labels.forEachIndexed { i, title ->
                OutlinedTextField(value = values[i], onValueChange = { input ->
                    if (input.length <= 240) {
                        drafts[step] = (drafts[step] ?: values).toMutableList().also { it[i] = input }
                        problem = ""
                    }
                }, singleLine = true, label = { Text(tr(title)) },
                    modifier = Modifier.fillMaxWidth().testTag("reviewField$i"))
            }
        }
        if (problem.isNotEmpty()) Text(problem, color = MaterialTheme.colorScheme.error,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("reviewError"))
        Button(onClick = {
            val row = listOf(step.name) + values.map { it.trim() }
            try {
                replayReview(history + listOf(row), english)
            } catch (e: IllegalArgumentException) {
                problem = e.message.orEmpty()
                return@Button
            }
            pending = row
            problem = ""
            append(row)
        }, modifier = Modifier.fillMaxWidth().testTag("reviewSave")) { Text(tr("Consigner|Record")) }
        Text(tr("Historique|History") + " · " + history.size, style = MaterialTheme.typography.titleMedium)
        history.asReversed().drop(page * 4).take(4).forEach { row ->
            val event = ReviewStep.valueOf(row.first())
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(tr(event.title) + " · " + row[1] + " · v" + row[2], style = MaterialTheme.typography.titleMedium)
                    event.labels.forEachIndexed { i, title ->
                        if (i >= 2 && row[i+1].isNotBlank()) Text(tr(title) + " · " + row[i+1])
                    }
                    if (event == ReviewStep.AGREEMENT) Text(tr("Contrat inactif|Contract inactive"))
                }
            }
        }
        if (history.size > 4) Row {
            TextButton(onClick = { page-- }, enabled = page > 0) { Text(tr("Plus récent|Newer")) }
            TextButton(onClick = { page++ }, enabled = (page + 1) * 4 < history.size) { Text(tr("Plus ancien|Older")) }
        }
    }
}
