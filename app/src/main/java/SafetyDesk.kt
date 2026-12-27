package cm.naxa.btp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale

private val safetyTime = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm", Locale.ROOT)
    .withResolverStyle(ResolverStyle.STRICT)
private fun safetyNow() = LocalDateTime.now(ZoneId.of("Africa/Douala"))
private fun safetyDate(value: String) = runCatching { LocalDateTime.parse(value, safetyTime) }
    .getOrNull()?.takeIf { it.year in 1..9999 && it.format(safetyTime) == value }

private enum class SafetyEvent(val fr: String, val en: String) {
    GEAR("Équipement déclaré", "Equipment declaration"),
    ANOMALY("Anomalie d’équipement", "Equipment issue"),
    HAZARD("Observation de danger", "Hazard observation"),
    INCIDENT("Incident", "Incident"),
    ACK("Accusé humain déclaré", "Reported human acknowledgement"),
    ESCALATE("Escalade humaine déclarée", "Reported human escalation"),
    CHECK("Contrôle déclaré avec réserve", "Reported check with concern"),
    REVIEW("Contrôle déclaré sans réserve", "Reported check without concern");

    val equipment get() = this == GEAR || this == ANOMALY
    val report get() = this == HAZARD || this == INCIDENT
    val control get() = this == CHECK || this == REVIEW
    val linked get() = !(equipment || report)
    fun label(english: Boolean) = if (english) en else fr
}

private enum class SafetyGroup(val fr: String, val en: String) {
    PPE("Protection individuelle", "Personal protection"),
    SHARED("Protection collective", "Collective protection"),
    ACCESS("Accès", "Access"),
    ACTIVITY("Travaux", "Work activity"),
    MOVEMENT("Circulation", "Movement"),
    OTHER("Autre", "Other"),
    SITE("Responsable du site", "Site lead"),
    HSE("Responsable HSE", "HSE lead"),
    REVIEWER("Contrôleur compétent déclaré", "Reported competent reviewer");

    fun label(english: Boolean) = if (english) en else fr
}
private fun safetyOptions(kind: SafetyEvent) = when {
    kind.equipment -> listOf(SafetyGroup.PPE, SafetyGroup.SHARED, SafetyGroup.OTHER)
    kind.report -> listOf(SafetyGroup.ACCESS, SafetyGroup.ACTIVITY, SafetyGroup.MOVEMENT, SafetyGroup.OTHER)
    kind.control -> listOf(SafetyGroup.REVIEWER)
    else -> listOf(SafetyGroup.SITE, SafetyGroup.HSE)
}

private enum class SafetyError(val fr: String, val en: String) {
    FORMAT("Codes de quatre chiffres attendus. N’utilisez pas 0000.", "Use four-digit codes other than 0000."),
    TIME("Heure invalide, future ou antérieure à la référence.", "Invalid, future or out-of-order time."),
    DUPLICATE("Référence ou événement déjà consigné.", "Reference or event already recorded."),
    SOURCE("Vérifiez la référence et le type du signalement.", "Check the source ID and report type."),
    INVALID("Historique incohérent. Accès bloqué.", "Invalid log. Access blocked.")
}
private fun safetyCode(code: String, prefix: String) =
    code.startsWith(prefix) && code.length == prefix.length + 4 &&
        code.takeLast(4).all { it in '0'..'9' } && !code.endsWith("0000")

// No narrative or identifying fields. Scope is the caller's personal project journal.
private class SafetyLog {
    val events = linkedMapOf<String, List<String>>()
    val ack = mutableSetOf<String>()
    val escalated = mutableSetOf<String>()
    val reviews = mutableMapOf<String, List<String>>()
    private val proofs = mutableSetOf<String>()

