package cm.naxa.naxa360

import androidx.compose.foundation.Canvas
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private fun Locale.perf(fr: String, en: String, ar: String) = when (language) {
    "ar" -> ar
    "en" -> en
    else -> fr
}

internal fun Locale.lensTitle(view: PerfLens) = when (view) {
    PerfLens.INDIVIDUAL -> perf("Individuelle", "Individual", "الفرد")
    PerfLens.TEAM -> perf("Équipe", "Team", "الفريق")
    PerfLens.HIERARCHY -> perf("Hiérarchie", "Hierarchy", "التسلسل الإداري")
    PerfLens.GEOGRAPHY -> perf("Territoires", "Territories", "المناطق")
    PerfLens.TIME -> perf("Périodes", "Periods", "الفترات")
    PerfLens.PRODUCT -> perf("Produits", "Products", "المنتجات")
    PerfLens.FINANCE -> perf("Finances", "Finance", "المالية")
    PerfLens.COMPARISON -> perf("Comparaison", "Comparison", "المقارنة")
    PerfLens.FORECAST -> perf("Prévisions", "Forecast", "التوقعات")
    PerfLens.CORRECTION -> perf("Corrections", "Corrections", "التصحيحات")
    PerfLens.CLIENT -> perf("Clients", "Customers", "العملاء")
    PerfLens.COMPENSATION -> perf("Rémunération", "Compensation", "الأجور")
}

@Composable private fun PerfUnavailable(locale: Locale) {
    Text(locale.perf("Vue indisponible", "View unavailable", "العرض غير متاح"),
        Modifier.testTag("perf-unavailable"))
}

// This screen expects a preloaded local snapshot, never a network read on the UI thread.
// Scope, visibility or entitlement changes must invalidate the host epoch.
@Composable internal fun PerfDeskScreen(desk: PerfDesk, visible: Boolean, epoch: Long) {
    val locale = LocalConfiguration.current.locales[0]
    if (!visible) return
    val choices = desk.choices().filter { desk.details(it) }
    if (choices.isEmpty()) {
        PerfUnavailable(locale)
        return
    }
    key(desk, epoch, choices) {
        var chosen by remember { mutableStateOf<PerfSlice?>(null) }
        val root=LocalContext.current.noBackupFilesDir
        val bookmark=remember(root) { PerfBookmark(root) }
        val viewer=choices.first().reader
        var recent by remember { mutableStateOf<PerfSlice?>(null) }
        LaunchedEffect(viewer) {
            val saved=withContext(Dispatchers.IO) {
                runCatching { bookmark.restore(viewer,choices) { desk.details(it) } }.getOrNull()
            }
            if(saved!=null && desk.details(saved))recent=saved
        }
        val slice = chosen
        LaunchedEffect(slice) {
            if(slice!=null && desk.details(slice)) {
                val saved=withContext(Dispatchers.IO) { runCatching { bookmark.save(slice) { desk.details(it) } }.isSuccess }
                if(saved && desk.details(slice))recent=slice
            }
        }
        val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
        key(slice) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (slice == null) {
                    Text(locale.perf("Vues de pilotage", "Performance views", "عروض الأداء"),
                        Modifier.fillMaxWidth().wrapContentHeight().semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
                    recent?.takeIf { desk.details(it) }?.let { previous ->
                        FilledTonalButton({ if(desk.details(previous))chosen=previous },Modifier.testTag("perf-recent")) {
                            Text(locale.perf("Reprendre","Resume","استئناف")+" · "+locale.lensTitle(previous.lens))
                        }
                    }
                    for (item in choices) {
                        OutlinedButton(onClick = { if (desk.details(item)) chosen = item },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .testTag("perf-lens-" + item.lens.name)) {
                            Text(locale.lensTitle(item.lens) + " · " + item.product + " · " + item.metric.code +
                                "\n" + date.format(item.period.start) + " – " + date.format(item.period.endExclusive.minusDays(1)))
                        }
                    }
                } else {
                    androidx.activity.compose.BackHandler { chosen = null }
                    TextButton({ chosen = null }, Modifier.testTag("perf-index")) {
                        Text(locale.perf("Toutes les vues", "All views", "كل العروض"))
                    }
                    val groups = remember(slice) { runCatching { desk.load(slice) }.getOrNull() }
                    if (groups == null || !desk.details(slice)) PerfUnavailable(locale)
                    else {
                        val title = locale.lensTitle(slice.lens)
                        Text(title + " · " + slice.product, Modifier.semantics { heading() },
                            style = MaterialTheme.typography.headlineSmall)
                        Text(slice.metric.code + " · " + date.format(slice.period.start) + " – " +
                            date.format(slice.period.endExclusive.minusDays(1)))
                        PerfBars(desk, slice, groups, locale)
                    }
                }
            }
        }
    }
}

