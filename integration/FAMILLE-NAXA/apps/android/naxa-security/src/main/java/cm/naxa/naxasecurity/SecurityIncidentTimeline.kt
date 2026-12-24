package cm.naxa.naxasecurity

import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal data class SecurityIncidentNote(
    val incidentId: String,
    val text: String,
    val recordedAt: String,
)

private val incidentDateFormat = DateTimeFormatter
    .ofPattern("dd/MM/yyyy 'à' HH:mm 'WAT'", Locale.FRENCH)
    .withZone(ZoneId.of("Africa/Douala"))

private fun String.incidentInstant(): Instant? =
    runCatching { OffsetDateTime.parse(this).toInstant() }.getOrNull()

internal fun SecurityIncidentNote.recordedAtLabel(): String =
    recordedAt.incidentInstant()?.let(incidentDateFormat::format) ?: "Date non renseignée"

// Repository reads newest first to preserve its existing result window. Display
// only the selected incident's returned notes, oldest first, without inventing events.
internal fun securityIncidentTimeline(
    incidentId: String,
    notes: List<SecurityIncidentNote>,
): List<SecurityIncidentNote> {
    if (incidentId.isBlank()) return emptyList()
    return notes.asSequence()
        .filter { it.incidentId == incidentId && it.text.isNotBlank() }
        .map { it to it.recordedAt.incidentInstant() }
        .sortedWith(compareBy<Pair<SecurityIncidentNote, Instant?>> { it.second == null }.thenBy { it.second })
        .map { it.first }
        .toList()
}

internal fun securityIncidentStateLabel(state: String): String = when (state) {
    "new" -> "Nouveau"
    "review" -> "En examen"
    "confirmed" -> "Confirmé"
    "assigned" -> "Affecté"
    "in_progress" -> "En cours"
    "waiting_information" -> "En attente d’informations"
    "waiting_third_party" -> "En attente d’un tiers"
    "resolved" -> "Résolu"
    "closed" -> "Clôturé"
    "reopened" -> "Rouvert"
    else -> "État non reconnu"
}
