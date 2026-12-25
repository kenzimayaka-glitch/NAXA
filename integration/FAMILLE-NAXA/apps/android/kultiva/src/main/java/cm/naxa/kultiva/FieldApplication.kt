package cm.naxa.kultiva

import android.app.Application
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.*
import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.*

internal data class FieldSnapshot(val identity: NativeSiteSession, val view: NativeFieldView)

// The verified workspace never imports demo tasks, the local notebook or a saved route.
internal class FieldApplication : Application() {
    internal class Account(val scope: FinanceScope, val actor: String, private val expires: Long,
                           private val port: NativeFieldPort, private val token: suspend () -> String?,
                           private val revoke: (Account) -> Unit) {
        @Volatile private var stopped = false
        fun stop() { stopped = true }
        private fun valid() = !stopped && expires > System.currentTimeMillis()
        suspend fun reload(): FieldSnapshot = try {
            loadVerified()
        } catch (denied: SecurityException) {
            revoke(this)
            throw denied
        } catch (badScope: IllegalArgumentException) {
            revoke(this)
            throw badScope
        }
        private suspend fun loadVerified(): FieldSnapshot = withContext(Dispatchers.IO) {
            check(valid())
            val access = requireNotNull(token())
            check(valid())
            val identity = port.session(access)
            require(identity.active && identity.actorId == actor && identity.organizationId == scope.organizationId &&
                identity.siteId == scope.siteId && identity.roleVersion > 0 && identity.role in setOf("administrator", "field"))
            val view = port.view(access)
            require(view.siteId == scope.siteId && view.organizationId == scope.organizationId)
            check(valid())
            require(port.session(access) == identity)
            check(valid())
            FieldSnapshot(identity,view)
        }
    }
    private val state=MutableStateFlow<Account?>(null)
    val account=state.asStateFlow()
    private val timer=CoroutineScope(Dispatchers.Default+SupervisorJob())
    private var expiry:Job?=null

    @Synchronized fun disconnect(expected: Account? = state.value) {
        if (state.value !== expected) return
        state.value?.stop()
        state.value=null
        expiry?.cancel()
        expiry=null
    }
    // Invoked only by a trusted identity provider. No URL or token accepted via intents.
    @Synchronized fun connect(scope: FinanceScope, actorId:String, expiresAt:Long,
                              origin:String=BuildConfig.FIELD_ORIGIN, token:suspend ()->String?) {
        disconnect()
        require((origin.isNotEmpty() && origin == BuildConfig.FIELD_ORIGIN) ||
            (BuildConfig.DEBUG && origin == "http://127.0.0.1:17863"))
        val ttl=expiresAt-System.currentTimeMillis()
        require(ttl>0 && actorId.isNotBlank())
        val item=Account(scope,actorId,expiresAt,LoopbackNativeFieldPort(origin,scope),token,::disconnect)
        state.value=item
        expiry=timer.launch { delay(minOf(ttl,86_400_000L)); disconnect(item) }
    }
}
@Composable
internal fun LiveField(account: FieldApplication.Account, app: FieldApplication, en:Boolean) {
    var current by remember { mutableStateOf<FieldSnapshot?>(null) }
    var generation by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(generation) {
        current=null
        failed=false
        try { current=account.reload() }
        catch(e:CancellationException) { throw e }
        catch(e:Exception) { failed=true }
    }
    val value=current
    Surface(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.testTag("field-scroll").safeDrawingPadding().padding(20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            item { Text("AGRICOLTE",style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.primary) }
            item { Text(if(en)"Field notebook" else "Carnet de terrain",style=MaterialTheme.typography.headlineMedium,
                modifier=Modifier.semantics { heading() }) }
            if(value!=null) {
                val v=value.view
                item { Text(( "Site ")+v.siteId.takeLast(8)+" · "+
                    (if(en)"Revision " else "Révision ")+v.revision,Modifier.semantics { liveRegion=LiveRegionMode.Polite }) }
                item { Text(if(en)"Read only. Local changes are kept separate." else "Lecture seule. Les données locales restent séparées.") }
                item { Text((if(en)"Herds" else "Troupeaux")+" · "+v.herds.size,style=MaterialTheme.typography.titleLarge) }
                items(v.herds) { Text((it.jsonObject["name"] as? JsonPrimitive)?.contentOrNull ?: "—") }
                item { Text((if(en)"Ponds" else "Étangs")+" · "+v.ponds.size,style=MaterialTheme.typography.titleLarge) }
                items(v.ponds) { Text((it.jsonObject["name"] as? JsonPrimitive)?.contentOrNull ?: "—") }
                item { Text((if(en)"Fish cycles" else "Cycles piscicoles")+" · "+v.fishCycles.size) }
                item { Text((if(en)"Livestock events" else "Événements d’élevage")+" · "+v.animalEvents.size) }
                item { Text((if(en)"Fish events" else "Événements piscicoles")+" · "+v.fishEvents.size) }
            } else if(failed) item {
                Text(if(en)"Session or site unavailable. Verify access and retry." else "Session ou site indisponible. Vérifiez votre accès puis réessayez.",
                    Modifier.semantics { liveRegion=LiveRegionMode.Polite }, color=MaterialTheme.colorScheme.error)
            } else item { LinearProgressIndicator() }
            if(value!=null || failed) item {
                Button(modifier=Modifier.testTag("field-refresh"),onClick={current=null; failed=false; generation++}) { Text(if(en)"Refresh" else "Actualiser") }
            }
            item { OutlinedButton(onClick={ app.disconnect(account) }) { Text(if(en)"Sign out" else "Déconnexion") } }
        }
    }
}
