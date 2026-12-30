package cm.naxa.mynaxa

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import kotlinx.coroutines.*

internal val LocalNoticeVerified = compositionLocalOf { false }

internal fun noticePage(screen: String?, pages: List<DeskPage>): DeskPage? {
    val choices = when(screen) {
        "affectations" -> listOf(DeskPage.ACCESS,DeskPage.SCOPE)
        "demandes" -> listOf(DeskPage.ACCOUNTS)
        "indicateurs" -> listOf(DeskPage.METRICS,DeskPage.REPORTS)
        "tickets" -> listOf(DeskPage.TICKETS)
        "contrats" -> listOf(DeskPage.SUBS,DeskPage.PORTFOLIO)
        "rapprochements" -> listOf(DeskPage.MATCH)
        else -> emptyList()
    }
    return choices.firstOrNull { it in pages }
}

@Composable
internal fun StaffNoticeOptions(api: StaffApi, en: Boolean, visible: Boolean,
    close: () -> Unit, pages: List<DeskPage>, navigate: (DeskPage) -> Unit) {
    val verified = LocalNoticeVerified.current
    val app = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val session = api.expiresAt
    var channel by remember(api,session) { mutableStateOf<StaffNotices?>(null) }
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf(false) }
    var choices by remember { mutableStateOf(emptySet<String>()) }
    DisposableEffect(api,session) {
        onDispose { channel?.let { StaffFirebase.stop(it) } }
    }
    val lang = if (StaffLanguage.arabic) "ar" else if (en) "en" else "fr"
    val index = if (lang=="ar") 2 else if(en) 1 else 0
    val c = channel
    if (c != null) {
        val pending by c.pending.collectAsState()
        val latestPages by rememberUpdatedState(pages)
        LaunchedEffect(c,pending,visible,verified,busy) {
            val id = pending ?: return@LaunchedEffect
            if (!verified || visible || busy || !c.ready()) return@LaunchedEffect
            val screen = withContext(Dispatchers.IO) { runCatching { c.open(id) }.getOrNull() }
            if (c.pending.compareAndSet(id,null) && c.ready() && api.expiresAt==session)
                noticePage(screen,latestPages)?.let(navigate)
        }
    }
    fun start() {
        if (busy || choices.isEmpty() || !StaffFirebase.configured) return
        busy = true
        failure = false
        val next = StaffNotices(app,session,BuildConfig.MN_SENDER,api::notice,lang)
        StaffNotices.current.get()?.let { StaffFirebase.stop(it) }
        StaffNotices.current.set(next)
        channel = next
        scope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching { StaffFirebase.enable(next,choices) }.getOrDefault(false) }
            if (!ok || !next.ready()) {
                StaffFirebase.stop(next)
                failure = true
                channel = null
            }
            busy = false
        }
    }
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it && visible) start() else failure = true
    }
    if (visible) AlertDialog(
        onDismissRequest = { if (!busy) close() },
        title = { Text(en.copyIn("Notifications","Notifications","الإشعارات")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(en.copyIn("Uniquement pour cette session et les rubriques choisies.",
                    "For this session and the selected topics only.","لهذه الجلسة والمواضيع المحددة فقط."))
                if (!StaffFirebase.configured) Text(en.copyIn("Service non configuré sur cette version.",
                    "Service not configured for this build.","الخدمة غير مهيأة في هذا الإصدار."))
                else if (failure || (c!=null && !busy && !c.ready()))
                    Text(en.copyIn("Notifications indisponibles. Vérifiez vos autorisations.",
                        "Notifications unavailable. Check permissions.","الإشعارات غير متاحة. تحقق من الأذونات."),
                        color=MaterialTheme.colorScheme.error)
                StaffNotices.categories.filterKeys { noticePage(StaffNotices.screens[it],pages)!=null }.forEach { (key,names) ->
                    Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                        Checkbox(if (c!=null && !busy) c.accepts(key) else key in choices,
                            { choices = if(it) choices+key else choices-key },
                            enabled = c==null && !busy && StaffFirebase.configured,
                            modifier = Modifier.semantics { contentDescription = names[index] })
                        Text(names[index])
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !busy && (c!=null || StaffFirebase.configured && choices.isNotEmpty()), onClick = {
                if (c!=null) { StaffFirebase.stop(c); channel=null; choices=emptySet(); failure=false }
                else if (Build.VERSION.SDK_INT>=33) permissions.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                else start()
            }) { Text(if(c==null) en.copyIn("Activer","Enable","تفعيل") else en.copyIn("Désactiver","Disable","إيقاف")) }
        },
        dismissButton = { TextButton(enabled=!busy,onClick=close) { Text(en.copyIn("Fermer","Close","إغلاق")) } })
}
