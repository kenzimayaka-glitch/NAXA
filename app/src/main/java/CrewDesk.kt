package cm.naxa.btp

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

private enum class CrewForm(val title: String, vararg val fields: String) {
    BOOK("Affectation|Assignment", "Référence du poste|Shift reference", "Site|Site", "Lot|Work package",
        "Équipe / capacité|Team / capacity", "Engin ou -|Machine or -",
        "Matricules et rôles|Staff IDs and roles", "Date, début et fin|Date, start and end"),
    CLOCK("Pointage|Attendance", "Référence du poste|Shift reference", "Matricule|Staff ID",
        "Date, arrivée et sortie|Date, arrival and departure", "Pauses ou -|Breaks or -"),
    FIX("Correction|Correction", "Référence du poste|Shift reference", "Matricule|Staff ID",
        "Date, arrivée et sortie|Date, arrival and departure", "Pauses ou -|Breaks or -",
        "Anomalie et motif de correction|Discrepancy and reason"),
    NOTE("Visa déclaré|Reported review", "Référence du poste|Shift reference", "Matricule|Staff ID",
        "Référence du visa externe|External review reference")
}

private data class CrewSpan(val start: LocalDateTime, val end: LocalDateTime) {
    fun intersects(other: CrewSpan) = start < other.end && other.start < end
    fun contains(other: CrewSpan) = start <= other.start && end >= other.end
    fun minutes(from: LocalDateTime = start, until: LocalDateTime = end) =
        Duration.between(maxOf(start, from), minOf(end, until)).toMinutes().coerceAtLeast(0)
}

private fun crewSpan(raw: String): CrewSpan {
    require(raw.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2} [0-9]{2}:[0-9]{2} [0-9]{2}:[0-9]{2}")))
    val (date, first, last) = raw.split(' ')
    val day = LocalDate.parse(date)
    val start = day.atTime(LocalTime.parse(first))
    val end = day.atTime(LocalTime.parse(last))
    require(start != end)
    return CrewSpan(start, if (end < start) end.plusDays(1) else end)
}

internal data class CrewTotals(val minutes: Long, val nextDay: Long, val night: Long)

internal fun crewTotals(slot: String, breaks: String): CrewTotals {
    val work = crewSpan(slot)
    val day = work.start.toLocalDate()
    val midnight = day.plusDays(1).atStartOfDay()
    val pauses = if (breaks == "-") emptyList() else breaks.split(',').map { raw ->
        val item = raw.trim()
        require(item.matches(Regex("[0-9]{2}:[0-9]{2}-[0-9]{2}:[0-9]{2}")))
        fun instant(time: String): LocalDateTime {
            val at = day.atTime(LocalTime.parse(time))
            return if (at < work.start) at.plusDays(1) else at
        }
        val pause = CrewSpan(instant(item.take(5)), instant(item.takeLast(5)))
        require(pause.start < pause.end && work.contains(pause))
        pause
    }.sortedBy { it.start }
    require(pauses.zipWithNext().none { (a, b) -> a.intersects(b) })
    fun net(from: LocalDateTime, until: LocalDateTime) =
        work.minutes(from, until) - pauses.sumOf { it.minutes(from, until) }
    val total = net(work.start, work.end)
    require(total > 0)
    val night = (-1L..1L).sumOf { offset ->
        net(day.plusDays(offset).atTime(22, 0), day.plusDays(offset + 1).atTime(6, 0))
    }
    return CrewTotals(total, net(midnight, work.end), night)
}

private data class CrewBooking(val team: String, val machine: String, val roster: Set<String>, val span: CrewSpan)
private class CrewProblem(val reason: String) : IllegalArgumentException()
private fun crewRequire(ok: Boolean, reason: String) { if (!ok) throw CrewProblem(reason) }
private fun crewCode(raw: String): String {
    val code = raw.trim().uppercase()
    crewRequire(code.matches(Regex("[A-Z0-9][A-Z0-9_.-]{0,39}")),
        "Vérifiez les identifiants.|Check identifiers.")
    return code
}