    fun applyEvent(row: List<String>, now: LocalDateTime? = null): SafetyError? {
        if (row.size != 7) return SafetyError.FORMAT
        val kind = SafetyEvent.values().firstOrNull { it.name == row[0] } ?: return SafetyError.FORMAT
        if (!safetyCode(row[1], "R-") || !safetyCode(row[3], "Z-") || !safetyCode(row[5], "D-") ||
            safetyOptions(kind).none { it.name == row[6] }) return SafetyError.FORMAT
        val time = safetyDate(row[2]) ?: return SafetyError.TIME
        if (now != null && time > now) return SafetyError.TIME
        val id = row[1]
        val link = row[4]
        if (id in events || row[5] in proofs) return SafetyError.DUPLICATE
        when {
            kind.equipment -> {
                if (!safetyCode(link, "E-")) return SafetyError.FORMAT
                if (events.values.any { it[4] == link && it[2] == row[2] }) return SafetyError.DUPLICATE
            }
            kind.report -> if (link != "-") return SafetyError.FORMAT
            else -> {
                val source = events[link] ?: return SafetyError.SOURCE
                if (row[3] != source[3]) return SafetyError.SOURCE
                if (row[2] < source[2]) return SafetyError.TIME
                val original = SafetyEvent.valueOf(source[0])
                if (kind.control) {
                    if (!original.equipment) return SafetyError.SOURCE
                    val last = reviews[link]
                    if (last != null && row[2] <= last[2]) return SafetyError.TIME
                    reviews[link] = row
                } else {
                    if (!original.report && original != SafetyEvent.ANOMALY) return SafetyError.SOURCE
                    val registry = if (kind == SafetyEvent.ACK) ack else escalated
                    if (!registry.add(link)) return SafetyError.DUPLICATE
                }
            }
        }
        events[id] = row
        proofs.add(row[5])
        return null
    }

    fun figures(): List<Int> {
        val entries = events.values
        val tracked = entries.filter { it[0] in listOf("HAZARD", "INCIDENT", "ANOMALY") }
        return listOf(
            entries.count { it[0] == "GEAR" },
            entries.count { it[0] == "ANOMALY" },
            entries.count { it[0] == "HAZARD" },
            entries.count { it[0] == "INCIDENT" },
            tracked.count { it[1] !in ack },
            tracked.count { it[0] == "INCIDENT" && it[1] !in escalated },
            entries.count { it[0] in listOf("GEAR", "ANOMALY") && it[1] !in reviews },
            reviews.values.count { it[0] == "CHECK" },
            ack.size,
            escalated.size
        )
    }
}

private fun safetyRead(history: List<List<String>>): SafetyLog? {
    val log = SafetyLog()
    for (row in history) if (log.applyEvent(row) != null) return null
    return log
}

internal fun safetyAllowed(history: List<List<String>>, row: List<String>, now: LocalDateTime): Boolean {
    val log = safetyRead(history) ?: return false
    return log.applyEvent(row, now) == null
}

internal fun safetyCounts(history: List<List<String>>): List<Int>? =
    if (history.isEmpty()) null else safetyRead(history)?.figures()

@Composable
private fun SafetySelect(label: String, options: List<String>, tag: String, choose: (Int) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { menu = true }, modifier = Modifier.testTag(tag)) { Text(label) }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            options.forEachIndexed { index, value ->
                DropdownMenuItem(text = { Text(value) }, onClick = { menu = false; choose(index) })
            }
        }
    }
}

