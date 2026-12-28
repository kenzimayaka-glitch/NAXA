package cm.naxa.naxa360

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

// Render a freshly authorized result of PerfBreakdown.load, never a cached total.
// Caller owns the permission/visibility state and localized title of the selected view.
@Composable
internal fun PerfEvidencePanel(
    slice: PerfSlice, groups: List<PerfGroup>, title: String, visible: Boolean,
    onEvidence: (PerfLine) -> Unit
) {
    if (!visible || groups.any { group -> group.proof.any { it.slice != slice } }) return
    val locale = LocalConfiguration.current.locales[0]
    val dates = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    val number = NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 340 }
    val empty = when (locale.language) {
        "ar" -> "لا توجد قياسات لهذه الفترة"
        "en" -> "No observations for this period"
        else -> "Aucune mesure sur cette période"
    }
    key(slice, groups) {
        var open by remember { mutableStateOf<String?>(null) }
        Column(Modifier.fillMaxWidth().testTag("perf-evidence")) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            Text(dates.format(slice.period.start) + " – " + dates.format(slice.period.endExclusive.minusDays(1)))
            if (groups.isEmpty()) Text(empty) else {
                val total = groups.fold(BigDecimal.ZERO) { sum, group -> sum + group.amount }
                Text(number.format(total) + " " + slice.metric.unit, style = MaterialTheme.typography.headlineSmall)
                groups.forEach { group ->
                    HorizontalDivider()
                    TextButton(onClick = { open = if (open == group.label) null else group.label }) {
                        Text(group.label + " · " + number.format(group.amount) + " " + slice.metric.unit)
                    }
                    if (open == group.label) group.proof.forEach { line ->
                        TextButton(onClick = { onEvidence(line) }) {
                            Text(dates.format(line.day) + " · " + number.format(line.value) +
                                " " + slice.metric.unit + " · v" + line.revision)
                        }
                    }
                }
            }
        }
    }
}