private class CrewRegister {
    val shifts = linkedMapOf<String, CrewBooking>()
    val clocks = mutableMapOf<Pair<String,String>, List<String>>()
    private val reviews = mutableSetOf<Pair<String,String>>()
    fun accept(row: List<String>) {
        val kind = CrewForm.valueOf(row.first())
        val revised = kind == CrewForm.FIX || kind == CrewForm.NOTE
        crewRequire(row.size == 1 + kind.fields.size + (if (revised) 1 else 0) &&
            row.all { s -> s.isNotBlank() && s == s.trim() && s.length <= 160 && s.none { it.isISOControl() } },
            "Renseignez tous les champs, 160 caractères maximum chacun.|Complete every field, up to 160 characters each.")
        val ref = crewCode(row[1])
        if (kind == CrewForm.BOOK) {
            crewRequire(ref !in shifts, "Ce poste existe déjà.|Shift already recorded.")
            val teamSpec = row[4].split('/')
            val capacity = teamSpec.getOrNull(1)?.trim()?.toIntOrNull() ?: 0
            val team = crewCode(teamSpec.first())
            val machine = if (row[5] == "-") "-" else crewCode(row[5])
            val people = row[6].split(',').map {
                crewRequire(it.count { c -> c == ':' } == 1 && it.substringAfter(':').isNotBlank(),
                    "Précisez le rôle de chaque personne.|Enter a role for each person.")
                crewCode(it.substringBefore(':'))
            }
            crewRequire(teamSpec.size == 2 && people.size <= capacity && people.distinct().size == people.size,
                "Capacité dépassée ou matricule répété.|Capacity exceeded or duplicate staff ID.")
            val span = crewSpan(row[7])
            for ((key, booked) in shifts) {
                if (!span.intersects(booked.span)) continue
                crewRequire(team != booked.team && (machine == "-" || machine != booked.machine) &&
                    people.none { it in booked.roster }, "Conflit avec le poste $key.|Conflict with shift $key.")
            }
            shifts[ref] = CrewBooking(team, machine, people.toSet(), span)
            return
        }
        val person = crewCode(row[2])
        val key = ref to person
        val booked = shifts[ref] ?: throw CrewProblem("Poste inconnu.|Unknown shift.")
        crewRequire(person in booked.roster, "Matricule absent de ce poste.|Staff ID not assigned to this shift.")
        val previous = clocks[key]
        if (revised) {
            crewRequire(previous != null && row.last() == revision(key).toString(),
                "Pointage absent ou version dépassée.|Missing or outdated attendance record.")
        }
        if (kind == CrewForm.NOTE) {
            crewRequire(reviews.add(key), "Visa déjà déclaré.|Review already recorded.")
            return
        }
        crewRequire(kind != CrewForm.CLOCK || previous == null,
            "Utilisez la correction motivée.|Use a correction with a reason.")
        crewRequire(booked.span.contains(crewSpan(row[3])),
            "Heures hors du poste réservé.|Times outside the reserved shift.")
        val totals = crewTotals(row[3], row[4])
        if (previous != null) {
            crewRequire(previous[3] != row[3] || previous[4] != row[4],
                "Le pointage est inchangé.|Attendance is unchanged.")
            crewRequire(row[5].length >= 3, "Décrivez la correction.|Describe the correction.")
        }
        require(totals.minutes > 0)
        clocks[key] = row
        reviews.remove(key)
    }
    fun revision(key: Pair<String,String>): Int = clocks[key]?.let {
        if (it[0] == "CLOCK") 1 else it.last().toInt() + 1
    } ?: 0
    fun reviewed(key: Pair<String,String>) = key in reviews
}

internal fun crewIssue(history: List<List<String>>, candidate: List<String>? = null): String? {
    val journal = CrewRegister()
    try {
        history.forEach(journal::accept)
    } catch (_: Exception) {
        return "Journal incohérent. Écriture suspendue.|Inconsistent history. Saving suspended."
    }
    return try {
        if (candidate != null) journal.accept(candidate)
        null
    } catch (e: CrewProblem) {
        e.reason
    } catch (_: Exception) {
        "Vérifiez la date, les heures et les pauses sans chevauchement.|Check the date, times and non-overlapping breaks."
    }
}

