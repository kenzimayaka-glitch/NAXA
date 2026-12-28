package cm.naxa.naxa360

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.delay

/** Only the current personal book. Visits have a scheduled start, not a verified arrival time. */
@Composable
internal fun PersonalVisitsReport(book: PersonalBook) {
    val locale=LocalConfiguration.current.locales[0]
    fun text(fr: String,en: String,ar: String)=when(locale.language) { "en"->en; "ar"->ar; else->fr }
    val day by produceState(LocalDate.now(book.zone),book) {
        while(true) {
            value=LocalDate.now(book.zone)
            val midnight=value.plusDays(1).atStartOfDay(book.zone).toInstant()
            delay(Duration.between(Instant.now(),midnight).toMillis().coerceIn(1000L,60000L))
        }
    }
    val lines=book.visits.filter {
        it.state==VisitState.DONE && it.start.atZone(book.zone).toLocalDate()==day &&
            book.permitted(it.owner) && it.outcome.isNotBlank()
    }.sortedBy { it.start }
    var expanded by remember(book,day) { mutableStateOf(false) }
    val date=DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(day)
    val hour=DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
    OutlinedCard(Modifier.fillMaxWidth().testTag("personal-visits-report")) {
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text(text("Mon rapport du jour","My daily report","تقريري اليومي"),
                Modifier.semantics { heading() },style=MaterialTheme.typography.titleMedium)
            Text(date+" · "+book.zone.id,style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
            Text(text("Visites prévues ce jour et marquées effectuées. Rapport personnel non transmis.",
                "Visits scheduled for today and marked complete. This personal report is not sent.",
                "الزيارات المجدولة اليوم والمسجلة كمكتملة. لم يُرسل هذا التقرير الشخصي."),
                style=MaterialTheme.typography.bodySmall)
            if(lines.isEmpty()) {
                Text(text("Aucune visite à afficher.","No visits to show.","لا توجد زيارات لعرضها."))
            } else {
                TextButton({ expanded=!expanded },Modifier.testTag("personal-visits-toggle")) {
                    val action=if(expanded) text("Masquer les résultats","Hide results","إخفاء النتائج")
                        else text("Voir les résultats","View results","عرض النتائج")
                    Text(action+" ("+lines.size+")")
                }
                if(expanded) for(line in lines) {
                    HorizontalDivider()
                    Text(hour.format(line.start.atZone(book.zone))+" · "+book.find(line.owner)?.name.orEmpty(),
                        style=MaterialTheme.typography.titleSmall)
                    Text(line.purpose,style=MaterialTheme.typography.bodySmall)
                    Text(line.outcome,Modifier.testTag("personal-visits-result"))
                }
            }
        }
    }
}