@Composable private fun PerfBars(desk: PerfDesk, slice: PerfSlice, groups: List<PerfGroup>, locale: Locale) {
    if (groups.isEmpty()) {
        Text(locale.perf("Aucune mesure", "No observations", "لا توجد قياسات"))
        return
    }
    val format = NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 340 }
    fun value(amount: BigDecimal) = format.format(amount) + " " + slice.metric.unit
    val total = groups.fold(BigDecimal.ZERO) { sum, item -> sum + item.amount }
    val low = groups.minOf { it.amount }.min(BigDecimal.ZERO)
    val high = groups.maxOf { it.amount }.max(BigDecimal.ZERO)
    val span = high - low
    fun position(x: BigDecimal) = if (span.signum() == 0) 0f else
        (x - low).divide(span, 8, RoundingMode.HALF_UP).toFloat()
    val zero = position(BigDecimal.ZERO)
    val palette = MaterialTheme.colorScheme
    var open by remember { mutableStateOf<Int?>(null) }
    var line by remember { mutableStateOf<PerfLine?>(null) }
    var blocked by remember { mutableStateOf(false) }
    if (blocked || !desk.details(slice)) {
        PerfUnavailable(locale)
        return
    }
    Text(value(total), Modifier.testTag("perf-total"), style = MaterialTheme.typography.headlineMedium)
    groups.forEachIndexed { index, group ->
        val end = position(group.amount)
        val tint = if (group.amount.signum() < 0) palette.error else palette.primary
        TextButton(onClick = {
            if (!desk.details(slice)) blocked = true
            else {
                open = if (open == index) null else index
                line = null
            }
        }, modifier = Modifier.fillMaxWidth().testTag("perf-group-" + index)) {
            Column(Modifier.fillMaxWidth()) {
                Text(group.label + " · " + value(group.amount), color = palette.onSurface)
                Canvas(Modifier.fillMaxWidth().height(16.dp)) {
                    fun x(fraction: Float) = size.width *
                        (if (layoutDirection == LayoutDirection.Rtl) 1f - fraction else fraction)
                    val origin = x(zero)
                    val tip = x(end)
                    drawRect(tint, Offset(minOf(origin, tip), size.height * .25f),
                        Size(kotlin.math.abs(tip - origin), size.height * .5f))
                    drawLine(palette.outline, Offset(origin, 0f), Offset(origin, size.height), 2f)
                }
            }
        }
        if (open == index) {
            for ((n, item) in group.proof.withIndex()) {
                TextButton(onClick = {
                    line = runCatching { desk.resolve(item) }.getOrNull()
                    blocked = line == null
                }, modifier = Modifier.testTag("perf-line-" + n)) {
                    Text(item.day.toString() + " · " + value(item.value) + " · v" + item.revision)
                }
            }
            line?.let { evidence ->
                Text(locale.perf("Source", "Source", "المصدر") + " · " + slice.metric.source +
                    "\n" + evidence.id + " · v" + evidence.revision + " · " + value(evidence.value),
                    Modifier.testTag("perf-proof"), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable internal fun PerfInterviewPanel(
    coaching: PerfCoaching, actor: OrgMandate, visible: Boolean, epoch: Long
) {
    if (!visible) return
    val locale = LocalConfiguration.current.locales[0]
    if (!coaching.allowed(actor)) {
        PerfUnavailable(locale)
        return
    }
    key(coaching, actor, epoch) {
        var record by remember { mutableStateOf(runCatching { coaching.current(actor) }.getOrNull()) }
        var input by remember { mutableStateOf("") }
        var failed by remember { mutableStateOf(false) }
        val item = record
        val reviewer = coaching.reviewer(actor)
        val canWrite = reviewer && (item == null || (item.acknowledged != null && item.completed == null))
        val canAcknowledge = !reviewer && item != null && item.acknowledged == null
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(locale.perf("Entretien de suivi", "Follow-up meeting", "اجتماع المتابعة"),
                Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            if (item != null) {
                Text(item.plan.action + " · v" + item.plan.decision.key.version)
                Text(locale.perf("Échéance", "Due", "الموعد النهائي") + " · " + item.plan.due)
                Text(item.commitment, Modifier.testTag("perf-commitment"))
                item.acknowledged?.let { Text(locale.perf("Pris en compte", "Acknowledged", "تم الإقرار") + " · " + it) }
                item.followUp?.let { Text(it, Modifier.testTag("perf-outcome")) }
            } else if (!reviewer) Text(locale.perf("Entretien à venir", "Meeting pending", "في انتظار الاجتماع"))
            if (canWrite) OutlinedTextField(value = input, onValueChange = { if (it.length <= 400) input = it },
                singleLine = true, modifier = Modifier.fillMaxWidth().testTag("perf-note"),
                label = { Text(if (item == null) locale.perf("Engagement", "Commitment", "الالتزام")
                    else locale.perf("Bilan", "Outcome", "النتيجة")) })
            if (canWrite || canAcknowledge) Button(onClick = {
                failed = runCatching {
                    when {
                        canAcknowledge -> coaching.acknowledge(actor)
                        item == null -> coaching.meet(actor, input)
                        else -> coaching.finish(actor, input)
                    }
                    record = coaching.current(actor)
                    input = ""
                }.isFailure
            }, enabled = canAcknowledge || input.isNotBlank(), modifier = Modifier.testTag("perf-submit")) {
                Text(if (canAcknowledge) locale.perf("Accuser réception", "Acknowledge", "تأكيد الاستلام")
                    else locale.perf("Enregistrer", "Save", "حفظ"))
            }
            if (failed) Text(locale.perf("Modification refusée", "Change rejected", "تم رفض التعديل"),
                color = MaterialTheme.colorScheme.error)
        }
    }
}
