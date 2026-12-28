package cm.naxa.naxa360

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable internal fun BookSyncPanel(owner:PersonalConnection,book:PersonalBook,signOut:()->Unit) {
    if (!owner.access.bookSync) return
    val sync=remember(owner,book) { BookExchange(owner,book) }
    val scope=rememberCoroutineScope()
    var running by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<BookReply?>(null) }
    var confirm by remember { mutableStateOf<Resolution?>(null) }
    fun start(choice:Resolution) {
        if(running) return
        val seen=result?.revision
        running=true
        scope.launch {
            try {
                val reply=sync.refresh(choice,seen)
                result=reply
                if(reply.status==BookOutcome.DENIED) signOut()
            } finally {running=false}
        }
    }
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.sync_title),Modifier.semantics { heading() },style=MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.sync_scope))
        if(running) LinearProgressIndicator(Modifier.fillMaxWidth())
        val status=result?.status ?: if(book.cursor.pending!=null) BookOutcome.PENDING else null
        if(status!=null) Text(stringResource(when(status) {
            BookOutcome.PENDING -> R.string.sync_pending
            BookOutcome.CURRENT -> R.string.sync_current
            BookOutcome.SENT -> R.string.sync_sent
            BookOutcome.PULLED -> R.string.sync_pulled
            BookOutcome.CONFLICT -> R.string.sync_conflict
            BookOutcome.DENIED -> R.string.vault_denied
            BookOutcome.LOCAL_FAILURE -> R.string.vault_error
            BookOutcome.UNAVAILABLE -> R.string.sync_network
            BookOutcome.INVALID -> R.string.sync_invalid
        }),Modifier.testTag("sync-"+status.name).semantics {liveRegion=LiveRegionMode.Polite})
        if(status==BookOutcome.CONFLICT && (result?.revision ?: 0L)>0L) {
            Text(stringResource(R.string.sync_versions,book.cursor.revision,requireNotNull(result).revision))
            OutlinedButton({confirm=Resolution.KEEP_DEVICE},Modifier.fillMaxWidth().testTag("sync-keep"),enabled=!running) {
                Text(stringResource(R.string.sync_keep))
            }
            OutlinedButton({confirm=Resolution.USE_REMOTE},Modifier.fillMaxWidth().testTag("sync-replace"),enabled=!running) {
                Text(stringResource(R.string.sync_use))
            }
        }
        Button({confirm=Resolution.AUTO},Modifier.fillMaxWidth().testTag("sync-open"),enabled=!running) {
            Text(stringResource(R.string.sync_action))
        }
    }
    confirm?.let { choice ->
        AlertDialog(onDismissRequest={confirm=null},title={Text(stringResource(R.string.sync_title))},
            text={Text(stringResource(when(choice) {
                Resolution.AUTO -> R.string.sync_confirm
                Resolution.KEEP_DEVICE -> R.string.sync_write_warning
                Resolution.USE_REMOTE -> R.string.sync_read_warning
            }))},
            dismissButton={TextButton({confirm=null}){Text(stringResource(android.R.string.cancel))}},
            confirmButton={TextButton({confirm=null;start(choice)},Modifier.testTag("sync-confirm")) {
                Text(stringResource(android.R.string.ok))
            }})
    }
}
