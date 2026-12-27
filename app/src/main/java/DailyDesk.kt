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
import java.time.LocalDate

private enum class DailyAction(val label: String, vararg val fields: String) {
    BRIEF("Briefing|Briefing", "Code briefing|Briefing ID", "Jour|Day", "Code zone|Zone ID",
        "Activité du jour|Today's activity", "Compte responsable de zone|Zone lead account",
        "Consigne|Instruction", "Comptes attendus|Expected accounts",
        "Comptes pointés|Checked-in accounts", "Référence du pointage|Attendance record"),
    TASK("Affectation|Assignment", "Code tâche|Task ID", "Code briefing|Briefing ID",
        "Travail prévu|Planned work", "Compte affecté|Assigned account",
        "Référence de l’habilitation|Permission record", "Échéance|Due date"),
    BLOCK("Blocage|Block", "Code tâche|Task ID", "Jour|Day", "Obstacle|Obstacle"),
    RESUME("Reprise|Resume", "Code tâche|Task ID", "Jour|Day", "Preuve de levée|Resolution evidence"),
    DONE("Réalisation|Completion", "Code tâche|Task ID", "Jour|Day", "Preuve des travaux|Work evidence"),
    LOG("Journal|Daily log", "Code briefing|Briefing ID", "Révision|Revision",
        "Effectif pointé|Checked-in count", "Référence du pointage|Attendance record",
        "Codes des tâches terminées ou –|Completed task IDs or –", "Travaux et écarts|Work and discrepancies",
        "Justificatif du jour|Daily evidence", "Météo|Weather",
        "Source météo (facultatif)|Weather source (optional)")
}

private fun String.dailyText(en: Boolean) = if (en) substringAfter('|') else substringBefore('|')
private data class DailyBrief(val day: LocalDate, val zone: String, val people: Set<String>, val proof: String)
private data class DailyTask(val brief: DailyBrief, val account: String, var day: LocalDate, var state: DailyAction)

