package cm.naxa.btp

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.math.BigInteger
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal const val statementHeader = "ref,date,contrat,situation,avenant,retenue,versement"
private val statementCode = Regex("(?=[A-Z0-9_-]*[0-9])[A-Z0-9][A-Z0-9_-]{0,19}")
private val statementNumber = Regex("0|-?[1-9][0-9]{0,14}")
private val statementDigest = Regex("[a-f0-9]{64}")
private val statementReasons = linkedMapOf(
    "DATE" to "Décalage de période|Timing difference",
    "RET" to "Retenue à rapprocher|Retention to reconcile",
    "ADD" to "Avenant non rapproché|Unmatched amendment",
    "PAY" to "Versement non rapproché|Unmatched disbursement",
    "DOC" to "Pièce rectificative|Corrective record"
)
private fun statementHash(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes)
    .joinToString("") { (it.toInt() and 255).toString(16).padStart(2, '0') }

private fun statementDate(value: String): LocalDate {
    require(value.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")))
    return LocalDate.parse(value).also { require(it.year > 0) }
}

private data class StatementLine(val id: String, val day: LocalDate, val contract: String,
    val gross: BigInteger, val change: BigInteger, val retained: BigInteger, val paid: BigInteger,
    val source: String)

private fun parseStatement(text: String, hash: String): List<StatementLine> {
    val bytes = text.toByteArray()
    require(bytes.size <= 65536 && statementHash(bytes) == hash)
    val lines = text.removePrefix("\uFEFF").replace("\r\n", "\n").removeSuffix("\n").split('\n')
    require(lines.size in 2..251 && lines.first() == statementHeader)
    val ids = mutableSetOf<String>()
    return lines.drop(1).map { line ->
        val cells = line.split(',')
        require(cells.size == 7 && statementCode.matches(cells[0]) && statementCode.matches(cells[2]))
        require(ids.add(cells[0]))
        val amounts = cells.drop(3).map { require(statementNumber.matches(it)); it.toBigInteger() }
        val (gross, change, retained, paid) = amounts
        require(gross.signum() >= 0 && retained.signum() >= 0 && paid.signum() >= 0)
        require(amounts.any { it.signum() != 0 })
        StatementLine(cells[0], statementDate(cells[1]), cells[2], gross, change, retained, paid, hash)
    }
}

internal fun statementImport(bytes: ByteArray): List<String> {
    require(bytes.size in 1..65536)
    val text = Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
    val hash = statementHash(bytes)
    parseStatement(text, hash)
    return listOf("CSV", hash, text)
}

internal data class StatementResult(
    val opening: BigInteger, val gross: BigInteger, val change: BigInteger,
    val retained: BigInteger, val paid: BigInteger, val declared: BigInteger,
    val fingerprint: String, val count: Int
) {
    val closing get() = opening + gross + change - retained - paid
    val difference get() = closing - declared
}

private class StatementDuplicate : IllegalArgumentException()

private class StatementBook {
    val lines = linkedMapOf<String, StatementLine>()
    val checks = mutableListOf<Pair<List<String>, StatementResult>>()
    private val sources = mutableSetOf<String>()

    fun calculate(input: List<String>): StatementResult {
        require(input.size == 4 && statementCode.matches(input[0]))
        val from = statementDate(input[1])
        val to = statementDate(input[2])
        require(from <= to && input[3].matches(Regex("0|-?[1-9][0-9]{0,18}")))
        val relevant = lines.values.filter { it.contract == input[0] && it.day <= to }
        val (prior, period) = relevant.partition { it.day < from }
        require(period.isNotEmpty())
        val opening = prior.sumOf { it.gross + it.change - it.retained - it.paid }
        val signature = relevant.sortedBy { it.id }.joinToString("\n") { it.id + "/" + it.source }
        return StatementResult(opening, period.sumOf { it.gross }, period.sumOf { it.change },
            period.sumOf { it.retained }, period.sumOf { it.paid }, input[3].toBigInteger(),
            statementHash(signature.toByteArray()), period.size)
    }

    fun applyRow(row: List<String>) {
        when (row.first()) {
            "CSV" -> {
                require(row.size == 3)
                if (!sources.add(row[1])) throw StatementDuplicate()
                val batch = parseStatement(row[2], row[1])
                if (batch.any { it.id in lines }) throw StatementDuplicate()
                batch.forEach { lines[it.id] = it }
            }
            "MATCH" -> {
                require(row.size == 9)
                val result = calculate(row.subList(1, 5))
                require(row[5] == result.fingerprint)
                if (result.difference.signum() == 0) require(row.drop(6) == listOf("-", "-", "-"))
                else require(row[6] in statementReasons && statementCode.matches(row[7]) && statementDigest.matches(row[8]))
                if (checks.any { it.first.take(6) == row.take(6) }) throw StatementDuplicate()
                checks.add(row to result)
            }
            else -> error("Format")
        }
    }
}

internal fun statementResult(history: List<List<String>>, input: List<String>): StatementResult =
    StatementBook().also { history.forEach(it::applyRow) }.calculate(input)

internal fun statementIssue(history: List<List<String>>, candidate: List<String>? = null): String? {
    val book = StatementBook()
    try {
        history.forEach(book::applyRow)
    } catch (_: Exception) {
        return "Journal incohérent. Écriture suspendue.|Invalid history. Saving suspended."
    }
    return try {
        if (candidate != null) book.applyRow(candidate)
        null
    } catch (_: StatementDuplicate) {
        "Fichier, référence ou rapprochement déjà enregistré.|File, reference or reconciliation already recorded."
    } catch (_: Exception) {
        "Contrôlez le fichier, la période et les justificatifs.|Check file, period and supporting evidence."
    }
}

private fun statementText(value: String, en: Boolean) = if (en) value.substringAfter('|') else value.substringBefore('|')

@Composable
private fun StatementSummary(result: StatementResult, en: Boolean) {
    fun tr(value: String) = statementText(value, en)
    Text(tr("Ouverture sur imports|Opening from imports") + " · ${result.opening} XAF")
    Text(tr("Situations|Statements") + " · ${result.gross} XAF")
    Text(tr("Avenants|Amendments") + " · ${result.change} XAF")
    Text(tr("Retenues|Retentions") + " · ${result.retained} XAF")
    Text(tr("Versements|Disbursements") + " · ${result.paid} XAF")
    Text(tr("Solde calculé|Calculated balance") + " · ${result.closing} XAF")
    Text(tr("Solde déclaré|Declared balance") + " · ${result.declared} XAF")
    Text(tr("Écart|Difference") + " · ${result.difference} XAF", style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun StatementPicker(proof: Boolean, en: Boolean, result: (List<String>?) -> Unit) {
    val scope = rememberCoroutineScope()
    val resolver = LocalContext.current.contentResolver
    val callback by rememberUpdatedState(result)
    var busy by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            busy = true
            scope.launch {
                val entry = withContext(Dispatchers.IO) {
                    runCatching {
                        require(uri.scheme == "content")
                        val limit = if (proof) 10 * 1024 * 1024 else 65536
                        val bytes = requireNotNull(resolver.openInputStream(uri)).use { input ->
                            val output = java.io.ByteArrayOutputStream()
                            val buf = ByteArray(8192)
                            while (true) {
                                val count = input.read(buf)
                                if (count == -1) break
                                require(count > 0 && output.size() + count <= limit)
                                output.write(buf, 0, count)
                            }
                            output.toByteArray()
                        }
                        if (proof) {
                            require(bytes.size >= 5 && bytes.copyOfRange(0, 5).contentEquals("%PDF-".toByteArray()))
                            listOf(statementHash(bytes))
                        } else statementImport(bytes)
                    }.getOrNull()
                }
                busy = false
                callback(entry)
            }
        }
    }
    OutlinedButton(enabled = !busy, onClick = {
        try {
            launcher.launch(if (proof) arrayOf("application/pdf") else arrayOf("text/csv", "text/plain", "application/csv", "application/vnd.ms-excel"))
        } catch (_: android.content.ActivityNotFoundException) { callback(null) }
    }) {
        Text(statementText(if (proof) "Lire le PDF justificatif|Read supporting PDF" else "Ouvrir le CSV|Open CSV", en))
    }
    if (busy) LinearProgressIndicator()
}

@Composable
fun StatementDesk(english: Boolean, history: List<List<String>>, append: (List<String>) -> Unit) {
    fun tr(value: String) = statementText(value, english)
    var batch by remember { mutableStateOf<List<String>?>(null) }
    var warning by remember { mutableStateOf<String?>(null) }
    var fields by remember { mutableStateOf(List(4) { "" }) }
    var preview by remember { mutableStateOf<StatementResult?>(null) }
    var reason by remember(preview) { mutableStateOf("") }
    var reference by remember(preview) { mutableStateOf("") }
    var proof by remember(preview) { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    val book = remember(history, history.size) {
        runCatching { StatementBook().also { history.forEach(it::applyRow) } }.getOrNull()
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(tr("Contrôle avant décompte|Pre-settlement review"), Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge)
        Text(tr("Sources locales non authentifiées. Aucun paiement, envoi ou visa.|Unauthenticated local inputs. No payment, transmission or approval."))
        if (book == null) {
            Text(tr("Journal incohérent. Écriture suspendue.|Invalid history. Saving suspended."), color = MaterialTheme.colorScheme.error)
            return@Column
        }
        Text(tr("CSV UTF-8 · 64 Kio et 250 lignes de données maximum. Références codées avec chiffres, sans données personnelles.|UTF-8 CSV · up to 64 KiB and 250 data rows. Use coded references with digits, no personal data."))
        Text(statementHeader, style = MaterialTheme.typography.bodySmall)
        Text("S1,2027-01-31,C1,10000,-200,500,4000")
        Text(tr("Mouvements en XAF, hors cumuls. Les situations excluent les avenants. Seuls les avenants peuvent être négatifs.|Individual XAF movements, no running totals. Statements exclude amendments. Only amendments can be negative."))
        StatementPicker(false, english) { imported ->
            warning = if (imported == null) "CSV invalide ou illisible.|Invalid or unreadable CSV."
                else statementIssue(history, imported)
            batch = imported?.takeIf { warning == null }
        }
        val ready = batch
        if (ready != null) {
            val decoded = remember(ready) { parseStatement(ready[2], ready[1]) }
            Text("${decoded.size} " + tr("mouvements|movements") + " · ${decoded.minOf { it.day }} — ${decoded.maxOf { it.day }}")
            Text(tr("Contrats|Contracts") + " · " + decoded.map { it.contract }.distinct().joinToString())
            Text("SHA-256 · ${ready[1]}", style = MaterialTheme.typography.bodySmall)
            Button(onClick = {
                if (batch == ready) {
                    batch = null
                    warning = statementIssue(history, ready)
                    if (warning == null) {
                        preview = null
                        append(ready)
                    }
                }
            }) { Text(tr("Importer localement|Import locally")) }
            TextButton(onClick = { batch = null }) { Text(tr("Annuler|Cancel")) }
        }
        warning?.let { Text(tr(it), color = MaterialTheme.colorScheme.error) }
        if (book.lines.isEmpty()) return@Column
        HorizontalDivider()
        Text(tr("Période incluse|Inclusive period"), style = MaterialTheme.typography.titleMedium)
        Text(tr("Ouverture calculée sur les seuls mouvements antérieurs importés. Saisissez le solde de clôture de votre référence indépendante.|Opening uses imported prior movements only. Enter the closing balance from your independent record."))
        Text(tr("Contrats|Contracts") + " · " + book.lines.values.map { it.contract }.distinct().joinToString())
        val labels = listOf("Contrat|Contract", "Début · AAAA-MM-JJ|From · YYYY-MM-DD",
            "Fin · AAAA-MM-JJ|To · YYYY-MM-DD", "Solde déclaré en XAF|Declared balance in XAF")
        fields.forEachIndexed { i, value ->
            OutlinedTextField(value, { next ->
                fields = fields.toMutableList().also { it[i] = next }
                preview = null
                warning = null
            }, Modifier.fillMaxWidth().testTag("statement-$i"), singleLine = true, label = { Text(tr(labels[i])) })
        }
        val input = fields.map { it.trim() }
        Button(onClick = {
            preview = runCatching { book.calculate(input) }.getOrNull()
            warning = if (preview == null) "Contrat, période sans mouvement ou solde invalide.|Invalid contract, empty period or invalid balance." else null
        }, modifier = Modifier.testTag("statement-calculate")) { Text(tr("Calculer l’écart|Calculate difference")) }
        val current = preview
        if (current != null) {
            StatementSummary(current, english)
            val gap = current.difference.signum() != 0
            if (gap) {
                Text(tr("Un écart requiert une justification. Seule l’empreinte du PDF de 10 Mio maximum est conservée avec sa référence.|A difference needs evidence. Only the digest of the PDF up to 10 MiB is retained with its reference."))
                Box {
                    OutlinedButton(onClick = { menu = true }) {
                        Text(tr(statementReasons[reason] ?: "Choisir le motif|Choose a reason"))
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        statementReasons.forEach { (key, label) ->
                            DropdownMenuItem(text = { Text(tr(label)) }, onClick = { reason = key; menu = false })
                        }
                    }
                }
                OutlinedTextField(reference, { reference = it }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(tr("Référence du justificatif|Evidence reference")) })
                key(current) {
                    StatementPicker(true, english) { read ->
                        proof = read?.firstOrNull().orEmpty()
                        warning = if (proof.isEmpty()) "PDF invalide ou illisible.|Invalid or unreadable PDF." else null
                    }
                }
                if (proof.isNotEmpty()) Text("SHA-256 · $proof", style = MaterialTheme.typography.bodySmall)
            }
            Button(onClick = {
                if (preview == current) {
                    val support = if (gap) listOf(reason, reference.trim(), proof) else listOf("-", "-", "-")
                    val row = listOf("MATCH") + input + current.fingerprint + support
                    warning = statementIssue(history, row)
                    if (warning == null) {
                        preview = null
                        append(row)
                    }
                }
            }, enabled = !gap || (reason.isNotEmpty() && statementCode.matches(reference.trim()) && proof.isNotEmpty()),
                modifier = Modifier.testTag("statement-save")) { Text(tr("Consigner le contrôle|Record review")) }
        }
        TextButton(onClick = { expanded = !expanded }) { Text(tr("Imports et contrôles|Imports and reviews")) }
        if (expanded) {
            history.filter { it[0] == "CSV" }.forEach { source ->
                Text("SHA-256 · ${source[1]}", style = MaterialTheme.typography.bodySmall)
                Text(source[2], style = MaterialTheme.typography.bodyMedium)
            }
            book.checks.asReversed().forEach { (row, result) ->
                HorizontalDivider()
                Text("${row[1]} · ${row[2]} — ${row[3]}", style = MaterialTheme.typography.titleMedium)
                StatementSummary(result, english)
                if (book.calculate(row.subList(1, 5)).fingerprint != row[5])
                    Text(tr("Nouveaux mouvements. Recalcul requis.|New movements. Recalculation required."), color = MaterialTheme.colorScheme.error)
                if (row[6] != "-") {
                    Text(tr(statementReasons.getValue(row[6])) + " · " + row[7])
                    Text("SHA-256 · ${row[8]}", style = MaterialTheme.typography.bodySmall)
                    Text(tr("Justification déclarée, résolution à vérifier.|Reported explanation, resolution requires review."))
                }
            }
        }
    }
}
