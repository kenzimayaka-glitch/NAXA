package cm.naxa.naxasecurity

import androidx.compose.runtime.mutableStateMapOf

internal data class SecurityIncidentDraft(
    val note: String = "",
    val target: String = "",
    val evidence: String = "",
)

/** Memory-only drafts; the screen creates a fresh store for every session/site generation. */
internal class SecurityIncidentDrafts {
    private val empty = SecurityIncidentDraft()
    private val data = mutableStateMapOf<String, SecurityIncidentDraft>()

    operator fun get(incidentId: String): SecurityIncidentDraft = data[incidentId] ?: empty

    fun update(incidentId: String, transform: (SecurityIncidentDraft) -> SecurityIncidentDraft) {
        if (incidentId.isBlank()) return
        val updated = transform(get(incidentId))
        if (updated == empty) data.remove(incidentId) else data[incidentId] = updated
    }

    fun remove(incidentId: String) {
        data.remove(incidentId)
    }

    fun retain(visibleIncidentIds: Set<String>) {
        data.keys.toList().filterNot(visibleIncidentIds::contains).forEach { data.remove(it) }
    }
}