// Project isolation and durable writes belong to the caller. Every row is checked in sequence.
internal fun replayDaily(rows: List<List<String>>, english: Boolean = false) {
    val briefs = mutableMapOf<String, DailyBrief>()
    val tasks = mutableMapOf<String, DailyTask>()
    val revisions = mutableMapOf<String, Int>()
    val seen = mutableSetOf<List<String>>()
    fun verify(ok: Boolean, reason: String) = require(ok) { reason.dailyText(english) }
    fun date(s: String): LocalDate = s.takeIf { it.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")) }
        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        ?: throw IllegalArgumentException("Date invalide (AAAA-MM-JJ).|Invalid date (YYYY-MM-DD).".dailyText(english))
    fun code(s: String): String {
        verify(s.matches(Regex("[a-zA-Z0-9][a-zA-Z0-9_.@-]{0,63}")),
            "Utilisez un code sans espace de 1 à 64 caractères.|Use a 1–64 character ID without spaces.")
        return s
    }
    fun ids(s: String): Set<String> {
        val list = s.split(',').map { code(it.trim()) }
        verify(list.distinct().size == list.size, "Code en double.|Duplicate ID.")
        return list.toSet()
    }
    fun brief(id: String) = briefs[id] ?: throw IllegalArgumentException(
        "Briefing introuvable.|Unknown briefing.".dailyText(english))
    for (r in rows) {
        val action = DailyAction.entries.firstOrNull { it.name == r.firstOrNull() }
            ?: throw IllegalArgumentException("Action inconnue.|Unknown action.".dailyText(english))
        verify(r.size == action.fields.size + 1, "Fiche incomplète.|Incomplete record.")
        action.fields.forEachIndexed { i, label ->
            val value = r[i + 1]
            require(value == value.trim() && value.length <= 240 && value.none { it.isISOControl() } &&
                ((action == DailyAction.LOG && i == 8) || value.isNotBlank())) {
                label.dailyText(english) + " · " + "Champ invalide ou vide.|Invalid or empty field.".dailyText(english)
            }
        }
        verify(seen.add(r), "Déjà enregistré.|Already recorded.")
        when (action) {
            DailyAction.BRIEF -> {
                val id = code(r[1])
                val day = date(r[2])
                val zone = code(r[3])
                val expected = ids(r[7])
                val people = ids(r[8])
                verify(id !in briefs && briefs.values.none { it.day == day && it.zone == zone },
                    "Code ou briefing de zone déjà enregistré pour ce jour.|Duplicate ID or zone briefing for this day.")
                verify(expected.containsAll(people) && code(r[5]) in people,
                    "Vérifiez les présences et le pointage du responsable.|Check the roster and the lead’s attendance.")
                briefs[id] = DailyBrief(day, zone, people, r[9])
            }
            DailyAction.TASK -> {
                val b = brief(r[2])
                verify(code(r[1]) !in tasks, "Code tâche déjà utilisé.|Task ID already used.")
                verify(r[4] in b.people, "Compte absent du pointage.|Account missing from attendance.")
                verify(date(r[6]) >= b.day, "Échéance avant le briefing.|Due date before briefing.")
                tasks[r[1]] = DailyTask(b, r[4], b.day, action)
            }
            DailyAction.BLOCK, DailyAction.RESUME, DailyAction.DONE -> {
                val t = tasks[r[1]] ?: throw IllegalArgumentException("Tâche introuvable.|Unknown task.".dailyText(english))
                val day = date(r[2])
                verify(day >= t.day, "Date antérieure au dernier relevé.|Date precedes the latest entry.")
                verify(t.state != DailyAction.DONE, "Tâche déjà terminée.|Task already completed.")
                verify((t.state == DailyAction.BLOCK) == (action == DailyAction.RESUME),
                    "Une reprise exige un blocage, un blocage exige une reprise.|Resume only a blocked task before continuing.")
                if (action == DailyAction.DONE) {
                    verify(briefs.values.any { it.day == day && it.zone == t.brief.zone && t.account in it.people },
                        "Pointage du jour requis dans cette zone.|Attendance required in this zone on this date.")
                }
                t.state = action
                t.day = day
            }
            DailyAction.LOG -> {
                val b = brief(r[1])
                val next = (revisions[r[1]] ?: 0) + 1
                verify(r[2] == next.toString(), "Révision attendue · $next|Expected revision · $next")
                verify(r[3] == b.people.size.toString() && r[4] == b.proof,
                    "Effectif ou référence de pointage différent du briefing.|Count or attendance record differs from briefing.")
                val finished = tasks.filterValues {
                    it.state == DailyAction.DONE && it.day == b.day && it.brief.zone == b.zone
                }.keys
                val declared = if (r[5] == "-" || r[5] == "–") emptySet() else ids(r[5])
                verify(declared == finished, "Vérifiez les tâches réalisées ce jour dans la zone.|Check completed tasks for this zone and day.")
                revisions[r[1]] = next
            }
        }
    }
}

@Composable
fun DailyDesk(english: Boolean, history: List<List<String>>, append: (List<String>) -> Unit) {
    fun tr(s: String) = s.dailyText(english)
    val invalid = remember(history) { runCatching { replayDaily(history) }.isFailure }
    if (invalid) {
        Text(tr("Historique incohérent. Saisie suspendue.|Inconsistent history. Entry paused."),
            color = MaterialTheme.colorScheme.error)
        return
    }
    var selected by remember { mutableStateOf(DailyAction.BRIEF) }
    val drafts = remember { mutableStateMapOf<DailyAction, List<String>>() }
    var error by remember(english) { mutableStateOf("") }
    var page by remember(history.size) { mutableIntStateOf(0) }
    var pending by remember { mutableStateOf<List<String>?>(null) }
    LaunchedEffect(history.size, pending) {
        pending?.takeIf { it in history }?.let { saved ->
            val action = DailyAction.valueOf(saved.first())
            if (drafts[action]?.map { it.trim() } == saved.drop(1)) drafts.remove(action)
            pending = null
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(tr("Équipe et travaux|Crew and work"), style = MaterialTheme.typography.titleLarge)
        Text(tr("Suivi local. Présences, habilitations et preuves déclarées, sans contrôle externe ni visa.|Local records. Attendance, permissions and evidence are self-reported, without external verification or approval."))
        DailyAction.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { item ->
                    FilterChip(selected == item, onClick = { selected = item; error = "" },
                        label = { Text(tr(item.label)) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("daily" + item.name))
                }
            }
        }
        Text(tr("Dates au format AAAA-MM-JJ. Séparez les codes par des virgules. Utilisez des références internes.|Use YYYY-MM-DD dates. Separate IDs with commas. Use internal references."),
            style = MaterialTheme.typography.bodyMedium)
        val values = drafts[selected] ?: List(selected.fields.size) { "" }
        key(selected) {
            selected.fields.forEachIndexed { index, field ->
                OutlinedTextField(value = values[index], onValueChange = { input ->
                    if (input.length <= 240) {
                        drafts[selected] = (drafts[selected] ?: values).toMutableList().also { it[index] = input }
                        error = ""
                    }
                }, label = { Text(tr(field)) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dailyField$index"))
            }
        }
        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("dailyError"))
        Button(onClick = {
            val row = listOf(selected.name) + values.map { it.trim() }
            try {
                replayDaily(history + listOf(row), english)
            } catch (failure: IllegalArgumentException) {
                error = failure.message.orEmpty()
                return@Button
            }
            error = ""
            pending = row
            append(row)
        }, modifier = Modifier.fillMaxWidth().testTag("dailySave")) {
            Text(tr("Enregistrer localement|Save locally"))
        }
        Text(tr("Historique|History") + " · " + history.size, style = MaterialTheme.typography.titleMedium)
        history.asReversed().drop(page * 4).take(4).forEach { row ->
            val kind = DailyAction.valueOf(row.first())
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(tr(kind.label) + " · " + row[1], style = MaterialTheme.typography.titleMedium)
                    kind.fields.forEachIndexed { i, title ->
                        if (kind == DailyAction.LOG && i == 8) {
                            Text(if (row[9].isBlank()) tr("Météo déclarée|Reported weather")
                                else tr("Observation avec source indiquée|Observation with cited source") + " · " + row[9])
                        } else Text(tr(title) + " · " + row[i + 1])
                    }
                }
            }
        }
        if (history.size > 4) Row {
            TextButton(onClick = { page-- }, enabled = page > 0) { Text(tr("Plus récent|Newer")) }
            TextButton(onClick = { page++ }, enabled = (page + 1) * 4 < history.size) { Text(tr("Plus ancien|Older")) }
        }
    }
}
