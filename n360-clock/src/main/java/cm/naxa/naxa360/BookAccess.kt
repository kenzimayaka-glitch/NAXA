package cm.naxa.naxa360

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*

@Composable internal fun PersonalCockpit(owner:PersonalConnection,english:Boolean,disconnect:()->Unit) {
    val context=LocalContext.current.applicationContext
    val scope=remember(owner) { BookScope.personal(owner.session.endpoint,owner.access.actor,owner.access.site) }
    var book by remember(owner) { mutableStateOf<PersonalBook?>(null) }
    var failure by remember(owner) { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    LaunchedEffect(owner,retry) {
        failure=false
        book=null
        try {
            book=withContext(Dispatchers.IO) {
                BookVault.open(context,scope) { owner.session.remaining()>0 }
            }
        } catch (e:CancellationException) { throw e }
        catch (e:Exception) { failure=true }
    }
    val current=book
    when {
        failure || current?.storageFailure==true -> Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().padding(24.dp)) {
                Text(stringResource(R.string.vault_error))
                Button({retry++}) {Text(stringResource(R.string.vault_retry))}
                TextButton(disconnect) {Text(stringResource(R.string.nav_signout))}
            }
        }
        current==null -> LinearProgressIndicator(Modifier.fillMaxWidth().safeDrawingPadding())
        else -> ConnectedPersonalCockpit(owner,english,disconnect,current) {
            BookSyncPanel(owner,current,disconnect)
            ResumeSettings(scope,owner,current)
        }
    }
}

@Composable private fun PhraseField(value:String,tag:String,onChange:(String)->Unit) {
    OutlinedTextField(value,{if(it.length<=128)onChange(it)},modifier=Modifier.fillMaxWidth().testTag(tag),
        label={Text(stringResource(R.string.vault_phrase))},singleLine=true,
        keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password,autoCorrectEnabled=false),
        visualTransformation=PasswordVisualTransformation())
}

@Composable private fun ResumeSettings(scope:BookScope,owner:PersonalConnection,book:PersonalBook) {
    val context=LocalContext.current.applicationContext
    val runner=rememberCoroutineScope()
    var phrase by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf<Int?>(null) }
    Text(stringResource(R.string.vault_explain))
    PhraseField(phrase,"vault-setup") {phrase=it}
    OutlinedButton(enabled=!busy && phrase.trim().length>=12,onClick={
        val secret=phrase
        phrase=""
        busy=true
        runner.launch {
            try {
                check(book.commit())
                withContext(Dispatchers.IO) {
                    OfflineResume.enable(context,scope,owner.session.endpoint,secret,owner.session::remaining)
                }
                info=R.string.vault_ready
            } catch(e:CancellationException) {throw e}
            catch(e:Exception) {info=R.string.vault_error}
            finally {busy=false}
        }
    }) {Text(stringResource(R.string.vault_enable))}
    TextButton(enabled=!busy,onClick={
        OfflineResume.clear(context)
        info=R.string.vault_disabled
    }) {Text(stringResource(R.string.vault_disable))}
    info?.let {Text(stringResource(it))}
    ClearLocalBook(book,owner)
}

@Composable internal fun ResumeBook(origin:String,back:()->Unit) {
    val context=LocalContext.current.applicationContext
    var handle by remember { mutableStateOf<OfflineResume.Handle?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var phrase by remember { mutableStateOf("") }
    val runner=rememberCoroutineScope()
    val open=handle
    val close:()->Unit={
        OfflineResume.clear(context)
        handle=null
        back()
    }
    androidx.activity.compose.BackHandler(enabled=open==null) { back() }
    Surface(Modifier.fillMaxSize()) {
        if(open==null) {
            Column(Modifier.safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement=Arrangement.spacedBy(12.dp)) {
                NaxaWordmark()
                Text(stringResource(R.string.vault_unlock),style=MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.vault_explain))
                PhraseField(phrase,"vault-phrase") {phrase=it}
                if(error) Text(stringResource(R.string.vault_denied),color=MaterialTheme.colorScheme.error)
                Button(onClick={
                    val secret=phrase
                    phrase=""
                    busy=true
                    runner.launch {
                        try {
                            handle=withContext(Dispatchers.IO) {OfflineResume.resume(context,origin,secret)}
                        } catch(e:CancellationException) {throw e}
                        catch(e:Exception) {error=true}
                        finally {busy=false}
                    }
                },enabled=!busy && phrase.trim().length>=12,modifier=Modifier.testTag("vault-unlock")) {
                    Text(stringResource(R.string.vault_unlock))
                }
                TextButton(onClick=back) {Text(stringResource(R.string.vault_login))}
            }
        } else {
            LaunchedEffect(open) {
                while(withContext(Dispatchers.IO) {open.valid()}) delay(500)
                handle=null
                error=true
            }
            if(open.book.storageFailure) {
                Column(Modifier.safeDrawingPadding().padding(20.dp)) {
                    Text(stringResource(R.string.vault_error))
                    Button(close){Text(stringResource(R.string.nav_signout))}
                }
            } else {
                val nav=remember(open){PersonalNavigator().apply { select(Section.CLIENTS) }}
                var hidden by remember {mutableStateOf(false)}
                PersonalShell(nav,open.book,hidden,{hidden=!hidden},close,today={
                    Column(Modifier.padding(20.dp)) {
                        Text(stringResource(R.string.vault_local))
                        TextButton({nav.select(Section.CLIENTS)}){Text(stringResource(R.string.nav_clients))}
                        TextButton({nav.select(Section.FIELD)}){Text(stringResource(R.string.nav_field))}
                    }
                },analysis={Text(stringResource(R.string.vault_local))},offline=true)
            }
        }
    }
}

@Composable private fun ClearLocalBook(book: PersonalBook,owner:PersonalConnection) {
    val app=LocalContext.current.applicationContext
    var confirm by remember { mutableStateOf(false) }
    var success by remember { mutableStateOf(false) }
    TextButton(onClick={success=false;confirm=true},modifier=Modifier.testTag("vault-clear")) {
        Text(stringResource(R.string.vault_clear),color=MaterialTheme.colorScheme.error)
    }
    if(success) Text(stringResource(R.string.vault_cleared))
    if(confirm) AlertDialog(
        onDismissRequest={confirm=false},
        title={Text(stringResource(R.string.vault_clear))},
        text={Text(stringResource(R.string.vault_warning))},
        dismissButton={ TextButton({confirm=false}) {Text(stringResource(android.R.string.cancel))} },
        confirmButton={
            TextButton(onClick={
                confirm=false
                if (owner.session.remaining()>0) {
                    OfflineResume.clear(app)
                    success=book.clearLocal()
                }
            },modifier=Modifier.testTag("vault-clear-confirm")) {
                Text(stringResource(R.string.vault_confirm),color=MaterialTheme.colorScheme.error)
            }
        }
    )
}
