package cm.naxa.naxasecurity

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun SecurityIncidentNotesTimeline(incidentId: String, notes: List<SecurityIncidentNote>) {
    Text("Historique des notes chargées", modifier = Modifier.semantics { heading() },
        style = MaterialTheme.typography.titleSmall)
    val timeline = securityIncidentTimeline(incidentId, notes)
    if (timeline.isEmpty()) {
        Text("Aucune note chargée pour cet incident.")
    } else {
        timeline.forEach { entry ->
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                Text(entry.recordedAtLabel(), style = MaterialTheme.typography.labelMedium)
                Text(entry.text)
            }
        }
    }
}
