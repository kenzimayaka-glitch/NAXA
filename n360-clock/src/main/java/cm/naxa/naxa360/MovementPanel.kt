package cm.naxa.naxa360

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// The caller supplies an authenticated ScopedFeed.read operation and session epoch.
@Composable internal fun MovementPanel(scope:PerfPartition,epoch:Long,zone:ZoneId,currency:String,
    allowed:()->Boolean,load:()->FeedBalance) {
    if(!allowed()) { JourneyDenied();return }
    key(scope,epoch,zone,currency) {
        val locale=LocalConfiguration.current.locales[0]
        val style=DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withLocale(locale).withZone(zone)
        var version by remember { mutableIntStateOf(0) }
        var snapshot by remember { mutableStateOf<FeedBalance?>(null) }
        var busy by remember { mutableStateOf(true) }
        LaunchedEffect(version) {
            try {
                val answer=withContext(Dispatchers.IO){load()}
                if(allowed() && answer.timeline.all { it.partition==scope && it.currency==currency })snapshot=answer
            } catch(cancel:CancellationException){throw cancel}
            catch(_:Exception){snapshot=null}
            finally {busy=false}
        }
        if(!allowed()) JourneyDenied()
        else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            JourneyHeading(journeyText("Mouvements","Transactions","الحركات"))
            val balance=snapshot
            if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
            else if(balance==null) JourneyDenied()
            else {
                Text(style.format(balance.captured)+" · "+zone.id)
                Text(journeyText("Unités mineures","Minor units","وحدات صغرى")+" · "+currency)
                if(balance.pending.isEmpty()) Text(balance.net.toString(),Modifier.testTag("movement-net"),
                    style=MaterialTheme.typography.headlineLarge)
                else Text(journeyText("Vente à rapprocher","Sale pending reconciliation","عملية بيع قيد المطابقة"),Modifier.testTag("movement-pending"))
                balance.timeline.forEach { line ->
                    HorizontalDivider()
                    Text((if(line.refundOf==null)"+" else "−")+line.minor,style=MaterialTheme.typography.titleMedium)
                    Text(style.format(line.at),Modifier.testTag("movement-date"))
                    Text(line.key+(line.refundOf?.let { " · "+it }?:""))
                }
            }
            OutlinedButton({snapshot=null;busy=true;version++},Modifier.testTag("movement-refresh"),enabled=!busy) {
                Text(journeyText("Actualiser","Refresh","تحديث"))
            }
        }
    }
}