@Composable
private fun SafetyNumber(title: String, tag: String, value: String, update: (String) -> Unit) {
    OutlinedTextField(value = value, onValueChange = { digits ->
        if (digits.length <= 4 && digits.all { it in '0'..'9' }) update(digits)
    }, label = { Text(title) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth().testTag("safety." + tag))
}

@Composable
fun SafetyDesk(english: Boolean, history: List<List<String>>, append: (List<String>) -> Unit) {
    fun tr(fr: String, en: String) = if (english) en else fr
    var action by remember { mutableStateOf(SafetyEvent.GEAR) }
    var show by remember { mutableStateOf(false) }
    val log = safetyRead(history)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(tr("Journal HSE personnel", "Personal HSE log"), style = MaterialTheme.typography.titleLarge)
        Text(tr("En cas d’urgence, appliquez le protocole du site. Ce journal local n’alerte personne.",
            "In an emergency, follow the site protocol. This local log does not alert anyone."),
            color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleMedium)
        Text(tr("Codes anonymisés de quatre chiffres uniquement. Aucun nom ni détail personnel. Les contrôles, accusés et escalades sont déclarés, sans autorisation technique.",
            "Use anonymous four-digit codes only. No names or personal details. Checks, acknowledgements and escalations are reported only. No technical authorisation."))
        if (log == null) {
            Text(if (english) SafetyError.INVALID.en else SafetyError.INVALID.fr,
                color = MaterialTheme.colorScheme.error)
            return@Column
        }
        val choices = SafetyEvent.values()
        SafetySelect(action.label(english), choices.map { it.label(english) }, "safety.action") { action = choices[it] }
        key(action, history.size) {
            var ref by remember { mutableStateOf("") }
            var zone by remember { mutableStateOf("") }
            var equipment by remember { mutableStateOf("") }
            var source by remember { mutableStateOf("") }
            var evidence by remember { mutableStateOf("") }
            var at by remember { mutableStateOf(safetyNow().format(safetyTime)) }
            val groups = safetyOptions(action)
            var group by remember { mutableStateOf(groups.first()) }
            var error by remember { mutableStateOf<SafetyError?>(null) }
            if (action.linked) {
                SafetyNumber(if (action.control) tr("Déclaration d’équipement R-", "Equipment entry R-")
                    else tr("Signalement R-", "Report R-"), "source", source) { source = it }
                log.events["R-" + source]?.let {
                    Text(SafetyEvent.valueOf(it[0]).label(english) + " · " + it[3] + " · " + it[2])
                }
            }
            SafetyNumber(tr("Nouvelle entrée R-", "New entry R-"), "ref", ref) { ref = it }
            OutlinedTextField(value = at, onValueChange = { value ->
                if (value.length <= 16 && value.all { it in '0'..'9' || it in "- :" }) at = value
            }, label = { Text(tr("Douala · AAAA-MM-JJ HH:mm", "Douala · YYYY-MM-DD HH:mm")) },
                singleLine = true, modifier = Modifier.fillMaxWidth().testTag("safety.at"))
            if (!action.linked) SafetyNumber(tr("Zone Z-", "Area Z-"), "zone", zone) { zone = it }
            if (action.equipment) SafetyNumber(tr("Équipement E-", "Equipment E-"), "gear", equipment) { equipment = it }
            SafetyNumber(tr("Justificatif D-", "Evidence D-"), "proof", evidence) { evidence = it }
            if (groups.size > 1) {
                SafetySelect(group.label(english), groups.map { it.label(english) }, "safety.group") { group = groups[it] }
            } else Text(group.label(english))
            error?.let {
                Text(if (english) it.en else it.fr, color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            Button(onClick = {
                val link = when {
                    action.equipment -> "E-" + equipment
                    action.linked -> "R-" + source
                    else -> "-"
                }
                val location = if (action.linked) log.events[link]?.get(3) else "Z-" + zone
                if (location == null) error = SafetyError.SOURCE
                else {
                    val row = listOf(action.name, "R-" + ref, at, location, link, "D-" + evidence, group.name)
                    val fresh = safetyRead(history)
                    error = if (fresh == null) SafetyError.INVALID else fresh.applyEvent(row, safetyNow())
                    if (error == null) append(row)
                }
            }, modifier = Modifier.fillMaxWidth().testTag("safety.save")) {
                Text(tr("Inscrire dans mon journal", "Add to my log"))
            }
        }
        HorizontalDivider()
        Text(tr("Mes entrées sur cet appareil", "My entries on this device"), style = MaterialTheme.typography.titleMedium)
        Text(tr("Compte, site et dossier actuels uniquement. Les chiffres portent sur les entrées locales, pas sur tout le chantier.",
            "Current account, site and folder only. Counts cover local entries, not the entire project."))
        if (history.isEmpty()) {
            Text(tr("Aucune entrée disponible", "No entries available"))
        } else {
            val labels = if (english) listOf("Equipment declarations", "Equipment issues",
                "Hazard observations", "Incidents", "Reports without acknowledgement",
                "Incidents without recorded escalation", "Equipment entries without checks",
                "Latest checks with concerns", "Reported acknowledgements", "Reported escalations")
            else listOf("Déclarations d’équipement", "Anomalies d’équipement", "Observations de danger",
                "Incidents", "Signalements sans accusé", "Incidents sans escalade consignée",
                "Entrées d’équipement sans contrôle", "Derniers contrôles avec réserve",
                "Accusés déclarés", "Escalades déclarées")
            log.figures().forEachIndexed { index, value -> Text(labels[index] + " · " + value) }
            TextButton(onClick = { show = !show }) {
                Text(if (show) tr("Masquer les références", "Hide references")
                    else tr("Voir mes références", "Show my references"))
            }
            if (show) history.asReversed().forEach { row ->
                val type = SafetyEvent.valueOf(row[0])
                HorizontalDivider()
                Text(row[1] + " · " + type.label(english), style = MaterialTheme.typography.titleSmall)
                Text(row[2] + " · Douala · " + row[3])
                Text(listOf(row[4], row[5], SafetyGroup.valueOf(row[6]).label(english))
                    .filter { it != "-" }.joinToString(" · "))
                if (type.report || type == SafetyEvent.ANOMALY) {
                    if (row[1] !in log.ack) Text(tr("Accusé non consigné", "No acknowledgement recorded"))
                    if (row[1] !in log.escalated) Text(tr("Escalade non consignée", "No escalation recorded"))
                }
                if (type.equipment) log.reviews[row[1]]?.let { review ->
                    Text(SafetyEvent.valueOf(review[0]).label(english) + " · " + review[1])
                }
            }
        }
    }
}

