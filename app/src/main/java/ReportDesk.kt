package cm.naxa.btp

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import java.time.*
import java.time.format.DateTimeFormatter

internal data class ProjectLedgerSnapshot(
    val tasks: Int, val done:Int, val blocked:Int, val late:Int,
    val allocated:BigDecimal?, val deliveries:List<String>,
    val dailyTime: Long?, val supplyTime: Long?
)

internal fun projectReading(rows:SiteBookRows, id:String, today:LocalDate): ProjectLedgerSnapshot {
    val tasks = bookSlice(rows,id,"daily")
    val supplies = bookSlice(rows,id,"supply")
    replayDaily(tasks)
    val inventory = replaySupply(supplies)
    val due = tasks.filter { it.first()=="TASK" }.associate { it[1] to LocalDate.parse(it[6]) }
    val last = tasks.filter { it.first() in setOf("TASK","DONE","BLOCK","RESUME") }.associate { it[1] to it.first() }
    val orders = supplies.filter { it.first()=="ORDER" }.associateBy { it[1] }
    val entries = supplies.filter { it.first()=="RECEIVE" }.map {
        val parent = orders.getValue(it[2])
        val lot = it[1]
        val available = inventory.usable.getValue(lot).stripTrailingZeros().toPlainString()
        val held = inventory.held.getValue(lot).stripTrailingZeros().toPlainString()
        "$lot · ${parent[2]} · $available / $held ${parent[3]}"
    }
    fun updated(module:String) = rows.lastOrNull { it[0]==id && it[1]==module }?.get(3)?.toLong()
    return ProjectLedgerSnapshot(due.size,last.values.count { it=="DONE" },last.values.count { it=="BLOCK" },
        due.count { (key, date) -> date < today && last[key]!="DONE" },
        inventory.costs.values.takeIf { it.isNotEmpty() }?.fold(BigDecimal.ZERO) { x,y -> x+y },
        entries, updated("daily"), updated("supply"))
}

@Composable
internal fun ReportDesk(english:Boolean, history:SiteBookRows, project:String) {
    fun t(fr:String,en:String) = if (english) en else fr
    val zone = ZoneId.of("Africa/Douala")
    val today = LocalDate.now(zone)
    val report = remember(history, project, today) {
        runCatching { projectReading(history,project,today) }.getOrNull()
    }
    if (report==null) {
        Text(t("Une ligne ne peut pas être rapprochée. Synthèse suspendue.","A row could not be matched. Summary paused."))
        return
    }
    fun stamp(ms:Long?):String {
        if (ms==null) return t("Aucun relevé","No reading")
        val local = Instant.ofEpochMilli(ms).atZone(zone)
        return DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").format(local) + when {
            local.toLocalDate() < today -> t(" · antérieur à ce jour"," · before today")
            local.toLocalDate() > today -> t(" · date à vérifier"," · check date")
            else -> ""
        }
    }
    Column(Modifier.fillMaxWidth().testTag("projectReading"),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Text(t("Dernières écritures locales · heure de Douala","Latest local entries · Douala time"))
        Text(t("Journal des équipes","Crew log"),style=MaterialTheme.typography.titleMedium)
        Text(stamp(report.dailyTime))
        if (report.tasks>0) {
            Text(t("Tâches terminées ","Completed tasks ")+report.done+" / "+report.tasks)
            LinearProgressIndicator(progress={report.done.toFloat()/report.tasks},modifier=Modifier.fillMaxWidth())
            Text(t("En retard ","Overdue ")+report.late+t(" · bloquées "," · blocked ")+report.blocked)
        } else Text(t("Aucune tâche enregistrée","No tasks recorded"))
        HorizontalDivider()
        Text(t("Livraisons · disponible / quarantaine","Deliveries · available / on hold"),style=MaterialTheme.typography.titleMedium)
        Text(stamp(report.supplyTime))
        if (report.deliveries.isEmpty()) Text(t("Aucune livraison enregistrée","No recorded deliveries"))
        report.deliveries.forEach { Text(it) }
        Text(t("Coût imputé aux sorties","Cost of issued materials"),style=MaterialTheme.typography.titleMedium)
        Text(report.allocated?.let { it.stripTrailingZeros().toPlainString()+" XAF" } ?: t("Non renseigné","Not recorded"))
        Text(t("Ces montants excluent les autres dépenses du chantier.","These figures exclude other project costs."))
    }
}
