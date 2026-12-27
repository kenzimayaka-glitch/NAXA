package cm.naxa.btp

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*

internal typealias SiteBookRows = List<List<String>>

internal fun bookSlice(all: SiteBookRows, project: String, section: String): SiteBookRows {
    require(project.isNotBlank())
    return all.mapIndexedNotNull { i, line ->
        require(line.size >= 5 && line[0].isNotBlank() && line[1] in setOf("crew","supply","trade","permit","review","statement","safety","identity","daily","tender","change","handover"))
        require(line[2] == (i+1).toString() && line[3].toLong() > 0)
        if (line[0] == project && line[1] == section) line.drop(4) else null
    }
}

@Composable
internal fun SiteBooks(
    project: String, english: Boolean,
    read: () -> SiteBookRows,
    commit: (SiteBookRows, SiteBookRows) -> Unit
) {
    fun tr(fr: String, en: String) = if (english) en else fr
    val pages = linkedMapOf(
        "report" to tr("Synthèse du dossier","Project summary"),
        "daily" to tr("Équipe et journal du jour","Crew and daily log"),
        "tender" to tr("Comparatif des offres","Bid comparison"),
        "change" to tr("Impacts et réclamations","Impacts and claims"),
        "crew" to tr("Affectations et pointages","Assignments and time sheets"),
        "supply" to tr("Livraisons et écarts","Deliveries and discrepancies"),
        "trade" to tr("Sous-traitance et retenues","Subcontracts and retention"),
        "permit" to tr("Permis et pièces du marché","Permits and contract records"),
        "review" to tr("Revue des devis et métrés","Estimate and measurement review"),
        "statement" to tr("Rapprochement des relevés","Statement reconciliation"),
        "safety" to tr("Registre HSE personnel","Personal safety records"),
        "identity" to tr("Entreprise et site","Company and site"),
        "handover" to tr("Réception et garanties","Handover and warranties")
    )
    var page by remember(project) { mutableStateOf("") }
    var snapshot by remember(project) { mutableStateOf<SiteBookRows?>(null) }
    var saving by remember(project) { mutableStateOf(false) }
    var message by remember(project) { mutableStateOf("") }
    var retry by remember(project) { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    if (page.isEmpty()) {
        OutlinedButton(onClick = { page = "index" }, modifier = Modifier.fillMaxWidth().testTag("openSiteBooks")) {
            Text(tr("Journal, offres et réception","Daily log, bids and handover"))
        }
        return
    }
    fun back() {
        if (!saving) {
            page = if (page == "index") "" else "index"
            message = ""
            snapshot = null
        }
    }
    BackHandler { back() }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalDivider()
        TextButton(onClick = { back() }, enabled = !saving) {
            Text(if (page == "index") tr("Fermer","Close") else tr("Tous les registres","All records"))
        }
        Text(tr("Sur cet appareil uniquement. Effacé à la déconnexion. Aucune validation officielle.",
            "Stored on this device only. Erased on sign-out. No official approval."),
            style = MaterialTheme.typography.bodyMedium)
        if (page == "index") {
            val groups = listOf(
                tr("Terrain","Field") to listOf("report","daily","crew","safety"),
                tr("Achats et marchés","Purchases and contracts") to listOf("tender","supply","trade","statement"),
                tr("Documents et suivi","Documents and follow-up") to listOf("identity","permit","review","change","handover")
            )
            groups.forEach { (title, entries) ->
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                entries.forEach { key ->
                val label = pages.getValue(key)
                OutlinedButton(onClick = { page = key }, modifier = Modifier.fillMaxWidth().testTag("book-$key")) { Text(label) }
                }
            }
        } else key(project, page) {
            val current = page
            Text(pages.getValue(current), style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() })
            LaunchedEffect(project, current, retry) {
                message = ""
                snapshot = null
                try {
                    snapshot = withContext(Dispatchers.IO) {
                        read().also { bookSlice(it, project, current) }
                    }
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { message = tr("Lecture impossible. Saisie suspendue.","Cannot read records. Entry paused.") }
            }
            val before = snapshot
            if (message.isNotBlank()) Text(message, modifier = Modifier.testTag("bookStatus").semantics {
                liveRegion = LiveRegionMode.Polite
            })
            if (before == null && message.isNotBlank()) {
                OutlinedButton(onClick = { retry++ }) { Text(tr("Relire","Reload")) }
            } else if (before == null || saving) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            } else {
                val events = bookSlice(before, project, current)
                val write: (List<String>) -> Unit = write@{ row ->
                    if (saving || page != current || snapshot !== before || row.isEmpty()) return@write
                    saving = true
                    message = ""
                    val next = before + listOf(listOf(project, current, (before.size+1).toString(),
                        System.currentTimeMillis().toString()) + row)
                    scope.launch {
                        try {
                            val after = withContext(Dispatchers.IO) {
                                bookSlice(next, project, current)
                                commit(before, next)
                                read().also { check(it == next) }
                            }
                            snapshot = after
                            message = tr("Enregistré et relu sur cet appareil.","Saved and read back on this device.")
                        } catch (e: CancellationException) { throw e }
                        catch (_: Exception) {
                            snapshot = null
                            message = tr("Enregistrement non confirmé. Relisez avant de reprendre.",
                                "Save unconfirmed. Reload before continuing.")
                        } finally { saving = false }
                    }
                }
                when (current) {
                    "report" -> ReportDesk(english, before, project)
                    "daily" -> DailyDesk(english, events, write)
                    "tender" -> QuoteDesk(english, events, write)
                    "change" -> ChangeDesk(english, events, write)
                    "crew" -> CrewDesk(english, events, write)
                    "supply" -> SupplyDesk(english, events, write)
                    "trade" -> ContractDesk(english, events, write)
                    "permit" -> PermitDesk(english, events, write)
                    "review" -> ReviewDesk(english, events, write)
                    "statement" -> StatementDesk(english, events, write)
                    "safety" -> SafetyDesk(english, events, write)
                    "identity" -> IdentityDesk(english, events, write)
                    "handover" -> HandoverDesk(english, events, write)
                }
            }
        }
    }
}