@Composable
fun CrewDesk(english: Boolean, history: List<List<String>>, append: (List<String>) -> Unit) {
    fun tr(text: String) = if (english) text.substringAfter('|') else text.substringBefore('|')
    var mode by remember { mutableStateOf(CrewForm.BOOK) }
    var menu by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf(false) }
    var drafts by remember { mutableStateOf(mapOf<CrewForm, List<String>>()) }
    var pending by remember { mutableStateOf<List<String>?>(null) }
    var warning by remember { mutableStateOf<String?>(null) }
    val values = drafts[mode] ?: List(mode.fields.size) { "" }
    val error = crewIssue(history)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(tr("Équipes et horaires|Crews and shifts"), Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge)
        Text(tr("Calendrier local du projet. Visa humain à vérifier. Aucune sanction ni paie automatique.|Local project calendar. Human review requires verification. No automatic penalties or payroll."))
        if (error != null) {
            Text(tr(error), color = MaterialTheme.colorScheme.error)
            return@Column
        }
        val book = CrewRegister().also { history.forEach(it::accept) }
        Box {
            OutlinedButton(onClick = { menu = true }, modifier = Modifier.testTag("crew-mode")) {
                Text(tr(mode.title))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                CrewForm.entries.forEach { form ->
                    DropdownMenuItem(text = { Text(tr(form.title)) }, onClick = {
                        mode = form
                        pending = null
                        warning = null
                        menu = false
                    })
                }
            }
        }
        if (mode == CrewForm.BOOK) Text(tr("Exemple · T1/2 et A1:Chef, B2:Pose|Example · T1/2 and A1:Lead, B2:Fitter"))
        if (mode != CrewForm.NOTE) Text(tr("Heure locale · 2027-01-31 21:00 05:00. Une fin plus tôt indique le lendemain.|Local time · 2027-01-31 21:00 05:00. Earlier end times mean the following day."))
        if (mode == CrewForm.CLOCK || mode == CrewForm.FIX)
            Text(tr("Pauses · 23:50-00:15, 02:00-02:10|Breaks · 23:50-00:15, 02:00-02:10"))
        values.forEachIndexed { i, value ->
            OutlinedTextField(value, { next ->
                drafts = drafts + (mode to values.toMutableList().also { it[i] = next })
                warning = null
                pending = null
            }, Modifier.fillMaxWidth().testTag("crew-$i"), singleLine = true,
                isError = value.length > 160, label = { Text(tr(mode.fields[i])) })
        }
        warning?.let { Text(tr(it), color = MaterialTheme.colorScheme.error) }
        val preview = pending
        if (preview == null) {
            Button(onClick = {
                val row = listOf(mode.name) + values.map { it.trim() }
                val key = row[1].uppercase() to row[2].uppercase()
                val entry = if (mode == CrewForm.FIX || mode == CrewForm.NOTE)
                    row + book.revision(key).toString() else row
                warning = crewIssue(history, entry)
                if (warning == null) pending = entry
            }, modifier = Modifier.testTag("crew-review")) { Text(tr("Relire|Review")) }
        } else {
            Text(values.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
            if (mode == CrewForm.FIX || mode == CrewForm.CLOCK)
                Text("${crewTotals(preview[3], preview[4]).minutes} min " + tr("hors pauses|excluding breaks"))
            Button(onClick = {
                if (pending == preview) {
                    pending = null
                    warning = crewIssue(history, preview)
                    if (warning == null) append(preview)
                }
            }, modifier = Modifier.testTag("crew-save")) { Text(tr("Enregistrer localement|Save locally")) }
        }
        TextButton(onClick = {
            drafts = drafts - mode
            warning = null
            pending = null
        }) { Text(tr("Effacer la saisie|Clear entry")) }
        if (history.isNotEmpty()) {
            HorizontalDivider()
            Text(tr("Calendrier et heures nettes|Schedule and net hours"), style = MaterialTheme.typography.titleMedium)
            Text(tr("Nuit indicative · 22 h–6 h. Minutes après minuit incluses dans le total.|Indicative night period · 22:00–06:00. Minutes after midnight included in total."))
            book.shifts.entries.sortedBy { it.value.span.start }.forEach { (ref, shift) ->
                Text("$ref · ${shift.span.start} → ${shift.span.end}", style = MaterialTheme.typography.titleSmall)
                val source = history.first { it[0] == "BOOK" && it[1].uppercase() == ref }
                Text(source.subList(2, 7).joinToString(" · "))
                shift.roster.sorted().forEach { person ->
                    val key = ref to person
                    val row = book.clocks[key]
                    if (row == null) Text("$person · " + tr("Non pointé|No attendance yet"))
                    else {
                        val t = crewTotals(row[3], row[4])
                        val status = if (book.reviewed(key)) tr("Visa déclaré, à vérifier|Review reported, unverified")
                            else tr("Validation attendue|Awaiting review")
                        Text("$person · v${book.revision(key)} · ${t.minutes} min · $status")
                        Text(tr("Après minuit|After midnight") + " · ${t.nextDay} min · " +
                            tr("Nuit|Night") + " · ${t.night} min")
                    }
                }
            }
            TextButton(onClick = { details = !details }) { Text(tr("Historique des saisies|Entry history")) }
            if (details) history.asReversed().forEach { row ->
                val form = CrewForm.valueOf(row[0])
                Text(tr(form.title) + " · " + row.drop(1).take(form.fields.size).joinToString(" · "))
            }
        }
    }
}
