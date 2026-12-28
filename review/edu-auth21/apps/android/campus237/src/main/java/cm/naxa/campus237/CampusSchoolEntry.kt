package cm.naxa.campus237

import android.net.Uri
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Composable
internal fun CampusSchoolEntry(
    host:StateFlow<CampusProjection?>, client:CampusSchoolClient?, close:()->Unit
) {
    if(client==null) {
        Box(Modifier.fillMaxSize().safeDrawingPadding()){CampusPortal(host,close=close)}
        return
    }
    val observedScope=host.collectAsState().value?.scope
    val state by client.state.collectAsState()
    var phone by remember(client,state.formId) { mutableStateOf("") }
    val actions=rememberCoroutineScope()
    LaunchedEffect(client,state.choices.isNotEmpty()) {
        if(state.choices.isNotEmpty()) client.monitor()
    }
    DisposableEffect(client) { onDispose { client.clear() } }
    // Leaving discards interactive credentials. Only a transient navigation selector and
    // the user's unconsumed picker URI survive until the same family signs in again.
    var returnTo by remember { mutableStateOf<CampusScope?>(null) }
    var file by remember { mutableStateOf<Uri?>(null) }
    var picking by remember { mutableStateOf<CampusScope?>(null) }
    var selectedAt by remember { mutableLongStateOf(0L) }
    fun abandon() { returnTo=null; file=null; picking=null; selectedAt=0L }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if(picking!=null && picking==returnTo && uri?.scheme=="content") {
            selectedAt=SystemClock.elapsedRealtime()
            file=uri
        }
        picking=null
    }
    var scan by remember { mutableStateOf<ScanTarget?>(null) }
    var images by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var requested by remember { mutableStateOf<ScanTarget?>(null) }
    var expiry by remember { mutableLongStateOf(0L) }
    fun endScan(){ scan=null;images=emptyList();requested=null;expiry=0L }
    val scans=rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()){ result->
        if(requested!=null && requested==scan && SystemClock.elapsedRealtime()<expiry)
            images=result.take(5)
        requested=null
    }
    val snapshot=host.value?.takeIf { it.scope==observedScope }
    val returning=returnTo
    fun samePupil(scope:CampusScope)=returning?.copy(epoch=scope.epoch)==scope
    LaunchedEffect(returning,snapshot?.scope,state.failed) {
        if(returning!=null) {
            if(state.failed || (snapshot!=null && !samePupil(snapshot.scope))) abandon()
            else if(snapshot==null) { kotlinx.coroutines.delay(180000L); abandon() }
        }
    }
    LaunchedEffect(file,selectedAt) {
        if(file!=null) {
            kotlinx.coroutines.delay((180000L-(SystemClock.elapsedRealtime()-selectedAt)).coerceAtLeast(1L))
            file=null
        }
    }
    val target=scan
    LaunchedEffect(target,expiry,state.failed) {
        if(target!=null){
            if(state.failed)endScan()
            else { kotlinx.coroutines.delay((expiry-SystemClock.elapsedRealtime()).coerceAtLeast(1L));endScan() }
        }
    }
    LaunchedEffect(target,snapshot) {
        if(snapshot!=null && target!=null && !target.allowed(snapshot))endScan()
    }
    var recovering by remember(client,snapshot?.scope,snapshot?.canRecover){mutableStateOf(false)}
    if(snapshot!=null && !(recovering && snapshot.canRecover)) {
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        if(target!=null && target.allowed(snapshot)) {
            ScanDesk(target,images,choose={
                images=emptyList()
                requested=target
                scans.launch("image/*")
            },canRead={target.allowed(host.value) && SystemClock.elapsedRealtime()<expiry},close={endScan()})
        } else if(samePupil(snapshot.scope)) {
            CampusReceiptScreen(snapshot,client,file,onChoose={
                picking=returnTo
                file=null
                picker.launch("application/pdf")
            },forgetFile={file=null},back={abandon()},exit={abandon(); close()})
        } else androidx.compose.runtime.CompositionLocalProvider(LocalWakeClient provides client) {
            CampusPortal(host,onRecover={abandon();endScan();recovering=true},onFollowup={source,item,operation,starts->
            actions.launch { client.followup(source,item,operation,starts) }
        },onOpinion={source,value->
            actions.launch { client.leaveOpinion(source,value) }
        },openScan={ candidate->
            if(candidate.allowed(host.value)){abandon();endScan();expiry=SystemClock.elapsedRealtime()+180000L;scan=candidate}
        },openReceipts={
            abandon()
            returnTo=snapshot.scope
        },switchProfile=if(state.choices.size>1) ({
            abandon()
            actions.launch { client.chooseProfile() }
            Unit
        }) else null,busy=state.loading,submit={item,intent->
            actions.launch { client.transition(snapshot,item,intent) }
        },close=close)
        }
        }
        return
    }

    var help by remember(client,state.formId){ mutableStateOf(false) }
    var password by remember(client,state.formId) { mutableStateOf("") }
    var visible by remember(client,state.formId) { mutableStateOf(false) }
    val keyboard=LocalFocusManager.current
    BackHandler { if(help)help=false else { endScan();close() } }
    val page=when {
        snapshot!=null->AccessPage.Recovery
        state.choices.isNotEmpty()->AccessPage.Profiles
        help->AccessPage.Help
        else->AccessPage.Login
    }
    AuthFrame(page) { displayed ->
        if(snapshot!=null) {
            LaunchedEffect(snapshot) {
                kotlinx.coroutines.delay((snapshot.expiresAt-snapshot.schoolNow()).coerceIn(1L,45000L))
                if(host.value===snapshot && snapshot.schoolNow()>=snapshot.expiresAt)client.clear(true)
            }
            RecoveryForm(state.loading,{recovering=false}) { code,next ->
                actions.launch { client.recover(snapshot,code,next) }
            }
            return@AuthFrame
        }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=22.dp,vertical=12.dp),
        verticalArrangement=Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                Text(stringResource(if(displayed==AccessPage.Help)R.string.edu18_forgot else R.string.edu_school),
                    style=MaterialTheme.typography.titleLarge,modifier=Modifier.semantics{heading()})
            }
            TextButton(onClick=close) { Text(stringResource(R.string.edu_exit)) }
        }
        when {
            displayed==AccessPage.Help -> {
                Text(stringResource(R.string.edu_reset_help),Modifier.testTag("auth-hint").semantics{liveRegion=LiveRegionMode.Polite})
                Button(onClick={help=false},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp).testTag("auth-return")){
                    Text(stringResource(R.string.edu_auth_return))
                }
            }
            state.loading && state.choices.isNotEmpty() -> {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text(stringResource(R.string.edu_auth_working), Modifier.semantics { liveRegion=LiveRegionMode.Polite })
            }
            state.choices.isNotEmpty() -> {
                CampusSection(stringResource(R.string.edu_auth_choose))
                for(choice in state.choices) {
                    CampusDestination(choice.heading,stringResource(R.string.edu_school_read)) {
                        actions.launch { client.select(choice.id) }
                    }
                }
            }
            else -> {
                if(target!=null && images.isNotEmpty()) CampusStatus(stringResource(R.string.edu_tools_resume_scan))
                if(returning!=null) CampusStatus(stringResource(R.string.edu_receipt_resume))
                state.recovery?.let { result ->
                    Text(stringResource(if(result==RecoveryOutcome.Confirmed) R.string.edu_reset_done else R.string.edu_reset_unknown),
                        Modifier.testTag("edu-reset-"+result.name).semantics { liveRegion=LiveRegionMode.Polite },
                        color=if(result==RecoveryOutcome.Confirmed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error)
                }
                val message=when(state.issue) {
                    SchoolLoginIssue.UNAVAILABLE -> R.string.edu_auth_unavailable
                    SchoolLoginIssue.NETWORK -> R.string.edu_auth_network
                    SchoolLoginIssue.DENIED -> R.string.edu_auth_failed
                    null -> R.string.edu_denied
                }
                Text(stringResource(message),Modifier.testTag("school-guidance").semantics {liveRegion=LiveRegionMode.Polite},
                    color=if(state.failed)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    style=MaterialTheme.typography.bodyMedium)
                val focus=LocalFocusManager.current
                val validNumber=normalizedSchoolPhone(phone)!=null
                val canSubmit=!state.loading && !help && validNumber && password.isNotEmpty()
                fun submit() {
                    if(!canSubmit) return
                    focus.clearFocus()
                    val secret=password
                    visible=false
                    actions.launch {
                        client.login(phone,secret)
                        if(client.state.value.issue!=SchoolLoginIssue.DENIED)password=""
                    }
                }
                OutlinedTextField(phone,{ if(it.length<=32) phone=it },readOnly=state.loading,
                    modifier=Modifier.fillMaxWidth().testTag("school-phone"),
                    label={Text(stringResource(R.string.edu_auth_phone))},singleLine=true,
                    isError=phone.isNotBlank() && !validNumber && password.isNotEmpty(),
                    supportingText=if(phone.isNotBlank() && !validNumber) ({ Text("+237 6XX XXX XXX") }) else null,
                    keyboardActions=KeyboardActions(onNext={focus.moveFocus(FocusDirection.Next)}),
                    keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Phone,imeAction=ImeAction.Next))
                OutlinedTextField(password,{ if(it.length<=256) password=it },readOnly=state.loading,
                    modifier=Modifier.fillMaxWidth().testTag("school-password"),
                    label={Text(stringResource(R.string.edu_auth_password))},singleLine=true,
                    visualTransformation=if(visible&&!state.loading) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon={
                        val label=stringResource(if(visible)R.string.edu18_hide else R.string.edu18_show)
                        IconButton(enabled=!state.loading,modifier=Modifier.size(48.dp).testTag("school-eye"),
                            onClick={visible=!visible}) {
                            Icon(androidx.compose.ui.res.painterResource(if(visible) R.drawable.edu_hide else R.drawable.edu_show),label)
                        }
                    },
                    keyboardActions=KeyboardActions(onDone={focus.clearFocus()}),
                    keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password,imeAction=ImeAction.Done))
                if(state.loading){
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(stringResource(R.string.edu_auth_working),Modifier.semantics {liveRegion=LiveRegionMode.Polite})
                }
                SchoolTerms()
                Button(enabled=canSubmit,
                    colors=ButtonDefaults.buttonColors(disabledContainerColor=MaterialTheme.colorScheme.surfaceVariant,
                        disabledContentColor=MaterialTheme.colorScheme.onSurfaceVariant),
                    modifier=Modifier.fillMaxWidth().heightIn(min=52.dp).testTag("school-login"),
                    onClick={submit()}) { Text(stringResource(R.string.edu_auth_submit)) }
                TextButton(enabled=!state.loading,onClick={keyboard.clearFocus();visible=false;help=true},
                    modifier=Modifier.align(Alignment.CenterHorizontally).heightIn(min=48.dp).testTag("auth-forgot")){
                    Text(stringResource(R.string.edu18_forgot))
                }
            }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SchoolTerms() {
    var visible by remember { mutableStateOf(false) }
    val prefix=stringResource(R.string.edu_auth_before_terms)
    val title=stringResource(R.string.edu_auth_terms)
    val style=TextLinkStyles(SpanStyle(color=MaterialTheme.colorScheme.primary,
                                      textDecoration=TextDecoration.Underline))
    Text(buildAnnotatedString {
        append(prefix);append(" ")
        withLink(LinkAnnotation.Clickable("school-terms",style){ visible=true }) { append(title) }
        append(".")
    },Modifier.testTag("school-terms"),style=MaterialTheme.typography.bodyMedium)
    if(visible) {
        ModalBottomSheet(onDismissRequest={visible=false},
            sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
            Column(Modifier.fillMaxHeight(.9f).navigationBarsPadding().padding(horizontal=20.dp)) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Text(title,Modifier.weight(1f),style=MaterialTheme.typography.titleLarge)
                    TextButton(onClick={visible=false}) { Text(stringResource(R.string.edu_auth_close)) }
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical=14.dp),
                    verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    val articles=listOf(
                        R.string.edu_auth_heading1 to R.string.edu_auth_p1,
                        R.string.edu_auth_heading2 to R.string.edu_auth_p2,
                        R.string.edu_auth_heading3 to R.string.edu_auth_p3,
                        R.string.edu_auth_heading4 to R.string.edu_auth_p4,
                        R.string.edu_auth_heading5 to R.string.edu_auth_p5
                    )
                    for((heading,paragraph) in articles) {
                        Text(stringResource(heading),style=MaterialTheme.typography.titleMedium)
                        Text(stringResource(paragraph))
                    }
                    Text(SCHOOL_TERMS,style=MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

internal enum class RecoveryOutcome { Confirmed, Unconfirmed }

internal fun validRecovery(code:String,password:String)=code.matches(Regex("[0-9]{6}")) &&
    password.trim().length>=14 && password.toByteArray().size<=72 && password.none { it.code<32 || it.code==127 }

@Composable private fun RecoveryForm(busy:Boolean,cancel:()->Unit,submit:(String,String)->Unit){
    var code by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var shown by remember { mutableStateOf<String?>(null) }
    fun erase(){ code=""; password=""; confirm=""; shown=null }
    fun leave(){ if(!busy){ erase(); cancel() } }
    BackHandler { leave() }
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp)){
        CampusHeading(stringResource(R.string.edu_reset_title))
        Text(stringResource(R.string.edu_reset_policy))
        @Composable fun field(tag:String,label:Int,value:String,update:(String)->Unit){
            OutlinedTextField(value=value,onValueChange=update,singleLine=true,enabled=!busy,
                modifier=Modifier.fillMaxWidth().testTag("edu-reset-"+tag),
                label={Text(stringResource(label))},
                isError=tag=="confirm" && confirm.isNotEmpty() && password!=confirm,
                keyboardOptions=KeyboardOptions(keyboardType=if(tag=="code")KeyboardType.NumberPassword else KeyboardType.Password),
                trailingIcon={
                    IconButton(enabled=!busy,onClick={shown=if(shown==tag)null else tag},modifier=Modifier.testTag("reset-eye-"+tag)){
                        Icon(androidx.compose.ui.res.painterResource(if(shown==tag)R.drawable.edu_hide else R.drawable.edu_show),
                            stringResource(if(shown==tag)R.string.edu_reset_hide else R.string.edu_reset_show)+" · "+stringResource(label))
                    }
                },
                visualTransformation=if(shown==tag)androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation())
        }
        field("code",R.string.edu_reset_code,code){ if(it.length<=6 && it.all { c->c in '0'..'9' })code=it }
        field("password",R.string.edu_reset_new,password){password=it}
        field("confirm",R.string.edu_reset_confirm,confirm){confirm=it}
        if(confirm.isNotEmpty() && password!=confirm) Text(stringResource(R.string.edu_reset_mismatch),color=MaterialTheme.colorScheme.error)
        if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
        Button(modifier=Modifier.fillMaxWidth().testTag("edu-reset-submit"),
            colors=ButtonDefaults.buttonColors(disabledContainerColor=MaterialTheme.colorScheme.surfaceVariant,
                disabledContentColor=MaterialTheme.colorScheme.onSurfaceVariant),
            enabled=!busy && password==confirm && validRecovery(code,password),
            onClick={val token=code; val next=password; erase(); submit(token,next)}){ Text(stringResource(R.string.edu_reset_apply)) }
        TextButton(onClick={leave()},enabled=!busy){Text(stringResource(R.string.edu_auth_close))}
    }
}
