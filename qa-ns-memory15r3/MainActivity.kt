package cm.naxa.naxaservices

import android.os.Bundle
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.password
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import android.content.res.Configuration
import org.json.JSONObject

import androidx.compose.runtime.collectAsState
import cm.naxa.naxaservices.data.NaxaServicesLocalRepository
import cm.naxa.naxaservices.data.LocalPressingOrder
import cm.naxa.naxaservices.data.LocalPressingStatusEvent
import cm.naxa.naxaservices.data.LocalAppointment
import cm.naxa.naxaservices.data.LocalCashSession
import cm.naxa.naxaservices.data.LocalSale
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.core.view.WindowCompat
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.produceState
import cm.naxa.naxaservices.data.SecureLocalDatabase
import cm.naxa.naxaservices.data.NsServicesDatabase
import kotlinx.coroutines.Dispatchers
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import androidx.compose.foundation.Image
import cm.naxa.naxaservices.auth.AuthApi
import cm.naxa.naxaservices.auth.AuthApiException
import cm.naxa.naxaservices.auth.AuthSession
import cm.naxa.naxaservices.auth.StaffAccessB1
import cm.naxa.naxaservices.auth.ProvisionedAccess
import cm.naxa.naxaservices.auth.ProvisionScope
import cm.naxa.naxaservices.auth.RecoveryRequestItem
import cm.naxa.naxaservices.auth.RecoveryReset
import cm.naxa.naxaservices.auth.SessionVault
import cm.naxa.naxaservices.auth.RememberedSessionChanged
import cm.naxa.naxaservices.auth.discardRememberedSession
import cm.naxa.naxaservices.auth.isTemporarySessionFailure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.runtime.key
import java.util.Calendar
import cm.naxa.core.notifications.NotificationChannels
import cm.naxa.core.notifications.BriefingScheduler

class MainActivity : ComponentActivity() {
    // One opportunity per process. A restored Activity never replays a cold entrance.
    internal var coldEntrance = false
        private set
    internal var launchTicket:StartTicket?=null
        private set

    override fun onUserInteraction() {
        launchTicket?.finish()
        super.onUserInteraction()
    }
    private val memory by lazy { androidx.lifecycle.ViewModelProvider(this)[SessionMemory::class.java] }
    private val notificationOpenSignal = MutableStateFlow(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        androidx.core.content.ContextCompat.registerReceiver(this, screenObserver,
            android.content.IntentFilter(android.content.Intent.ACTION_SCREEN_OFF),
            androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED)
        enableEdgeToEdge()
        launchTicket=StartTicket.claim(savedInstanceState!=null)
        coldEntrance=launchTicket!=null
        launchTicket?.let { ticket ->
            lifecycle.addObserver(ticket)
            if (StartTicket.allowed(this)) {
                lifecycleScope.launch(Dispatchers.Default) { ticket.prepare(applicationContext) }
            } else ticket.finish()
        }
        setContent {
            NaxaServicesTheme {
                CompositionLocalProvider(LocalServicesStart provides launchTicket) {
                NaxaServicesRoot(memory, notificationOpenSignal) { light, lightNavigation ->
                    WindowCompat.getInsetsController(window, window.decorView)
                        .apply {
                            isAppearanceLightStatusBars = light
                            isAppearanceLightNavigationBars = lightNavigation
                        }
                }
                }
            }
        }
        consumeNotificationIntent(intent)
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeNotificationIntent(intent)
    }

    private fun consumeNotificationIntent(source: android.content.Intent?) {
        val notificationId = source?.getStringExtra("naxa_notification_id")
        if (!notificationId.isNullOrBlank()) {
            notificationOpenSignal.value = notificationOpenSignal.value + 1
            source.removeExtra("naxa_notification_id")
            source.removeExtra("naxa_notification_route")
        }
    }

    private val contentRoot get() = requireNotNull(findViewById<android.view.View>(android.R.id.content))
    private fun observeDeviceLock() {
        if (getSystemService(android.app.KeyguardManager::class.java)?.isDeviceLocked != false) {
            memory.unlocked.value = null
            SessionVault(applicationContext).forgetOnlineUnlock()
        }
    }
    private val screenObserver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context, intent: android.content.Intent) {
            observeDeviceLock()
        }
    }

    override fun onPause() {
        contentRoot.alpha = 0f
        contentRoot.importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        observeDeviceLock()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        observeDeviceLock()
        contentRoot.alpha = 1f
        contentRoot.importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
    }

    override fun onStart() {
        if (memory.stopped) {
            memory.stopped = false
            val next = memory.foreground.intValue + 1
            memory.foreground.intValue = next
            if (memory.current.value == null) memory.verified.intValue = next
        }
        super.onStart()
    }

    override fun onStop() {
        memory.stopped = true
        observeDeviceLock()
        super.onStop()
    }

    override fun onDestroy() {
        unregisterReceiver(screenObserver)
        super.onDestroy()
    }
}

internal enum class AppRoute {
    LOGIN, RECOVERY, CHANGE_PASSWORD, ACTIVITY_SETUP, LEGAL_ACCEPTANCE, DISCOVERY,
    DASHBOARD, AGENDA, PRESSING, WORK_ORDERS, CASH, SERVICES, CUSTOMERS, CUSTOMER_PROMOTIONS, NOTIFICATIONS, TEAM, STOCK, REPORTS,
    ORGANIZATION, NETWORK, SITES, WORKSTATIONS, SECURITY, SETTINGS, HELP, MENU,
    PROFILE, APPEARANCE, BILLING, SUBSCRIPTIONS, PURCHASES, TAXES, CHARGES, OBJECTIVES, TEAM_PERFORMANCE,
    AI_INSIGHTS, LIVECHAT, LOCAL_ACCOUNT, LOCAL_SITES
}

internal val offlineLocalRoutes = setOf(AppRoute.LOCAL_ACCOUNT, AppRoute.LOCAL_SITES, AppRoute.APPEARANCE,AppRoute.DASHBOARD,AppRoute.MENU,AppRoute.AGENDA,AppRoute.PRESSING,AppRoute.WORK_ORDERS,AppRoute.CASH,AppRoute.SERVICES,AppRoute.CUSTOMERS,AppRoute.STOCK,AppRoute.REPORTS,AppRoute.PURCHASES,AppRoute.CHARGES,AppRoute.OBJECTIVES)


@Composable
private fun NaxaServicesRoot(
    memory: SessionMemory,
    notificationOpenSignal: StateFlow<Int>,
    applyStatusBarAppearance: (Boolean,Boolean) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val api = remember { AuthApi(context.applicationContext) }
    val vault = remember { SessionVault(context.applicationContext) }
    val preferences = remember { NaxaServicesPreferences(context) }
    val localPinManager = remember(context) { LocalAccessPinManager(context) }
    val lockGenerationValue = memory.foreground.intValue
    val scope = rememberCoroutineScope()

    var route by rememberSaveable { mutableStateOf(AppRoute.LOGIN.name) }
    var session by memory.current
    var offlineRestored by memory.offline
    var restoring by remember { mutableStateOf(session == null && vault.binding() != null) }
    val notificationOpenRequest by notificationOpenSignal.collectAsState()
    val pushRegistration by PushTokenRegistry.state.collectAsState()

    LaunchedEffect(notificationOpenRequest, session?.account?.memberId) {
        if (notificationOpenRequest > 0 && session != null) {
            route = AppRoute.NOTIFICATIONS.name
        }
    }

    LaunchedEffect(Unit) {
        PushTokenRegistry.initialize(context)
    }
    LaunchedEffect(
        lockGenerationValue,
        pushRegistration.enabled,
        pushRegistration.token,
        pushRegistration.retryNonce,
        session?.accessToken,
        session?.account?.memberId,
        offlineRestored
    ) {
        val activeSession = session
        val requested = pushRegistration
        val registrationAttempt = requested.retryNonce
        if (!requested.enabled || activeSession == null || offlineRestored) {
            if(requested.registeredSessionKey!=null)PushTokenRegistry.markUnregistered()
            return@LaunchedEffect
        }
        if (
            android.os.Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.POST_NOTIFICATIONS
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            PushTokenRegistry.markFailed("POST_NOTIFICATIONS_PERMISSION_REQUIRED", registrationAttempt)
            runCatching { api.revokeCurrentDevicePushTokens(activeSession.accessToken) }
            return@LaunchedEffect
        }
        val token = requested.token
        if (token.isNullOrBlank()) {
            runCatching { FirebasePushClient.fetchToken(context) }
                .onSuccess { PushTokenRegistry.updateToken(context, it, registrationAttempt) }
                .onFailure { failure ->
                    if (failure is CancellationException) throw failure
                    PushTokenRegistry.markFailed("FCM_TOKEN_FETCH_FAILED", registrationAttempt)
                }
            return@LaunchedEffect
        }
        val registrationSessionKey = activeSession.account.memberId + ":" + activeSession.accessToken.hashCode()
        if (requested.registeredSessionKey == registrationSessionKey) return@LaunchedEffect
        if (requested.registeredSessionKey != null) {
            PushTokenRegistry.markUnregistered()
            return@LaunchedEffect
        }
        runCatching { api.registerPushToken(activeSession.accessToken, token) }
            .onSuccess { if (session?.accessToken == activeSession.accessToken) PushTokenRegistry.markRegistered(activeSession.account.memberId, registrationSessionKey, registrationAttempt, activeSession.deadlineTick) }
            .onFailure { failure ->
                if (failure is CancellationException) throw failure
                if (session?.accessToken == activeSession.accessToken) {
                    PushTokenRegistry.markFailed("FCM_TOKEN_REGISTRATION_FAILED", registrationAttempt)
                }
            }
    }
    var localPinUnlockedMemberId by memory.unlocked
    // Login and legal onboarding do not depend on the local ERP database.
    // Open only after authentication and local PIN, without showing ERP before verification.
    val needsDatabase=session?.let{!it.requirePasswordChange&&localPinUnlockedMemberId==it.account.memberId}==true
    var databaseRetry by remember { mutableIntStateOf(0) }
    val databaseResult by produceState<Result<NsServicesDatabase>?>(null, needsDatabase, databaseRetry) {
        value=null
        if(needsDatabase){
            value=withContext(Dispatchers.IO){
                try{Result.success(SecureLocalDatabase.open(context))}
                catch(c:CancellationException){throw c}
                catch(failure:Exception){Result.failure(failure)}
            }
        }
    }
    val localDatabase=databaseResult?.getOrNull()
    DisposableEffect(localDatabase){onDispose{localDatabase?.close()}}
    val queueOwner=session?.let{current->if(current.deviceId.isNotBlank())cm.naxa.naxaservices.data.LocalQueueOwner(current.account.organizationId,current.account.memberId,current.deviceId)else null}
    val localRepository=remember(localDatabase,queueOwner){if(queueOwner==null)null else localDatabase?.let{NaxaServicesLocalRepository(it,queueOwner)}}

    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var pendingRefresh by remember { mutableStateOf<String?>(null) }
    var recoveryAttempt by remember { mutableIntStateOf(0) }
    var rememberSession by memory.persistent
    var locale by rememberSaveable { mutableStateOf(preferences.accessLanguage()) }
    var accessLanguage by rememberSaveable { mutableStateOf(preferences.accessLanguage()) }
    var lightTheme by rememberSaveable { mutableStateOf(preferences.isLightNow()) }
    var tourActive by rememberSaveable { mutableStateOf(false) }
    var tourStep by rememberSaveable { mutableIntStateOf(0) }
    var torchTarget by remember { mutableStateOf<Offset?>(null) }
    var nightActivation by remember { mutableStateOf(false) }
    var previousLightTheme by remember { mutableStateOf(lightTheme) }
    LaunchedEffect(lightTheme) {
        val changed = previousLightTheme != lightTheme
        previousLightTheme = lightTheme
        nightActivation = changed && !lightTheme && preferences.flashlightEnabled()
        if (nightActivation) { delay(1700L); nightActivation = false }
    }



    fun routeAfterAuthentication(auth: AuthSession): String {
        locale = preferences.displayLanguage(preferences.memberLocale(auth.account.memberId) ?: auth.account.defaultLocale)
        preferences.saveLocale(locale)
        preferences.saveMemberLocale(auth.account.memberId, locale)
        val activity = auth.account.activityProfile
        if (activity.isNullOrBlank() || activity.equals("null",true)) {
            tourActive = false
            return AppRoute.ACTIVITY_SETUP.name
        }
        preferences.saveActivity(auth.account.organizationId, activity)
        val acceptedTerms = "terms:$TERMS_VERSION" in auth.account.acceptedLegalDocs
        val acceptedPrivacy = "privacy:$PRIVACY_VERSION" in auth.account.acceptedLegalDocs
        if (!acceptedTerms || !acceptedPrivacy) {
            tourActive = false
            return AppRoute.LEGAL_ACCEPTANCE.name
        }
        if (!auth.account.discoveryCompleted) {
            tourActive = false
            return AppRoute.DISCOVERY.name
        }
        tourStep = 0
        tourActive = !auth.account.tourCompleted
        return AppRoute.DASHBOARD.name
    }

    val coldStart=LocalServicesStart.current
    LaunchedEffect(recoveryAttempt) {
        if(session!=null){coldStart?.finish();return@LaunchedEffect}
        // Process death can restore a saved ERP/onboarding route without its session.
        // Restart authentication rather than waiting forever for a login route.
        route=AppRoute.LOGIN.name
        pendingRefresh = vault.loadRefreshToken()
        val saved = pendingRefresh
        val binding=vault.binding()
        restoring = !saved.isNullOrBlank() && binding != null
        if (!restoring) coldStart?.finish()
        if (!saved.isNullOrBlank() && binding!=null) {
            rememberSession = true
            while (pendingRefresh == saved && session == null) {
                if (route != AppRoute.LOGIN.name || busy) { delay(15_000L); continue }
                busy = true
                try {
                    val restored = memory.restore {
                        vault.refreshRemembered(binding){api.refresh(it, rememberDevice=true)}
                    }
                    if (vault.binding() != binding || vault.loadRefreshToken() != restored.refreshToken)
                        throw RememberedSessionChanged()
                    if (pendingRefresh != saved || session != null || route != AppRoute.LOGIN.name) break
                    if (!restored.requirePasswordChange && vault.hasOnlineUnlock(binding) &&
                        context.getSystemService(android.app.KeyguardManager::class.java)?.isDeviceLocked == false) {
                        localPinUnlockedMemberId = restored.account.memberId
                    }
                    memory.verified.intValue = memory.foreground.intValue
                    session = restored
                    pendingRefresh = null
                    message = null
                    route = if (restored.requirePasswordChange) AppRoute.CHANGE_PASSWORD.name else routeAfterAuthentication(restored)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    if (pendingRefresh != saved || session != null) break
                    if (failure is RememberedSessionChanged && vault.binding() != null) {
                        recoveryAttempt++
                        return@LaunchedEffect
                    }
                    if (failure is RememberedSessionChanged || discardRememberedSession((failure as? AuthApiException)?.statusCode)) {
                        pendingRefresh = null
                        rememberSession = false
                        message = (if(accessLanguage=="ar") "انتهت الجلسة أو أُلغيت. سجّل الدخول مجددًا." else "Session expirée ou révoquée. Connecte-toi à nouveau.")
                    } else {
                        // A transport failure is not a revocation. Keep the encrypted token and retry.
                        message = (if(accessLanguage=="ar") "الاتصال غير متاح. احتُفظ بجلستك المحفوظة." else "Connexion indisponible. Votre session mémorisée est conservée.")
                        val cached=if(isTemporarySessionFailure(failure))vault.loadOfflineSnapshot() else null
                        if(cached!=null && localPinManager.isConfigured(cached.account.memberId)){
                            offlineRestored=true;session=cached;pendingRefresh=null;localPinUnlockedMemberId=null
                            route=AppRoute.DASHBOARD.name;tourActive=false
                            message=if(cached.account.defaultLocale=="en") "Offline. Changes are waiting to be sent." else "Hors connexion. Modifications en attente d’envoi."
                        }
                    }
                } finally { coldStart?.finish(); busy = false; restoring = pendingRefresh != null && session == null }
                if (pendingRefresh == saved) delay(15_000L)
            }
        }
    }

    LaunchedEffect(session?.deviceId, rememberSession,offlineRestored,session?.requirePasswordChange) {
        val activeSession = session
        if (
            rememberSession && !offlineRestored &&
            activeSession != null && !activeSession.requirePasswordChange &&
            activeSession.deviceId.isNotBlank() &&
            SupplierSyncCoordinator.isConfigured()
        ) {
            NaxaServicesSyncScheduler.schedule(context)
            NaxaServicesSyncScheduler.enqueueNow(context)
        } else {
            NaxaServicesSyncScheduler.cancel(context)
        }
    }

    LaunchedEffect(accessLanguage,locale) {
        val notificationContext=context.servicesContext()
        val lang=preferences.displayLanguage(locale)
        NotificationChannels.create(notificationContext)
        val notificationIcon = R.drawable.naxa_services_monogram
        BriefingScheduler.schedule(
            notificationContext, 7, 0,
            when(lang){"ar"->"NAXA SERVICES — ملخّص الصباح";"en"->"Morning briefing";"ff-CM"->"Jaŋtol subaka";else->"NAXA SERVICES — Briefing du matin"},
            when(lang){"ar"->"افتح لوحة المعلومات لمراجعة العمليات والمواعيد والمخزون والأهداف.";"en"->"Check your operations, appointments, inventory and goals.";"ff-CM"->"Ƴeew golle, fijirde e ko desanaa.";else->"Ouvre ton tableau de bord pour consulter les opérations, rendez-vous, stocks et objectifs."},
            notificationIcon, NotificationChannels.OPERATIONS
        )
        BriefingScheduler.schedule(
            notificationContext, 19, 0,
            when(lang){"ar"->"NAXA SERVICES — ملخّص المساء";"en"->"Evening briefing";"ff-CM"->"Jaŋtol kikiiɗe";else->"NAXA SERVICES — Briefing du soir"},
            when(lang){"ar"->"راجع المبيعات والصندوق والتسليمات ومهام الغد.";"en"->"Review sales, cash, deliveries and tomorrow’s tasks.";"ff-CM"->"Ƴeew jaaygol, ceede e golle janngo.";else->"Vérifie les ventes, la caisse, les dossiers à livrer et les tâches du lendemain."},
            notificationIcon, NotificationChannels.OPERATIONS
        )
    }

    LaunchedEffect(Unit) {
        while (true) {
            lightTheme = preferences.isLightNow()
            delay(60_000L)
        }
    }

    LaunchedEffect(torchTarget) {
        if (torchTarget != null) {
            delay(1_400L)
            torchTarget = null
        }
    }

    LaunchedEffect(session?.accessToken,localPinUnlockedMemberId,rememberSession,offlineRestored) {
        val current=session?:return@LaunchedEffect
        if(offlineRestored||!rememberSession||localPinUnlockedMemberId!=current.account.memberId||!localPinManager.isConfigured(current.account.memberId))return@LaunchedEffect
        val expected=vault.binding()?:return@LaunchedEffect
        try{
            val access=api.subscriptionAccess(current.accessToken)
            if(session?.accessToken==current.accessToken&&!offlineRestored&&rememberSession)vault.saveOfflineSnapshot(current,access,expected)
        }catch(c:CancellationException){throw c}catch(failure:Exception){
            // A failed authoritative entitlement check must not leave a previously
            // issued offline grant usable. Only an actual temporary transport
            // failure may preserve the existing bounded snapshot.
            if(!isTemporarySessionFailure(failure)&&session?.accessToken==current.accessToken)
                vault.invalidateOfflineSnapshot(expected)
        }
    }
    LaunchedEffect(offlineRestored,session?.refreshToken) {
        while(offlineRestored&&session!=null){
            if(vault.loadOfflineSnapshot()==null){
                offlineRestored=false;session=null;localPinUnlockedMemberId=null;route=AppRoute.LOGIN.name
                message=(if(accessLanguage=="ar") "انتهى إذن الوصول المحلي. سجّل الدخول للاستئناف." else "Autorisation locale expirée. Reconnectez-vous pour reprendre.")
                if(rememberSession)recoveryAttempt++
                break
            }
            delay(1000L)
        }
    }
    var expiredToken by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(session?.accessToken,session?.deadlineTick,offlineRestored) {
        val current = session ?: return@LaunchedEffect
        if (offlineRestored) return@LaunchedEffect
        while (true) {
            val left = current.deadlineTick - android.os.SystemClock.elapsedRealtime()
            if (left <= 0) break
            delay(minOf(left,1000L))
        }
        if (session?.accessToken == current.accessToken) expiredToken = current.accessToken
    }
    // One foreground renewal path for TTL, task return and offline recovery.
    // Keep the current route behind a privacy shield while authority is checked.
    LaunchedEffect(session?.refreshToken,session?.deadlineTick,offlineRestored,session?.requirePasswordChange,lockGenerationValue) {
        val current = session ?: return@LaunchedEffect
        val ticket = lockGenerationValue
        val checkNow = memory.verified.intValue != ticket
        val persisted = rememberSession
        val binding = if (persisted) vault.binding() else null
        if (!checkNow) {
            if (offlineRestored) delay(15000L) else {
                val left = current.deadlineTick - android.os.SystemClock.elapsedRealtime()
                val renew = current.deadlineTick - minOf(60000L,(left/2).coerceAtLeast(0L))
                while (true) {
                    val remaining = renew - android.os.SystemClock.elapsedRealtime()
                    if (remaining <= 0) break
                    delay(minOf(remaining,15000L))
                }
            }
        }
        while (session?.accessToken == current.accessToken && memory.foreground.intValue == ticket) {
            try {
                val next = memory.renew(current) {
                    if (persisted) {
                        val expected = binding ?: throw RememberedSessionChanged()
                        if (expected.memberId != current.account.memberId || expected.deviceId != current.deviceId ||
                            expected.organizationId != current.account.organizationId) throw RememberedSessionChanged()
                        vault.refreshRemembered(expected) { api.refresh(it,rememberDevice=true) }
                    } else api.refresh(current.refreshToken,rememberDevice=false)
                }
                if (session?.accessToken != current.accessToken || memory.foreground.intValue != ticket) return@LaunchedEffect
                if (next.requirePasswordChange) {
                    vault.clearOfflineSnapshot()
                    localPinUnlockedMemberId = null
                    route = AppRoute.CHANGE_PASSWORD.name
                } else if (offlineRestored || current.requirePasswordChange ||
                    current.account.activityProfile != next.account.activityProfile ||
                    current.account.acceptedLegalDocs != next.account.acceptedLegalDocs ||
                    current.account.discoveryCompleted != next.account.discoveryCompleted) {
                    route = routeAfterAuthentication(next)
                }
                offlineRestored = false
                session = next
                expiredToken = null
                memory.verified.intValue = ticket
                return@LaunchedEffect
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) {
                if (session?.accessToken != current.accessToken || memory.foreground.intValue != ticket) return@LaunchedEffect
                if (isTemporarySessionFailure(error) || (error is AuthApiException && error.statusCode in listOf(429,500,502,503,504))) {
                    val cached = if (persisted && isTemporarySessionFailure(error)) vault.loadOfflineSnapshot() else null
                    if (cached != null && cached.account.memberId == current.account.memberId &&
                        cached.account.organizationId == current.account.organizationId && cached.deviceId == current.deviceId &&
                        localPinManager.isConfigured(cached.account.memberId)) {
                        if (!offlineRestored) {
                            localPinUnlockedMemberId = null
                            offlineRestored = true
                            session = cached
                            route = AppRoute.DASHBOARD.name
                            tourActive = false
                        }
                        memory.verified.intValue = ticket
                    }
                    delay(15000L)
                    continue
                }
                // A rejected token, changed account or invalid response cannot grant workspace access.
                if (binding != null && binding.memberId == current.account.memberId &&
                    binding.deviceId == current.deviceId && binding.organizationId == current.account.organizationId &&
                    binding == vault.binding()) vault.clear()
                PushTokenRegistry.disable(context)
                rememberSession = false
                localPinUnlockedMemberId = null
                session = null
                offlineRestored = false
                route = AppRoute.LOGIN.name
                memory.verified.intValue = ticket
                message = when(accessLanguage){
                    "ar" -> "انتهت الجلسة أو أُلغيت. سجّل الدخول مجددًا."
                    "en" -> "Session expired or revoked. Sign in again."
                    "ff-CM" -> "Naatgol maa gasii. Naat kadi."
                    else -> "Session expirée ou révoquée. Connecte-toi à nouveau."
                }
                return@LaunchedEffect
            }
        }
    }


    suspend fun submittedTerms(signed:AuthSession,selectedEdition:LegalEdition?):AuthSession {
        return if(selectedEdition==null||signed.requirePasswordChange)signed else {
                    val accepted=signed.account.acceptedLegalDocs.toMutableSet()
                    try {
                        for((type,version) in listOf("terms" to TERMS_VERSION,"privacy" to PRIVACY_VERSION)){
                            if("$type:$version" !in accepted){
                                api.acceptLegalDocument(signed.accessToken,type,version,selectedEdition.tag)
                                accepted.add("$type:$version")
                            }
                        }
                    }catch(c:kotlinx.coroutines.CancellationException){throw c}
                    catch(_:Exception){ /* Unconfirmed documents stay pending for explicit retry. */ }
                    signed.copy(account=signed.account.copy(acceptedLegalDocs=accepted))
                }
    }

    fun signOut() {
        val token = vault.loadAccessToken() ?: session?.accessToken
        val org = session?.account?.organizationId ?: vault.binding()?.organizationId
        vault.clear()
        NaxaServicesSyncScheduler.cancel(context)
        if (!org.isNullOrBlank()) androidx.work.WorkManager.getInstance(context).cancelUniqueWork(
            "naxa-services-charge-reminders-" + org)
        PushTokenRegistry.disable(context)
        rememberSession=false; localPinUnlockedMemberId=null; session=null; pendingRefresh=null
        restoring=false; offlineRestored=false; tourActive=false; busy=false; message=null
        route=AppRoute.LOGIN.name
        if (!token.isNullOrBlank()) memory.endSession(api,token)
    }

    val onLogin: (String, String, Boolean) -> Unit = submitLogin@{ identifier, password, rememberMe ->
        if(busy || route!=AppRoute.LOGIN.name) return@submitLogin
        busy = true
        pendingRefresh = null
        offlineRestored=false
        // An explicit login starts a new generation, even for the same member/device.
        vault.clear()
        scope.launch {
            message = null
            val selectedEdition=LegalEdition.resolve(accessLanguage)
            runCatching {
                val signed=api.login(identifier,password,rememberMe)
                submittedTerms(signed,selectedEdition)
            }
                .onSuccess { authenticated ->
                    val selectedLocale = preferences.displayLanguage(preferences.memberLocale(authenticated.account.memberId) ?: locale)
                    val withLocale = authenticated.copy(account = authenticated.account.copy(defaultLocale = selectedLocale))
                    if (accessLanguage!="ar" && preferences.memberLocale(authenticated.account.memberId) == null) {
                        runCatching { api.setMemberPreferredLocale(authenticated.accessToken, selectedLocale) }
                            .onSuccess { preferences.saveMemberLocale(authenticated.account.memberId, selectedLocale) }
                    }
                    memory.verified.intValue = memory.foreground.intValue
                    localPinUnlockedMemberId = null
                    session = withLocale
                    rememberSession = rememberMe
                    if (rememberMe) vault.save(withLocale) else vault.clear()
                    route = if (withLocale.requirePasswordChange) AppRoute.CHANGE_PASSWORD.name else routeAfterAuthentication(withLocale)
                }
                .onFailure { message = if(accessLanguage=="ar") "تعذّر تسجيل الدخول. تحقّق من بياناتك." else it.uiFailure(accessLanguage, UiFailure.LOGIN) }
            busy = false
        }
    }

    var recoverySent by remember { mutableStateOf(false) }
    val onRecovery: (String, String) -> Unit = submitRecovery@{ identifier, note ->
        if(busy || route!=AppRoute.RECOVERY.name) return@submitRecovery
        busy = true
        scope.launch {
            message = null
            recoverySent=false
            runCatching { api.requestRecovery(identifier, note) }
                .onSuccess {
                    recoverySent=true
                    message = when(accessLanguage){
                        "ar" -> "إذا عثرنا على الحساب، فسيتحقق المسؤول من هويتك."
                        "en" -> "If the account can be found, a manager will verify your identity."
                        "ff-CM" -> "So konte ɗee njiyii, jiiloowo maa ƴeewto ko a woni."
                        else -> "Si le compte est retrouvé, le responsable vérifiera votre identité."
                    }
                }
                .onFailure { message = if(accessLanguage=="ar") "تعذّر إرسال طلب الاسترداد. حاول مجددًا." else it.uiFailure(accessLanguage, UiFailure.REQUEST) }
            busy = false
        }
    }

    val onChangePassword: (String, String, String) -> Unit = changePassword@{ current, next, alias ->
        if(busy || route!=AppRoute.CHANGE_PASSWORD.name) return@changePassword
        val active = session
        if (active == null) {
            route = AppRoute.LOGIN.name
            message = if(accessLanguage=="ar") "انتهت الجلسة. سجّل الدخول مجددًا." else "Session expirée. Connecte-toi à nouveau."
        } else {
            busy = true
            scope.launch {
                val selectedEdition=LegalEdition.resolve(accessLanguage)
                runCatching { submittedTerms(api.changePassword(active, current, next, alias),selectedEdition) }
                    .onSuccess {
                        if (session?.accessToken != active.accessToken) return@onSuccess
                        session = it
                        if (vault.loadRefreshToken() != null) vault.save(it)
                        route = routeAfterAuthentication(it)
                        message = null
                    }
                    .onFailure { message = if(accessLanguage=="ar") "تعذّر تغيير كلمة المرور. تحقّق من البيانات." else it.uiFailure(accessLanguage, UiFailure.CHANGE) }
                busy = false
            }
        }
    }

    val active = session
    val verifying = restoring || (active != null && (memory.verified.intValue != lockGenerationValue ||
        (!offlineRestored && expiredToken == active.accessToken)))
    val isAccess=route in setOf(AppRoute.LOGIN.name,AppRoute.RECOVERY.name,AppRoute.CHANGE_PASSWORD.name)
    val currentLocale = if(isAccess) accessLanguage else preferences.displayLanguage(active?.account?.defaultLocale ?: locale)
    val appConfiguration = remember(currentLocale, LocalConfiguration.current) {
        Configuration(context.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(currentLocale))
            setLayoutDirection(Locale.forLanguageTag(currentLocale))
        }
    }

    val localizedContext = remember(context, appConfiguration) { workspaceContext(context,appConfiguration) }
    val currentRoute = AppRoute.valueOf(route)
    val currentSession = session
    val workspaceEdgeToEdge = currentRoute !in setOf(
        AppRoute.LOGIN, AppRoute.RECOVERY, AppRoute.CHANGE_PASSWORD,
        AppRoute.ACTIVITY_SETUP, AppRoute.LEGAL_ACCEPTANCE, AppRoute.DISCOVERY
    ) && currentSession != null && currentSession.account.memberId == localPinUnlockedMemberId &&
        localRepository != null && (!offlineRestored || currentRoute in offlineLocalRoutes)
    val photoAccess=route==AppRoute.LOGIN.name || route==AppRoute.RECOVERY.name
    SideEffect { applyStatusBarAppearance(lightTheme && !photoAccess,lightTheme) }
    NaxaServicesTheme(light = lightTheme) {
        CompositionLocalProvider(LocalLayoutDirection provides (if(currentLocale=="ar") androidx.compose.ui.unit.LayoutDirection.Rtl else androidx.compose.ui.unit.LayoutDirection.Ltr), LocalConfiguration provides appConfiguration, androidx.compose.ui.platform.LocalContext provides localizedContext) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier.fillMaxSize().then(if (verifying) Modifier.graphicsLayer { alpha = 0f }.clearAndSetSemantics { } else Modifier).then(
                        if(photoAccess) Modifier else if (workspaceEdgeToEdge) {
                            Modifier.windowInsetsPadding(
                                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                            )
                        } else Modifier.safeDrawingPadding()
                    ).testTag("ns-route-"+route).pointerInput(lightTheme, preferences.flashlightEnabled(),photoAccess) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Final)
                                val down = event.changes.firstOrNull { it.changedToDown() }
                                if (down != null && !photoAccess) torchTarget = down.position
                            }
                        }
                    }
                ) {
                    when (AppRoute.valueOf(route)) {
                        AppRoute.LOGIN, AppRoute.RECOVERY -> if (!restoring) LoginScreen(
                            busy, if(route==AppRoute.LOGIN.name && accessLanguage=="ar" && message?.any { it in 'A'..'Z' || it in 'a'..'z' }==true) "يرجى تسجيل الدخول مجددًا للمتابعة." else message, accessLanguage,
                            onLogin,
                            { message=null; recoverySent=false; route = AppRoute.RECOVERY.name },
                            onLocale = { accessLanguage=it; preferences.saveAccessLanguage(it); message=null
                                locale=it;preferences.saveLocale(it)
                            },
                            lightTheme = lightTheme,
                            recovering=route==AppRoute.RECOVERY.name, recoverySent=recoverySent,
                            onRecovery=onRecovery,onRecoveryBack={ message=null; recoverySent=false; route = AppRoute.LOGIN.name },
                            activate = { id,code,personal,alias -> api.activate(id,code,personal,alias) },
                            onToggleTheme = { val next = !lightTheme; preferences.saveTheme(if(next) "light" else "dark", preferences.nightStart(), preferences.nightEnd(), preferences.flashlightEnabled()); lightTheme = next }
                        )

                        AppRoute.CHANGE_PASSWORD -> ChangePasswordScreen(busy, message, onChangePassword)
                        AppRoute.ACTIVITY_SETUP -> {
                            val current = session
                            if (current == null) route = AppRoute.LOGIN.name
                            else ActivitySelectionScreen(
                                locale = currentLocale,
                                initialSelection = preferences.cachedActivity(current.account.organizationId),
                                canChoose = current.account.roleCode == "promoter",
                                busy = busy,
                                error = message,
                                onLogout = ::signOut
                            ) { selected ->
                                scope.launch {
                                    busy = true
                                    message = null
                                    runCatching { api.setOrganizationActivityProfile(current.accessToken, selected) }
                                        .onSuccess { saved ->
                                            if (session?.accessToken != current.accessToken) return@onSuccess
                                            preferences.saveActivity(current.account.organizationId, saved)
                                            val updated = current.copy(account = current.account.copy(activityProfile = saved))
                                            session = updated
                                            route = routeAfterAuthentication(updated)
                                        }
                                        .onFailure { message = it.uiFailure(locale, UiFailure.PROMOTER) }
                                    busy = false
                                }
                            }
                        }
                        AppRoute.LEGAL_ACCEPTANCE -> {
                            val current = session
                            if (current == null) route = AppRoute.LOGIN.name
                            else {
                                val hasTerms = "terms:$TERMS_VERSION" in current.account.acceptedLegalDocs
                                val hasPrivacy = "privacy:$PRIVACY_VERSION" in current.account.acceptedLegalDocs
                                var lang by remember(current.account.memberId){mutableStateOf(LegalEdition.resolve(accessLanguage)?.tag?:"fr")}
                                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)){
                                    androidx.compose.foundation.layout.Row {
                                        listOf("fr","en","ar").forEach { tag->
                                            TextButton(enabled=!busy,onClick={lang=tag}){ Text(tag.uppercase(Locale.ROOT)) }
                                        }
                                    }
                                    CompositionLocalProvider(LocalLayoutDirection provides if(lang=="ar")androidx.compose.ui.unit.LayoutDirection.Rtl else androidx.compose.ui.unit.LayoutDirection.Ltr){ AccessTerms(lang) }
                                    if(!message.isNullOrBlank())AccessNotice(message.orEmpty(),false)
                                    Button(enabled=!busy,onClick={
                                        if(!busy){
                                            busy=true;message=null
                                            scope.launch {
                                                try{
                                                    if(!hasTerms)api.acceptLegalDocument(current.accessToken,"terms",TERMS_VERSION,lang)
                                                    if(!hasPrivacy)api.acceptLegalDocument(current.accessToken,"privacy",PRIVACY_VERSION,lang)
                                                    if(session?.accessToken==current.accessToken){
                                                        val updated=current.copy(account=current.account.copy(acceptedLegalDocs=current.account.acceptedLegalDocs+setOf("terms:$TERMS_VERSION","privacy:$PRIVACY_VERSION")))
                                                        session=updated
                                                        route=routeAfterAuthentication(updated)
                                                    }
                                                }catch(c:kotlinx.coroutines.CancellationException){throw c}
                                                catch(_:Exception){message=when(lang){"ar"->"تعذر الحفظ. حاول مجددًا";"en"->"Could not save. Retry.";else->"Enregistrement impossible. Réessayez."}}
                                                finally{busy=false}
                                            }
                                        }
                                    }){Text(when(lang){"ar"->"متابعة";"en"->"Continue";else->"Continuer"})}
                                    TextButton(enabled=!busy,onClick=::signOut){Text(stringResource(R.string.sign_out))}
                                }
                            }
                        }
                        AppRoute.DISCOVERY -> {
                            val current=session
                            if(current==null) LaunchedEffect(Unit){route=AppRoute.LOGIN.name}
                            else if(current.account.activityProfile.isNullOrBlank() || current.account.activityProfile.equals("null",true)){
                                LaunchedEffect(current.accessToken){message=null;route=AppRoute.ACTIVITY_SETUP.name}
                            } else DiscoveryExit(currentLocale,current.accessToken,
                                save={api.completeOnboardingStep(current.accessToken,"discovery")},
                                leave={
                                    check(session?.accessToken==current.accessToken && current.deadlineTick>android.os.SystemClock.elapsedRealtime())
                                    run {
                                        val updated=current.copy(account=current.account.copy(discoveryCompleted=true))
                                        session=updated
                                        message=null
                                        route=routeAfterAuthentication(updated)
                                    }
                                })
                        }
                        else -> {
                            val current = session
                            if (current == null) {
                                route = AppRoute.LOGIN.name
                            } else if(localPinUnlockedMemberId!=current.account.memberId){
                                Box(Modifier.fillMaxSize())
                            } else if(localRepository==null){
                                Column(Modifier.fillMaxSize().padding(24.dp),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
                                    if(databaseResult==null)CircularProgressIndicator()
                                    else{
                                        Text(localizedArabic("البيانات المحلية غير متاحة. لم تُحذف أي بيانات تلقائيًا.","Données locales indisponibles. Aucune donnée effacée automatiquement.","Local data unavailable. No data automatically erased.","Keɓe nokkuure heɓotaako. Keɓe momtaaka."))
                                        Button(onClick={databaseRetry++}){Text(localizedArabic("إعادة المحاولة","Réessayer","Retry","Fuɗɗito"))}
                                    }
                    TextButton(onClick=::signOut){Text(stringResource(R.string.sign_out))}
                                }
                            } else if(offlineRestored&&AppRoute.valueOf(route) !in offlineLocalRoutes){
                                AccessDeniedContent(Modifier.fillMaxSize()){route=AppRoute.DASHBOARD.name}
                            } else {
                                val capturedBinding=if(rememberSession)vault.binding() else null
                                key(current.account.memberId,current.account.organizationId,current.account.roleCode,current.account.activeSiteIds,current.deviceId,offlineRestored){
                                ErpScreen(
                                    offlineLocal=offlineRestored,
                                    route = AppRoute.valueOf(route),
                                    authApi = api,
                                    activeSession = current.copy(account=current.account.copy(defaultLocale=currentLocale)),
                                    localRepository = localRepository,
                                    accountName = current.account.displayName,
                                    roleCode = current.account.roleCode,
                                    lightTheme = lightTheme,
                                    onTheme = {
                                        val nextMode = if (lightTheme) "dark" else "light"
                                        preferences.saveTheme(nextMode, preferences.nightStart(), preferences.nightEnd(), preferences.flashlightEnabled())
                                        lightTheme = !lightTheme
                                    },
                                    onNavigate = { route = it.name },
                                    onLogout = ::signOut,
                                    message = message,
                                    onDismissMessage = { message = null },
                                    preferences = preferences,
                                    locale = currentLocale,
                                    onAppearanceChanged = { selected -> lightTheme = selected },
                                    onLocale = { selectedLocale ->
                                        scope.launch {
                                            busy = true
                                            accessLanguage=selectedLocale
                                            preferences.saveAccessLanguage(selectedLocale)
                                            runCatching { if(selectedLocale!="ar") api.setMemberPreferredLocale(current.accessToken, selectedLocale) }
                                                .onSuccess {
                                                    preferences.saveLocale(selectedLocale)
                                                    preferences.saveMemberLocale(current.account.memberId, selectedLocale)
                                                    locale = selectedLocale
                                                    if(session==current) session = current.copy(account = current.account.copy(defaultLocale = selectedLocale))
                                                }
                                                .onFailure {
                                                    preferences.saveLocale(selectedLocale)
                                                    preferences.saveMemberLocale(current.account.memberId, selectedLocale)
                                                    locale = selectedLocale
                                                    if(session==current) session = current.copy(account = current.account.copy(defaultLocale = selectedLocale))
                                                    message = (if(accessLanguage=="ar") "حُفظت اللغة على هذا الجهاز. ستُعاد محاولة المزامنة عند تسجيل الدخول المقبل." else "Langue enregistrée sur cet appareil. La synchronisation du profil sera réessayée à la prochaine connexion.")
                                                }
                                            busy = false
                                        }
                                    },
                                    activityProfile = current.account.activityProfile,
                                    onSessionUpdated = { updated ->
                                        // A site creation changes account metadata, never credentials.
                                        if(session==current && updated.account.memberId==current.account.memberId &&
                                            updated.account.organizationId==current.account.organizationId &&
                                            updated.deviceId==current.deviceId){
                                            if(capturedBinding!=null)vault.invalidateOfflineSnapshot(capturedBinding)
                                            session=current.copy(account=updated.account)
                                        }
                                    },
                                    tourActive = tourActive,
                                    tourStep = tourStep,
                                    onTourNext = { if(tourStep<4)tourStep+=1 },
                                    onTourSkip = {
                                        check(session==current)
                                        api.completeOnboardingStep(current.accessToken,"tour")
                                        // A late reply must not dismiss a different member's tutorial.
                                        check(session==current)
                                        session=current.copy(account=current.account.copy(tourCompleted=true))
                                        tourActive=false
                                    }
                                )
                                }
                            }
                        }
                    }
                    MiniTorchOverlay(
                        target = torchTarget,
                        active = !lightTheme && preferences.flashlightEnabled(),
                        activation = nightActivation
                    )
                    val gatedSession = session
                    if (gatedSession != null && !gatedSession.requirePasswordChange &&
                        LocalAccessPinGatePolicy.requiresUnlock(
                            gatedSession.account.memberId,
                            localPinUnlockedMemberId
                        )
                    ) {
                        val pinIsConfigured = localPinManager.isConfigured(gatedSession.account.memberId)
                        if(!pinIsConfigured){
                            LaunchedEffect(gatedSession.accessToken,offlineRestored,lockGenerationValue) {
                                if(onlineWithoutPin(localPinManager.isConfigured(gatedSession.account.memberId),offlineRestored,
                                        gatedSession.requirePasswordChange,gatedSession.deadlineTick,android.os.SystemClock.elapsedRealtime()) &&
                                        session?.accessToken==gatedSession.accessToken){
                                    localPinUnlockedMemberId=gatedSession.account.memberId
                                } else if(session?.accessToken==gatedSession.accessToken) {
                                    localPinUnlockedMemberId=null
                                    offlineRestored=false
                                    session=null
                                    route=AppRoute.LOGIN.name
                                }
                            }
                        } else key(gatedSession.account.memberId, pinIsConfigured, lockGenerationValue) {
                            LocalAccessPinGate(
                                memberId = gatedSession.account.memberId,
                                displayName = gatedSession.account.displayName,
                                isSetup = false,
                                authApi = api,
                                manager = localPinManager,
                                rememberSession = rememberSession,
                                onUnlocked = {
                                    if(session?.account?.memberId == gatedSession.account.memberId) {
                                        localPinUnlockedMemberId = gatedSession.account.memberId
                                        if(rememberSession && !offlineRestored) vault.recordOnlineUnlock(gatedSession.account.memberId)
                                    }
                                },
                                onReauthenticated = { updated ->
                                    localPinUnlockedMemberId = null
                                    session = updated
                                    offlineRestored=false
                                    // Reauthentication is a new generation, even on the same device.
                                    vault.clear()
                                    if (rememberSession) vault.save(updated)
                                    route=if(updated.requirePasswordChange)AppRoute.CHANGE_PASSWORD.name else routeAfterAuthentication(updated)
                                }
                            )
                        }
                    }
                }
                if (verifying) {
                    androidx.activity.compose.BackHandler { }
                    Surface(Modifier.fillMaxSize().testTag("ns-checking-session")
                        .pointerInput(Unit) { awaitPointerEventScope {
                            while (true) awaitPointerEvent().changes.forEach { it.consume() }
                        } }) {
                        Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment=Alignment.CenterHorizontally,
                            verticalArrangement=Arrangement.Center) {
                            CircularProgressIndicator()
                            Text(localizedArabic("التحقق من الجلسة","Vérification de la session","Checking session","Ƴeewtagol naatgol"))
                            TextButton(onClick=::signOut){ Text(stringResource(R.string.sign_out)) }
                        }
                    }
                }
                }
            }
        }
    }
}

/** Keep business history on the same clock as agenda input, independently of the handset zone. */
internal fun businessTimestamp(millis:Long,rtl:Boolean,includeYear:Boolean=false):String {
    val local=AppointmentTime.format(millis)
    val day=local.substring(8,10)+"/"+local.substring(5,7)
    val date=if(includeYear)day+"/"+local.substring(0,4) else day
    return chronologicalLabel(date+" "+local.takeLast(5),rtl)
}

@Composable
internal fun DiscoveryExit(locale:String,generation:String,save:suspend ()->Unit,leave:()->Unit){
    var pending by remember(generation){mutableStateOf(false)}
    var failed by remember(generation){mutableStateOf(false)}
    val scope=rememberCoroutineScope()
    val activeGeneration by androidx.compose.runtime.rememberUpdatedState(generation)
    val currentLeave by androidx.compose.runtime.rememberUpdatedState(leave)
    var completed by remember(generation){mutableStateOf(false)}
    Column(Modifier.fillMaxSize()){
        if(pending)androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth().testTag("discovery-saving"))
        if(failed)Text(if(locale=="ar") "تعذّر الحفظ. تحقّق من الاتصال وحاول مجددًا." else if(locale=="en") "Could not save. Check your connection and retry." else "Enregistrement impossible. Vérifiez votre connexion puis réessayez.",
            Modifier.padding(12.dp).testTag("discovery-error").semantics{liveRegion=LiveRegionMode.Assertive},color=MaterialTheme.colorScheme.error)
        Box(Modifier.weight(1f)){
            DiscoveryScreen(locale){
                if(!pending && !completed){
                    pending=true;failed=false
                    scope.launch {
                        try {
                            val saved=kotlinx.coroutines.withTimeoutOrNull(20000L){save();true}==true
                            if(activeGeneration==generation){
                                if(saved){ currentLeave(); completed=true } else failed=true
                            }
                        } catch(e:kotlinx.coroutines.CancellationException){throw e}
                        catch(_:Exception){failed=true}
                        finally { pending=false }
                    }
                }
            }
        }
    }
}

@Composable
internal fun NaxaServicesWordmark() {
    BrandMark(Modifier.width(152.dp).height(50.dp))
}

@Composable
internal fun AccessImeBack() {
    val keyboard=androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val density=androidx.compose.ui.platform.LocalDensity.current
    val focus=androidx.compose.ui.platform.LocalFocusManager.current
    // Only handle a Back delivered to the activity while the IME still covers it.
    val view=androidx.compose.ui.platform.LocalView.current
    val shown=WindowInsets.ime.getBottom(density)>WindowInsets.navigationBars.getBottom(density) &&
        view.onCheckIsTextEditor() && view.context.getSystemService(android.view.inputmethod.InputMethodManager::class.java)?.isActive(view)==true
    androidx.activity.compose.BackHandler(enabled=shown){
        keyboard?.hide()
        focus.clearFocus()
    }
}

@Composable
private fun AccessNotice(message:String, sent:Boolean) {
    Text(message, color=if(sent) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
        style=MaterialTheme.typography.bodyMedium,
        modifier=Modifier.padding(vertical=8.dp).semantics { liveRegion=LiveRegionMode.Polite })
}

@Composable
private fun rememberDisclosure(identity:String, busy:Boolean):androidx.compose.runtime.MutableState<Boolean> {
    val revealed=remember(identity,busy){mutableStateOf(false)}
    val view=androidx.compose.ui.platform.LocalView.current
    DisposableEffect(view,revealed) {
        val observer=view.viewTreeObserver
        val listener=android.view.ViewTreeObserver.OnWindowFocusChangeListener { focused ->
            if(!focused) revealed.value=false
        }
        observer.addOnWindowFocusChangeListener(listener)
        onDispose { if(observer.isAlive) observer.removeOnWindowFocusChangeListener(listener) }
    }
    return revealed
}

@Composable
private fun RevealAction(label:String, shown:Boolean, enabled:Boolean, change:()->Unit) {
    val verb=stringResource(if(shown) R.string.hide else R.string.show)
    androidx.compose.material3.IconButton(onClick=change,enabled=enabled,
        modifier=Modifier.size(48.dp).semantics { contentDescription="$verb · $label" }){
        SecretVisibilityIcon(shown)
    }
}

@Composable
internal fun TemporaryCredential(value:String) {
    var shown by rememberDisclosure(value,false)
    val label=stringResource(R.string.provisioned_temporary_password)
    Text(label,fontWeight=FontWeight.Bold)
    val reader=androidx.compose.ui.platform.LocalContext.current.getSystemService(android.view.accessibility.AccessibilityManager::class.java)
    var readerEnabled by remember(reader){mutableStateOf(reader?.isEnabled!=false)}
    DisposableEffect(reader){
        val listener=android.view.accessibility.AccessibilityManager.AccessibilityStateChangeListener { readerEnabled=it }
        reader?.addAccessibilityStateChangeListener(listener)
        readerEnabled=reader?.isEnabled!=false
        onDispose {reader?.removeAccessibilityStateChangeListener(listener)}
    }
    Text(if(shown)value else "••••••••",fontWeight=FontWeight.Bold,
        modifier=if(!readerEnabled) Modifier else Modifier.clearAndSetSemantics { password(); contentDescription=label })
    RevealAction(label,shown,true){shown=!shown}
}

@Composable
private fun RotationField(value:String,change:(String)->Unit,tag:String,label:String,busy:Boolean) {
    var shown by rememberDisclosure(tag,busy)
    OutlinedTextField(value,change,Modifier.fillMaxWidth().testTag(tag).semantics { password() },label={Text(label)},
        readOnly=busy,singleLine=true,textStyle=chronologicalText,
        keyboardOptions=KeyboardOptions(keyboardType=if(tag=="activation-code") KeyboardType.NumberPassword else KeyboardType.Password),
        visualTransformation=if(shown) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon={RevealAction(label,shown,!busy){shown=!shown}})
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun LoginScreen(
    busy: Boolean,
    message: String?,
    locale: String,
    onLogin: (String, String, Boolean) -> Unit,
    onForgot: () -> Unit,
    onLocale: (String) -> Unit,
    lightTheme: Boolean,
    onToggleTheme: () -> Unit,
    recovering:Boolean=false,
    recoverySent:Boolean=false,
    onRecovery:(String,String)->Unit={_,_->},
    onRecoveryBack:()->Unit={},
    activate: suspend (String,String,String,String)->Unit = {_,_,_,_->error("Activation unavailable")}
) {
    val activationLabels=when(locale){
        "ar" -> listOf("تفعيل حسابي","رمز التفعيل المؤقت المكوّن من 6 أرقام","صالح لمدة 10 دقائق. اختر كلمة مرور من 8 إلى 64 حرفًا مع حرف لاتيني كبير وآخر صغير ورقم.","تعذر التفعيل. تحقق من البيانات أو اتصل بالمسؤول.","تم التفعيل. سجّل الدخول بكلمة مرورك الشخصية.")
        "en" -> listOf("Activate my account","6-digit activation code","Valid for 10 minutes. Choose 8–64 characters with uppercase, lowercase and a digit.","Activation failed. Check your details or contact your administrator.","Activated. Sign in with your personal password.")
        "ff-CM" -> listOf("Hurmin konte am","Kod aktivasyon, limooje 6","Miniji 10. Suɓo alkule 8–64, mawɗe e pamare e limgal.","Hurmitinde waawaani. Ƴeewto kabaaruuji maa.","Konte hurmii. Naatir finnde maa.")
        else -> listOf("Activer mon compte","Code d’activation à 6 chiffres","Valable 10 minutes. Choisissez 8 à 64 caractères avec majuscule, minuscule et chiffre.","Activation impossible. Vérifiez les saisies ou contactez votre responsable.","Compte activé. Connectez-vous avec votre mot de passe personnel.")
    }
    var activating by rememberSaveable { mutableStateOf(false) }
    var pending by remember { mutableStateOf(false) }
    var activated by remember { mutableStateOf(false) }
    val activationScope=rememberCoroutineScope()
    androidx.activity.compose.BackHandler(enabled=activating&&!pending){ activating=false }
    AccessImeBack()
    var identifier by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val appContext=androidx.compose.ui.platform.LocalContext.current
    val loginPreferences=remember { NaxaServicesPreferences(appContext.applicationContext) }
    val staySignedIn = rememberSaveable { mutableStateOf(loginPreferences.staySignedIn()) }
    var showPassword by rememberDisclosure("login",busy)

    val focus = LocalFocusManager.current
    val keyboard=androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    fun endEditing() { keyboard?.hide(); focus.clearFocus() }
    val ready = !busy && identifier.isNotBlank() && password.isNotBlank()
    fun submit() {
        if (ready) {
            endEditing()
            onLogin(identifier, password, staySignedIn.value)
        }
    }
    val context=androidx.compose.ui.platform.LocalContext.current
    var unavailable by remember(locale){mutableStateOf(false)}
    val mode=if(recovering)2 else if(activating)1 else 0
    Box(Modifier.fillMaxSize().testTag("access-root")) {
      BusinessPhotoBackdrop(login=true,modifier=Modifier.matchParentSize().graphicsLayer())
      Box(Modifier.matchParentSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xD9000000),Color(0x81000000)),endY=with(LocalDensity.current){220.dp.toPx()})))
      BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal+WindowInsetsSides.Top))) {
       val wideHeader=maxWidth>=340.dp
       val keyboardSpace=with(LocalDensity.current){WindowInsets.ime.getBottom(this).toDp()}
       val compact=maxHeight-keyboardSpace<300.dp || LocalDensity.current.fontScale>1.35f
       val banner=if(compact) 64.dp else (maxHeight*.255f).coerceIn(64.dp,208.dp)
       Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().height(banner)) {
            AccessHeader(locale,onLocale,lightTheme,onToggleTheme,banner>=120.dp && wideHeader && LocalDensity.current.fontScale<=1.15f)
            if(banner>=162.dp && LocalDensity.current.fontScale<=1.15f)
                Text(stringResource(R.string.login_title),modifier=Modifier.padding(horizontal=18.dp).semantics { heading() },
                    color=Color.White,style=MaterialTheme.typography.headlineSmall)
        }
        Surface(Modifier.fillMaxWidth().weight(1f),shape=androidx.compose.foundation.shape.RoundedCornerShape(topStart=24.dp,topEnd=24.dp),
            color=MaterialTheme.colorScheme.background){
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime).only(WindowInsetsSides.Bottom)),contentAlignment=Alignment.TopCenter){
        Box(Modifier.widthIn(max=560.dp).fillMaxSize()){
        LiquidAccess(mode){visible->
        if(visible==2) RecoveryScreen(busy,message,recoverySent,onRecovery,onRecoveryBack,embedded=true,initialIdentifier=identifier)
        else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=18.dp,vertical=10.dp)){
        OutlinedTextField(
            textStyle=androidx.compose.ui.text.TextStyle(textDirection=androidx.compose.ui.text.style.TextDirection.Ltr), value = identifier, onValueChange = { if(visible==1)password=""; identifier = it.cleanLogin().uppercase(Locale.ROOT); activated=false }, readOnly=busy||pending,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth().testTag("login-identifier"), label = { Text(stringResource(R.string.login_identifier)) },
            placeholder = { Text("NS-0123456789AB") }, singleLine = true
        )
        Spacer(Modifier.height(12.dp))
        if(visible==1){
            var alias by rememberSaveable { mutableStateOf("") }
            PersonalLoginField(alias,pending){alias=it}
            var code by remember { mutableStateOf("") }
            var personal by remember { mutableStateOf("") }
            var confirmation by remember { mutableStateOf("") }
            var refused by remember { mutableStateOf(false) }
            Text(activationLabels[2])
            RotationField(code,{if(it.length<=6&&it.all(Char::isDigit))code=it.map { digit->digit.digitToInt() }.joinToString("")},"activation-code",activationLabels[1],pending)
            RotationField(personal,{personal=it},"activation-personal",stringResource(R.string.new_password),pending)
            RotationField(confirmation,{confirmation=it},"activation-confirm",stringResource(R.string.confirm_password),pending)
            if(refused)AccessNotice(activationLabels[3],false)
            AccessTerms(locale)
            Button(enabled=!pending&&identifier.isNotBlank()&&code.length==6,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("activation-submit"),onClick={
                refused=personal!=confirmation || personal.length !in 8..64 || personal.toByteArray().size>72 ||
                    !personal.any { it in 'a'..'z' } || !personal.any { it in 'A'..'Z' } || !personal.any { it in '0'..'9' }
                if(!refused&&!pending){
                    pending=true
                    activationScope.launch {
                        try {
                            endEditing()
                            activate(identifier.trim(),code,personal,alias)
                            if(alias.isNotBlank())identifier=alias.trim()
                            password="";activated=true
                            activating=false
                        } catch(e:kotlinx.coroutines.CancellationException){throw e}
                        catch(_:Exception){refused=true}
                        finally {pending=false}
                    }
                }
            }) {Text(activationLabels[0])}
            TextButton(enabled=!pending,onClick={endEditing();activating=false},modifier=Modifier.heightIn(min=48.dp).testTag("activation-back")){Text(stringResource(R.string.back_to_login))}
        } else {
        if(activated)AccessNotice(activationLabels[4],true)
        OutlinedTextField(
            value = password, onValueChange = { password = it; activated=false }, readOnly=busy,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            modifier = Modifier.fillMaxWidth().testTag("login-password").semantics { password() }, label = { Text(stringResource(R.string.password)) },
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = { RevealAction(stringResource(R.string.password),showPassword,!busy){showPassword=!showPassword} },
            singleLine = true
        )
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val stack=maxWidth<292.dp || androidx.compose.ui.platform.LocalDensity.current.fontScale>1.35f
            val rememberControl:@Composable (Modifier)->Unit={m->
                val checked=staySignedIn.value
                Row(m.heightIn(min=48.dp).toggleable(value=checked,enabled=!busy,role=Role.Checkbox,
                        onValueChange={ requested -> staySignedIn.value=requested; loginPreferences.saveStaySignedIn(requested) }).testTag("access-stay"),
                    verticalAlignment=Alignment.CenterVertically) {
                    val indicatorScale by androidx.compose.animation.core.animateFloatAsState(if(checked)1.1f else 1f,
                        androidx.compose.animation.core.tween(150),label="stay")
                    Checkbox(checked=checked,onCheckedChange=null,enabled=!busy,
                        modifier=Modifier.padding(horizontal=5.dp).graphicsLayer { scaleX=indicatorScale;scaleY=indicatorScale })
                    Text(stringResource(R.string.remember_me),style=MaterialTheme.typography.bodySmall)
                }
            }
            val recover:@Composable (Modifier)->Unit={m->
                TextButton(onClick={endEditing();showPassword=false;onForgot()},enabled=!busy,modifier=m.heightIn(min=48.dp).testTag("access-recover"),contentPadding=PaddingValues(4.dp)){
                    Text(stringResource(R.string.forgot_password),style=MaterialTheme.typography.labelLarge)
                }
            }
            if(stack) Column { rememberControl(Modifier.fillMaxWidth());recover(Modifier.fillMaxWidth()) }
            else Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                rememberControl(Modifier.weight(1.35f));recover(Modifier.weight(1f))
            }
        }
        if (!message.isNullOrBlank()) {
            AccessNotice(message,false)
        }
        AccessTerms(locale)
        Button(
            onClick = { submit() }, enabled = ready, shape=MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().heightIn(min=54.dp).testTag("login-submit")
        ) {
            androidx.compose.animation.Crossfade(targetState=busy,label="sign-in",animationSpec=androidx.compose.animation.core.tween(160)){waiting->
                if(waiting) CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                else Text(stringResource(R.string.sign_in))
            }
        }
        }
        val firstTime=when(locale){
            "ar"->"أول تسجيل دخول؟"
            "en"->"First sign-in?"
            "ff-CM"->"Naatgol aranol?"
            else->"Première connexion ?"
        }
        val rowLinks=visible==0 && LocalDensity.current.fontScale<=1.25f &&
            LocalConfiguration.current.screenWidthDp>=340
        androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth(),maxItemsInEachRow=if(rowLinks)2 else 1){
        if(visible==0) TextButton(enabled=!busy,onClick={endEditing();showPassword=false;activated=false;activating=true},
            contentPadding=PaddingValues(horizontal=3.dp),
            modifier=Modifier.weight(1f).heightIn(min=48.dp).testTag("activation-open")){Text(firstTime)}
        TextButton(enabled=!busy&&!pending,contentPadding=PaddingValues(horizontal=3.dp),
            modifier=Modifier.weight(1f).heightIn(min=48.dp).testTag("access-account"),
            onClick={
                val url=servicesAccountUri(locale)
                unavailable=runCatching{
                    context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,url).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                }.isFailure
            }){
            Text(stringResource(R.string.need_services_account),textDecoration=androidx.compose.ui.text.style.TextDecoration.Underline)
        }
        }
        if(unavailable)AccessNotice(stringResource(R.string.services_whatsapp_error),false)
        }
        }
        }
        }
        }
       }
      }
      LocalServicesStart.current?.let { ticket ->
          if (mode!=0 || LocalConfiguration.current.orientation==Configuration.ORIENTATION_LANDSCAPE) {
              SideEffect { ticket.finish() }
          } else {
              FamilyLaunch(ticket,!lightTheme,Modifier.matchParentSize())
          }
      }
    }
}

internal fun servicesAccountUri(locale:String):android.net.Uri =
    android.net.Uri.parse("https://wa.me/237681972237").buildUpon()
        .appendQueryParameter("text",servicesAccountDraft(locale)).build()

internal fun servicesAccountDraft(locale:String)=when(locale){
    "ar"->"مرحبًا NAXA، أودّ فتح حساب NAXA Services لنشاطي. ما الخطوات المطلوبة؟"
    "en"->"Hello NAXA, I would like a NAXA Services account for my business. How can I get started?"
    "ff-CM"->"Jam tan NAXA. Miɗo yiɗi udditde konte NAXA Services ngam gollirde am. Hol no mi waɗata?"
    else->"Bonjour NAXA, je souhaite ouvrir un compte NAXA Services pour mon activité. Quelle est la marche à suivre ?"
}

@Composable
internal fun RecoveryScreen(
    busy: Boolean,
    message: String?,
    sent: Boolean,
    onSubmit: (String, String) -> Unit,
    onBack: () -> Unit,
    embedded:Boolean=false,
    initialIdentifier:String=""
) {
    var identifier by rememberSaveable { mutableStateOf(initialIdentifier) }
    var note by remember { mutableStateOf("") }
    val keyboard=androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    androidx.activity.compose.BackHandler(enabled=!busy){onBack()}
    AccessImeBack()
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        // The action leaving the form must stay reachable when text and the IME reduce its viewport.
        Column(Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState())) {
            if(!embedded){
                AccessibilityControl()
                Spacer(Modifier.height(12.dp))
            }
            Text(stringResource(R.string.recovery_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.recovery_explainer), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(22.dp))
            OutlinedTextField(identifier, { identifier = it.cleanLogin().uppercase(Locale.ROOT) }, Modifier.fillMaxWidth(), textStyle=androidx.compose.ui.text.TextStyle(textDirection=androidx.compose.ui.text.style.TextDirection.Ltr), label = { Text(stringResource(R.string.login_identifier)) }, singleLine = true)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.recovery_note)) }, minLines = 3)
            if (!message.isNullOrBlank()) AccessNotice(message, sent)
            Spacer(Modifier.height(16.dp))
            Button(onClick = { keyboard?.hide(); focus.clearFocus(); onSubmit(identifier, note) }, enabled = !busy && identifier.isNotBlank(), modifier = Modifier.fillMaxWidth().heightIn(min=52.dp)) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                else Text(stringResource(R.string.send_recovery))
            }
        }
        TextButton(
            onClick = {
                focus.clearFocus()
                onBack()
            }, enabled = !busy,
            modifier = Modifier.align(Alignment.CenterHorizontally).testTag("recovery-back-to-login")
        ) { Text(stringResource(R.string.back_to_login)) }
    }
}

@Composable
private fun PersonalLoginField(alias:String,busy:Boolean,update:(String)->Unit){
    val title=when(LocalConfiguration.current.locales[0].language){
        "ar"->"اسم دخول شخصي اختياري من 3 إلى 48 حرفًا"
        "en"->"Optional personal login, 3–48 characters"
        "ff"->"Innde naatirnde, alkule 3–48"
        else->"Identifiant personnel facultatif, 3 à 48 caractères"
    }
    OutlinedTextField(alias,{if(it.length<=128)update(it.cleanLogin())},Modifier.fillMaxWidth().testTag("personal-login"),textStyle=androidx.compose.ui.text.TextStyle(textDirection=androidx.compose.ui.text.style.TextDirection.Ltr), readOnly=busy,
        singleLine=true,label={Text(title)},placeholder={Text("amina.douala")})
}

@Composable
internal fun ChangePasswordScreen(busy:Boolean,message:String?,onSubmit:(String,String)->Unit){
    ChangePasswordScreen(busy,message){a,b,_->onSubmit(a,b)}
}

@Composable
internal fun ChangePasswordScreen(
    busy: Boolean,
    message: String?,
    onSubmit: (String, String, String) -> Unit
) {
    var alias by rememberSaveable { mutableStateOf("") }
    AccessImeBack()
    val focus=androidx.compose.ui.platform.LocalFocusManager.current
    val keyboard=androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.Center) {
        AccessibilityControl()
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.change_password_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.change_password_explainer), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(18.dp))
        PersonalLoginField(alias,busy){alias=it}
        RotationField(current,{current=it},"ns-password-current",stringResource(R.string.current_password),busy)
        Spacer(Modifier.height(10.dp))
        RotationField(next,{next=it},"ns-password-new",stringResource(R.string.new_password),busy)
        Spacer(Modifier.height(10.dp))
        RotationField(confirm,{confirm=it},"ns-password-confirm",stringResource(R.string.confirm_password),busy)
        if (!message.isNullOrBlank()) AccessNotice(message,false)
        Spacer(Modifier.height(14.dp))
        AccessTerms(LocalConfiguration.current.locales[0].toLanguageTag())
        Button(
            onClick = { keyboard?.hide();focus.clearFocus();onSubmit(current, next,alias) },
            enabled = !busy && current.isNotBlank() && next != current && next == confirm &&
                next.codePointCount(0, next.length) in 8..64 && next.toByteArray(Charsets.UTF_8).size <= 72 &&
                next.any { it in 'a'..'z' } && next.any { it in 'A'..'Z' } && next.any { it in '0'..'9' },
            modifier = Modifier.fillMaxWidth().heightIn(min=52.dp).testTag("ns-password-submit")
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
            else Text(stringResource(R.string.save_password))
        }
    }
}

private data class ModuleSpec(val route: AppRoute, val title: Int, val description: Int, val actions: List<Int>)

private val modules = listOf(
    ModuleSpec(AppRoute.AGENDA, R.string.module_agenda, R.string.agenda_desc, listOf(R.string.action_new_appointment, R.string.action_waitlist, R.string.action_absences)),
    ModuleSpec(AppRoute.PRESSING, R.string.module_pressing, R.string.pressing_desc, listOf(R.string.action_new_ticket, R.string.action_status, R.string.action_ready_pickup)),
    ModuleSpec(AppRoute.WORK_ORDERS, R.string.module_work_orders, R.string.work_orders_desc, listOf(R.string.action_create_work_order, R.string.action_quote, R.string.action_track_work)),
    ModuleSpec(AppRoute.CASH, R.string.module_cash, R.string.cash_desc, listOf(R.string.action_new_sale, R.string.action_open_cash, R.string.action_close_cash, R.string.action_expense)),
    ModuleSpec(AppRoute.SERVICES, R.string.module_services, R.string.services_desc, listOf(R.string.action_add_service, R.string.action_price_lists, R.string.action_packages)),
    ModuleSpec(AppRoute.CUSTOMERS, R.string.module_customers, R.string.customers_desc, listOf(R.string.action_new_customer, R.string.action_history, R.string.action_loyalty)),
    ModuleSpec(AppRoute.CUSTOMER_PROMOTIONS, R.string.module_customer_promotions, R.string.customer_promotions_desc, listOf(R.string.action_referral_campaign, R.string.action_share_customer_code, R.string.action_wheel_setup)),
    ModuleSpec(AppRoute.TEAM, R.string.module_team, R.string.team_desc, listOf(R.string.action_add_member, R.string.action_assign)),
    ModuleSpec(AppRoute.TEAM_PERFORMANCE, R.string.module_team_performance, R.string.team_performance_desc, listOf(R.string.action_clock_in, R.string.action_clock_out, R.string.action_commissions, R.string.action_advances)),
    ModuleSpec(AppRoute.STOCK, R.string.module_stock, R.string.stock_desc, listOf(R.string.action_inventory, R.string.action_consumption, R.string.action_low_stock)),
    ModuleSpec(AppRoute.PURCHASES, R.string.module_purchases, R.string.purchases_desc, listOf(R.string.action_add_supplier, R.string.action_purchase_order, R.string.action_receiving)),
    ModuleSpec(AppRoute.BILLING, R.string.module_billing, R.string.billing_desc, listOf(R.string.action_quote, R.string.action_invoice, R.string.action_credit_note, R.string.action_refund)),
    ModuleSpec(AppRoute.SUBSCRIPTIONS, R.string.module_subscriptions, R.string.subscriptions_desc, listOf(R.string.action_choose_plan, R.string.action_payment, R.string.action_entitlements)),
    ModuleSpec(AppRoute.OBJECTIVES, R.string.module_objectives, R.string.objectives_desc, listOf(R.string.action_daily_objective, R.string.action_team_target, R.string.action_compare)),
    ModuleSpec(AppRoute.TAXES, R.string.module_taxes, R.string.taxes_desc, listOf(R.string.action_tax_settings, R.string.action_tax_estimate, R.string.action_tax_deadlines)),
    ModuleSpec(AppRoute.AI_INSIGHTS, R.string.module_ai_insights, R.string.ai_insights_desc, listOf(R.string.action_sales_analysis, R.string.action_margin_analysis, R.string.action_forecast)),
    ModuleSpec(AppRoute.REPORTS, R.string.module_reports, R.string.reports_desc, listOf(R.string.action_daily_report, R.string.action_cash_report, R.string.action_export)),
    ModuleSpec(AppRoute.ORGANIZATION, R.string.module_organization, R.string.organization_desc, listOf(R.string.action_business_profile, R.string.action_subscription, R.string.action_permissions)),
    ModuleSpec(AppRoute.NETWORK, R.string.module_network, R.string.network_desc, listOf(R.string.action_site_overview, R.string.action_consolidation, R.string.action_transfer)),
    ModuleSpec(AppRoute.SITES, R.string.module_sites, R.string.sites_desc, listOf(R.string.action_add_site, R.string.action_site_settings, R.string.action_site_team)),
    ModuleSpec(AppRoute.WORKSTATIONS, R.string.module_workstations, R.string.workstations_desc, listOf(R.string.action_add_workstation, R.string.action_assign_staff, R.string.action_workstation_schedule)),
    ModuleSpec(AppRoute.SECURITY, R.string.module_security, R.string.security_desc, listOf(R.string.action_devices, R.string.action_recovery_queue, R.string.action_access_log)),
    ModuleSpec(AppRoute.LIVECHAT, R.string.module_livechat, R.string.livechat_desc, listOf(R.string.action_faq, R.string.action_contact_support, R.string.action_call_support)),
    ModuleSpec(AppRoute.APPEARANCE, R.string.module_appearance, R.string.appearance_desc, listOf(R.string.action_language, R.string.action_theme, R.string.action_night_schedule)),
    ModuleSpec(AppRoute.PROFILE, R.string.module_profile, R.string.profile_desc, listOf(R.string.action_personal_information, R.string.action_history, R.string.action_sign_out)),
    ModuleSpec(AppRoute.SETTINGS, R.string.module_settings, R.string.settings_desc, listOf(R.string.action_language, R.string.action_theme, R.string.action_offline)),
    ModuleSpec(AppRoute.HELP, R.string.module_help, R.string.help_desc, listOf(R.string.action_faq, R.string.action_contact_support, R.string.action_briefings))
)

private val commonRoutes = setOf(AppRoute.LOCAL_ACCOUNT, AppRoute.LOCAL_SITES,
    AppRoute.DASHBOARD, AppRoute.MENU, AppRoute.PROFILE, AppRoute.APPEARANCE,
    AppRoute.NOTIFICATIONS, AppRoute.LIVECHAT, AppRoute.HELP, AppRoute.SETTINGS
)

private fun activityVisibleRoutes(activity: String?): Set<AppRoute> {
    val shared = commonRoutes + setOf(
        AppRoute.SECURITY, AppRoute.CASH, AppRoute.CUSTOMERS, AppRoute.CUSTOMER_PROMOTIONS, AppRoute.STOCK, AppRoute.PURCHASES,
        AppRoute.BILLING, AppRoute.SUBSCRIPTIONS, AppRoute.OBJECTIVES, AppRoute.CHARGES,
        AppRoute.TAXES, AppRoute.AI_INSIGHTS, AppRoute.REPORTS, AppRoute.TEAM, AppRoute.TEAM_PERFORMANCE,
        AppRoute.ORGANIZATION, AppRoute.NETWORK, AppRoute.SITES, AppRoute.WORKSTATIONS
    )
    return when (activity) {
        // Pressing keeps its itemized deposit/ticket state machine.
        "pressing" -> shared + setOf(AppRoute.PRESSING, AppRoute.AGENDA, AppRoute.SERVICES)
        // Hair and beauty require both appointment booking and a service dossier lifecycle.
        "coiffure", "beaute" -> shared + setOf(AppRoute.WORK_ORDERS, AppRoute.AGENDA, AppRoute.SERVICES)
        // Perfume retail uses catalog, inventory, purchasing and cash; WORK_ORDERS is
        // reserved for customer reservations/special orders, never ordinary checkout.
        "parfumerie" -> shared + setOf(AppRoute.WORK_ORDERS, AppRoute.SERVICES)
        "couture", "reparation", "menuiserie", "garage", "nettoyage", "domicile", "impression", "photo_evenementiel" ->
            shared + setOf(AppRoute.WORK_ORDERS, AppRoute.AGENDA, AppRoute.SERVICES)
        else -> shared + setOf(AppRoute.PRESSING, AppRoute.AGENDA, AppRoute.SERVICES, AppRoute.WORK_ORDERS)
    }
}

private fun canAccessRoute(route: AppRoute, roleCode: String): Boolean {
    // Recurring charges may record payments; preserve the existing promoter-only profile action.
    if (route == AppRoute.CHARGES) return roleCode == "promoter"
    if (route in setOf(AppRoute.CUSTOMER_PROMOTIONS, AppRoute.SUBSCRIPTIONS) && roleCode != "promoter") return false
    val common = commonRoutes + setOf(AppRoute.DASHBOARD, AppRoute.MENU)
    val allowed = when (roleCode) {
        "promoter", "network_manager" -> AppRoute.values().toSet()
        "site_manager" -> common + setOf(
            AppRoute.SECURITY, AppRoute.AGENDA, AppRoute.PRESSING, AppRoute.WORK_ORDERS,
            AppRoute.CASH, AppRoute.SERVICES, AppRoute.CUSTOMERS, AppRoute.TEAM,
            AppRoute.TEAM_PERFORMANCE, AppRoute.STOCK, AppRoute.PURCHASES,
            AppRoute.BILLING, AppRoute.OBJECTIVES, AppRoute.TAXES, AppRoute.AI_INSIGHTS,
            AppRoute.REPORTS, AppRoute.WORKSTATIONS
        )
        "cashier" -> common + setOf(AppRoute.CASH, AppRoute.CUSTOMERS, AppRoute.BILLING, AppRoute.REPORTS)
        "receptionist" -> common + setOf(AppRoute.AGENDA, AppRoute.CUSTOMERS, AppRoute.PRESSING, AppRoute.WORK_ORDERS)
        "hair_stylist" -> common + setOf(AppRoute.AGENDA, AppRoute.SERVICES, AppRoute.CUSTOMERS)
        "pressing_operator" -> common + setOf(AppRoute.PRESSING, AppRoute.CUSTOMERS)
        "stock_manager" -> common + setOf(AppRoute.STOCK, AppRoute.PURCHASES)
        "accountant" -> common + setOf(AppRoute.REPORTS, AppRoute.BILLING, AppRoute.TAXES, AppRoute.OBJECTIVES, AppRoute.AI_INSIGHTS, AppRoute.TEAM_PERFORMANCE)
        "workstation_manager" -> common
        else -> common
    }
    return route in allowed
}

internal fun canAccessConfiguredRoute(route: AppRoute, roleCode: String, activityProfile: String?): Boolean =
    route in activityVisibleRoutes(activityProfile) && canAccessRoute(route, roleCode)

private fun visibleModuleSpecs(roleCode: String, activityProfile: String?): List<ModuleSpec> =
    modules.filter { canAccessConfiguredRoute(it.route, roleCode, activityProfile) }

@Composable
private fun AccessDeniedContent(modifier: Modifier, onBack: () -> Unit) {
    Column(
        modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(localizedArabic("دخول غير مصرح به","Accès non autorisé","Access denied","Naatugol salaama"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(localizedArabic("هذه الوحدة غير متاحة لدور الحساب.","Ce module n’est pas disponible pour le rôle associé à ce compte.","This module is not available for your account role.","Golle ɗee heɓotaake e yamiroore konte maa."), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onBack) { Text(localizedArabic("العودة للرئيسية","Retour à l’accueil","Back to home","Rutto to jaɓɓorgo")) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ErpScreen(
    offlineLocal: Boolean,
    route: AppRoute,
    authApi: AuthApi,
    activeSession: AuthSession,
    localRepository: NaxaServicesLocalRepository,
    accountName: String,
    roleCode: String,
    lightTheme: Boolean,
    onTheme: () -> Unit,
    onNavigate: (AppRoute) -> Unit,
    onLogout: () -> Unit,
    message: String?,
    onDismissMessage: () -> Unit,
    preferences: NaxaServicesPreferences,
    locale: String,
    onAppearanceChanged: (Boolean) -> Unit,
    onLocale: (String) -> Unit,
    activityProfile: String?,
    onSessionUpdated: (AuthSession) -> Unit,
    tourActive: Boolean,
    tourStep: Int,
    onTourNext: () -> Unit,
    onTourSkip: suspend () -> Unit
) {
    val reminderContext = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(activeSession.account.organizationId,offlineLocal) {
        if(offlineLocal)return@LaunchedEffect
        val request = androidx.work.PeriodicWorkRequestBuilder<RecurringChargeReminderWorker>(
            24, java.util.concurrent.TimeUnit.HOURS
        ).setInputData(
            androidx.work.workDataOf(
                RecurringChargeReminderWorker.KEY_ORGANIZATION_ID to activeSession.account.organizationId
            )
        ).build()
        androidx.work.WorkManager.getInstance(reminderContext).enqueueUniquePeriodicWork(
            "naxa-services-charge-reminders-" + activeSession.account.organizationId,
            androidx.work.ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
    val allowed = AppRoute.values().filter {
        canAccessConfiguredRoute(it,roleCode,activityProfile) &&
            (if(offlineLocal) it in offlineLocalRoutes else it !in setOf(AppRoute.LOCAL_ACCOUNT, AppRoute.LOCAL_SITES))
    }.toSet()
    val tabs = workspaceTabs(allowed)
    val identity = listOf(activeSession.account.organizationId,activeSession.account.memberId,
        activeSession.account.activeSiteIds.sorted(),roleCode,activityProfile,offlineLocal).toString()
    androidx.compose.runtime.key(identity) {
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val drawerButton = remember { FocusRequester() }
    var returnDrawerFocus by remember { mutableStateOf(false) }
    LaunchedEffect(drawer.currentValue) {
        if (drawer.isOpen) returnDrawerFocus = true
        else if (returnDrawerFocus) {
            returnDrawerFocus = false
            drawerButton.requestFocus()
        }
    }
    val scope = rememberCoroutineScope()
    val state = rememberSaveableStateHolder()
    var stacks by rememberSaveable { mutableStateOf(tabs.map { it.name }.toTypedArray()) }
    var index by rememberSaveable { mutableIntStateOf(tabs.indexOf(route).coerceAtLeast(0)) }
    fun stack() = stacks[index].split('/').map { AppRoute.valueOf(it) }
    fun replaceStack(entries: List<AppRoute>) {
        stacks = stacks.copyOf().also { copy -> copy[index]=entries.joinToString("/") { it.name } }
    }
    fun switchTab(target: AppRoute) {
        val targetIndex=tabs.indexOf(target)
        if(targetIndex<0) return
        if(index==targetIndex) return
        index=targetIndex
        onNavigate(stack().last())
    }
    fun openRoute(target: AppRoute) {
        if(target !in allowed || target==route) return
        if(target in tabs) {
            index=tabs.indexOf(target)
            replaceStack(listOf(target))
        } else {
            val current=stack()
            replaceStack(if(target in current) current.take(current.indexOf(target)+1) else current+target)
        }
        onNavigate(target)
    }
    LaunchedEffect(route) {
        if(route in allowed && route != stack().last()) {
            if(route in tabs) { index=tabs.indexOf(route); replaceStack(listOf(route)) }
            else replaceStack(listOf(tabs[index],route))
        }
    }
    var backFraction by remember { mutableFloatStateOf(0f) }
    val previous = stack().dropLast(1).lastOrNull() ?: AppRoute.valueOf(stacks[0].substringAfterLast('/'))
    val liveRoute = androidx.compose.runtime.rememberUpdatedState(route)
    fun popWorkspace() {
        if(previous !in allowed || route!=liveRoute.value) return
        if(stack().size>1) replaceStack(stack().dropLast(1)) else index=0
        onNavigate(previous)
    }
    androidx.activity.compose.PredictiveBackHandler(enabled= !drawer.isOpen && ((stack().size>1 && !nativeStack) || (stack().size==1 && index!=0))) { events ->
        val origin = liveRoute.value
        try {
            events.collect { backFraction=it.progress.coerceIn(0f,1f) }
            if (origin==liveRoute.value && previous in allowed) {
                popWorkspace()
            }
        } finally { backFraction=0f }
    }
    val headerReveal = remember(route) { WorkspaceHeaderReveal() }
    var headerMenu by remember(route) { mutableStateOf(false) }
    val actionsAnchor = remember(route) { FocusRequester() }
    var restoreActionsFocus by remember(route) { mutableStateOf(false) }
    // The popup owns window focus through its exit animation. Wait for both
    // its disposal and the host window, even if Back was delivered by Android.
    var menuAttached by remember(route) { mutableStateOf(false) }
    val hostFocused = androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(headerMenu, restoreActionsFocus, menuAttached, hostFocused) {
        if (!headerMenu && restoreActionsFocus && !menuAttached && hostFocused) {
            actionsAnchor.requestFocus()
            restoreActionsFocus=false
        }
    }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    ModalNavigationDrawer(drawerState=drawer,gesturesEnabled=drawer.isOpen,drawerContent={
        ModalDrawerSheet(drawerState=drawer) {
            Text(accountName,style=MaterialTheme.typography.headlineSmall,modifier=Modifier.padding(start=20.dp,top=18.dp,end=20.dp))
            Text(workspaceRole(roleCode,locale=="en",locale=="ar"),color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(horizontal=20.dp))
            val assigned=activeSession.account.activeSites.filter { it.id in activeSession.account.activeSiteIds }
            Text(assigned.joinToString(" · ") { it.name },modifier=Modifier.padding(20.dp),maxLines=2,overflow=TextOverflow.Ellipsis)
            HorizontalDivider()
            LazyColumn {
                items(visibleModuleSpecs(roleCode,activityProfile).filter { it.route in allowed }) { spec ->
                    NavigationDrawerItem(label={Text(stringResource(spec.title))},selected=route==spec.route,
                        onClick={ scope.launch { drawer.close(); openRoute(spec.route) } })
                }
            }
        }
    }) {
    Scaffold(
        modifier = if(route==AppRoute.DASHBOARD) Modifier.nestedScroll(headerReveal) else Modifier,
        topBar = {
            TopAppBar(
                modifier = Modifier.onSizeChanged { headerReveal.setHeight(it.height.toFloat()) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.94f)
                ),
                navigationIcon = {
                    val label = localizedArabic("فتح القائمة","Ouvrir le menu", "Open menu", "Uddit dosol")
                    IconButton(
                        onClick = { scope.launch { drawer.open() } },
                        modifier = Modifier.focusRequester(drawerButton).testTag("ns-header-drawer").size(48.dp).semantics { contentDescription = label }
                    ) {
                        WorkspaceHeaderGlyph(drawer = true)
                    }
                },
                title = { Column {
                    Text(activeSession.account.organizationName.ifBlank { "NAXA SERVICES" }, modifier=Modifier.testTag("ns-active-organization"),
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if(offlineLocal) localizedArabic("دون اتصال","Hors connexion","Offline","Ala jokkol") else accountName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                } },
                actions = {
                    Box {
                        val label = localizedArabic("إجراءات الشاشة","Actions de l’écran", "Screen actions", "Golle hello")
                        IconButton(
                            onClick = { restoreActionsFocus = false; headerMenu = true },
                            modifier = Modifier.focusRequester(actionsAnchor).focusProperties { canFocus = true }.testTag("ns-header-actions").size(48.dp).semantics { contentDescription = label }
                        ) {
                            WorkspaceHeaderGlyph(drawer = false)
                        }
                        // Popup owns a separate Android view. Carry the activity's app locale across it.
                        val menuConfig=androidx.compose.ui.platform.LocalConfiguration.current
                        val menuContext=androidx.compose.ui.platform.LocalContext.current
                        DropdownMenu(expanded = headerMenu, onDismissRequest = { restoreActionsFocus = true; headerMenu = false }) {
                          androidx.compose.runtime.DisposableEffect(route) {
                              menuAttached = true
                              onDispose { menuAttached = false }
                          }
                          androidx.compose.runtime.CompositionLocalProvider(
                            androidx.compose.ui.platform.LocalConfiguration provides menuConfig,
                            androidx.compose.ui.platform.LocalContext provides menuContext,
                            LocalLayoutDirection provides layoutDirection,
                            LocalDensity provides density
                          ) {
                            workspaceHeaderDestinations(route, allowed).forEach { target ->
                                val title = when (target) {
                                    AppRoute.NOTIFICATIONS -> localizedArabic("التنبيهات","Alertes", "Alerts", "Tintine")
                                    AppRoute.PROFILE -> localizedArabic("الملف الشخصي","Profil", "Profile", "Humpito am")
                                    else -> modules.firstOrNull { it.route == target }?.let { stringResource(it.title) }
                                        ?: tabTitle(target, locale == "en",locale=="ar")
                                }
                                DropdownMenuItem(
                                    text = { Text(title) },
                                    onClick = { headerMenu = false; openRoute(target) },
                                    modifier = Modifier.testTag("ns-header-action-${target.name}")
                                )
                            }
                            if (AppRoute.SETTINGS in allowed && route != AppRoute.SETTINGS) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.module_settings)) },
                                    onClick = { headerMenu=false; openRoute(AppRoute.SETTINGS) },
                                    modifier = Modifier.testTag("ns-settings"))
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.sign_out)) },
                                onClick = { headerMenu=false; onLogout() },
                                modifier = Modifier.testTag("ns-sign-out"))
                            DropdownMenuItem(
                                text = { Text(if (lightTheme) stringResource(R.string.dark_mode) else stringResource(R.string.light_mode)) },
                                onClick = { headerMenu = false; onTheme() },
                                modifier = Modifier.testTag("ns-header-theme")
                            )
                            AccessibilityControl(menu=true)
                          }
                        }
                    }
                }
            )
        },
        bottomBar = { WorkspaceBar(tabs,tabs[index],locale=="en",::switchTab) },
        snackbarHost = {
            if (!message.isNullOrBlank()) {
                TextButton(onClick = onDismissMessage, modifier = Modifier.fillMaxWidth()) { Text(message,Modifier.semantics { liveRegion=LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.secondary) }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { scaffoldPadding ->
        // Only the photographic home view extends under the toolbar. Interactive
        // lists must keep the first visible control out of the pinned header.
        val padding = PaddingValues(
            start = scaffoldPadding.calculateStartPadding(layoutDirection),
            top = if(route==AppRoute.DASHBOARD) (scaffoldPadding.calculateTopPadding() - with(density) { headerReveal.offsetPx.toDp() }).coerceAtLeast(0.dp) else scaffoldPadding.calculateTopPadding(),
            end = scaffoldPadding.calculateEndPadding(layoutDirection),
            bottom = scaffoldPadding.calculateBottomPadding()
        )
        if(backFraction>0f && previous in allowed) {
            val spec=modules.firstOrNull { it.route==previous }
            Text(if(spec!=null) stringResource(spec.title) else tabTitle(previous,locale=="en",locale=="ar"),
                modifier=Modifier.padding(padding).padding(12.dp),color=MaterialTheme.colorScheme.secondary)
        }
        WorkspaceDisplay(if(stack().last()==route) stack() else listOf(route),Modifier.graphicsLayer {
            translationY=backFraction*56.dp.toPx()
            scaleX=1f-backFraction*.045f
            scaleY=1f-backFraction*.045f
        },::popWorkspace) { destination ->
        state.SaveableStateProvider(destination.name) {
        val route = destination
        val currentSpec = modules.firstOrNull { it.route == route }
        if(route !in allowed) {
            AccessDeniedContent(Modifier.padding(padding)) { openRoute(AppRoute.DASHBOARD) }
        } else if(route==AppRoute.LOCAL_ACCOUNT || route==AppRoute.LOCAL_SITES) {
            LazyColumn(Modifier.padding(padding).padding(20.dp), verticalArrangement=Arrangement.spacedBy(16.dp)) {
                item { Text(tabTitle(route,locale=="en",locale=="ar"),style=MaterialTheme.typography.headlineMedium) }
                if(route==AppRoute.LOCAL_ACCOUNT) {
                    item { Text(accountName); Text(activeSession.account.organizationName) }
                    item { TextButton(onClick=onLogout) { Text(stringResource(R.string.sign_out)) } }
                } else {
                    val ids=activeSession.account.activeSiteIds
                    if(ids.isEmpty()) item { Text(localizedArabic("لم يُعيّن موقع","Aucun site affecté","No assigned site","Alaa nokkuure yamiraande")) }
                    items(ids.toList()) { id ->
                        Text(activeSession.account.activeSites.firstOrNull { it.id==id }?.name ?: id)
                    }
                }
            }
        } else if (!canAccessConfiguredRoute(route, roleCode, activityProfile) || (offlineLocal && route !in offlineLocalRoutes)) {
            AccessDeniedContent(Modifier.padding(padding)) { openRoute(AppRoute.DASHBOARD) }
        } else if (route == AppRoute.DASHBOARD) {
            DashboardContent(Modifier.padding(padding), accountName, roleCode, locale, activityProfile, localRepository, activeSession, ::openRoute, onLogout, tourActive, tourStep, onTourNext, onTourSkip,offlineLocal)
        } else if (route == AppRoute.MENU) {
            ModuleMenu(Modifier.padding(padding), roleCode, activityProfile, ::openRoute, onLogout,offlineLocal)
        } else if (route == AppRoute.PRESSING) {
            PressingLocalContent(Modifier.padding(padding), localRepository, activeSession)
        } else if (route == AppRoute.AGENDA) {
            AgendaLocalContent(Modifier.padding(padding), localRepository, activeSession)
        } else if (route == AppRoute.CASH) {
            CashLocalContent(Modifier.padding(padding), localRepository, activeSession)
        } else if (route == AppRoute.TEAM) {
            TeamManagementContent(Modifier.padding(padding), authApi, activeSession)
        } else if (route == AppRoute.SECURITY) {
            AccessManagementContent(Modifier.padding(padding), authApi, activeSession)
        } else if (route == AppRoute.SERVICES) {
            ServicesCatalogContent(Modifier.padding(padding), localRepository, activeSession)
        } else if (route == AppRoute.CUSTOMERS) {
            CustomersContent(Modifier.padding(padding), localRepository, activeSession)
        } else if (route == AppRoute.CUSTOMER_PROMOTIONS) {
            CustomerPromotionsContent(Modifier.padding(padding), localRepository, activeSession, authApi) { openRoute(AppRoute.PROFILE) }
        } else if (route == AppRoute.NOTIFICATIONS) {
            NotificationInboxContent(Modifier.padding(padding), activeSession, authApi) { openRoute(AppRoute.PROFILE) }
        } else if (route == AppRoute.STOCK) {
            StockContent(Modifier.padding(padding), localRepository, activeSession)
        } else if (route == AppRoute.REPORTS) {
            ReportsContent(Modifier.padding(padding), localRepository, activeSession)
        } else if (route == AppRoute.ORGANIZATION || route == AppRoute.NETWORK || route == AppRoute.SITES || route == AppRoute.WORKSTATIONS) {
            OrganizationWorkspaceContent(Modifier.padding(padding), route, localRepository, authApi, activeSession, onSessionUpdated)
        } else if (route == AppRoute.HELP) {
            SupportContent(Modifier.padding(padding), localRepository, activeSession)
        } else if (route == AppRoute.LIVECHAT) {
            LivechatContent(Modifier.padding(padding), localRepository, activeSession)
        } else if (route == AppRoute.PROFILE) {
            ProfileContent(Modifier.padding(padding), activeSession, authApi, activityProfile, localRepository, preferences, ::openRoute, onLogout)
        } else if (route == AppRoute.APPEARANCE) {
            Box(Modifier.padding(padding)) { AppearanceSettingsContent(locale, preferences, onChanged = onAppearanceChanged, onLocale = onLocale) }
        } else if (route == AppRoute.BILLING) {
            BillingContent(Modifier.padding(padding), localRepository, activeSession)
        } else if (route == AppRoute.SUBSCRIPTIONS) {
            SubscriptionsContent(Modifier.padding(padding), authApi, activeSession)
        } else if (route == AppRoute.PURCHASES) {
            PurchasesContent(Modifier.padding(padding), localRepository, activeSession)
        } else if (route == AppRoute.TAXES) {
            TaxesContent(Modifier.padding(padding), localRepository, activeSession)
        } else if (route == AppRoute.CHARGES) {
            RecurringChargesContent(Modifier.padding(padding), localRepository, activeSession)
        } else if (route == AppRoute.OBJECTIVES) {
            ObjectivesContent(Modifier.padding(padding), localRepository, activeSession)
        } else if (route == AppRoute.TEAM_PERFORMANCE) {
            TeamPerformanceContent(Modifier.padding(padding), localRepository, activeSession)
        } else if (route == AppRoute.AI_INSIGHTS) {
            AiInsightsContent(Modifier.padding(padding), localRepository, activeSession)
        } else if (route == AppRoute.WORK_ORDERS && activityProfile == "pressing") {
            PressingLocalContent(Modifier.padding(padding), localRepository, activeSession)
        } else if (route == AppRoute.WORK_ORDERS) {
            WorkOrdersContent(Modifier.padding(padding), localRepository, activeSession, activityProfile)
        } else if (route == AppRoute.SETTINGS) {
            SettingsContent(Modifier.padding(padding), localRepository, activeSession, authApi, lightTheme, onTheme,
                onAppearance={ openRoute(AppRoute.APPEARANCE) }, onLogout=onLogout)
        } else if (currentSpec != null) {
            ModuleContent(Modifier.padding(padding), currentSpec, ::openRoute)
        } else {
            ModuleMenu(Modifier.padding(padding), roleCode, activityProfile, ::openRoute, onLogout,offlineLocal)
        }
        }
        }
    }
    }
    }
}



@Composable
private fun WorkspaceHeaderGlyph(drawer: Boolean) {
    val color = MaterialTheme.colorScheme.onBackground
    Canvas(Modifier.size(24.dp)) {
        if (drawer) {
            val stroke = 2.dp.toPx()
            val start = 3.dp.toPx()
            drawLine(color, Offset(start, 8.dp.toPx()), Offset(21.dp.toPx(), 8.dp.toPx()), stroke, StrokeCap.Round)
            drawLine(color, Offset(start, 16.dp.toPx()), Offset(15.dp.toPx(), 16.dp.toPx()), stroke, StrokeCap.Round)
        } else {
            listOf(5, 12, 19).forEach { y ->
                drawCircle(color, radius = 1.7.dp.toPx(), center = Offset(size.width / 2, y.dp.toPx()))
            }
        }
    }
}

internal fun workspaceHeaderDestinations(route: AppRoute, allowed: Set<AppRoute>): List<AppRoute> {
    val contextual = when (route) {
        AppRoute.CUSTOMERS -> listOf(AppRoute.CUSTOMER_PROMOTIONS)
        AppRoute.CUSTOMER_PROMOTIONS -> listOf(AppRoute.CUSTOMERS)
        AppRoute.STOCK -> listOf(AppRoute.PURCHASES)
        AppRoute.PURCHASES -> listOf(AppRoute.STOCK)
        AppRoute.BILLING -> listOf(AppRoute.CASH)
        AppRoute.CASH -> listOf(AppRoute.BILLING)
        AppRoute.TEAM -> listOf(AppRoute.TEAM_PERFORMANCE)
        AppRoute.TEAM_PERFORMANCE -> listOf(AppRoute.TEAM)
        else -> emptyList()
    }
    return (contextual + listOf(AppRoute.NOTIFICATIONS, AppRoute.PROFILE))
        .distinct().filter { it != route && it in allowed }
}

private class WorkspaceHeaderReveal : NestedScrollConnection {
    var offsetPx by mutableFloatStateOf(0f)
        private set
    private var heightPx = 0f

    fun setHeight(height: Float) {
        heightPx = height
        if (offsetPx > heightPx) offsetPx = heightPx
    }

    private fun shift(deltaY: Float): Offset {
        val previous = offsetPx
        val next = (previous - deltaY).coerceIn(0f, heightPx)
        if (next != previous) offsetPx = next
        return Offset(0f, previous - next)
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (available.y < 0f) shift(available.y) else Offset.Zero

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        if (available.y > 0f) shift(available.y) else Offset.Zero
}

@Composable
private fun PressingLocalContent(
    modifier: Modifier,
    repository: NaxaServicesLocalRepository,
    session: AuthSession
) {
    val displayLocale=java.util.Locale.forLanguageTag(session.account.defaultLocale)
    val scope = rememberCoroutineScope()
    val fr = session.account.defaultLocale != "en"
    var siteId by rememberSaveable { mutableStateOf(session.account.activeSiteIds.firstOrNull().orEmpty()) }
    val siteDrafts=rememberSaveableStateHolder()
    siteDrafts.SaveableStateProvider(siteId) {
    val english=session.account.defaultLocale=="en"
    val siteName=session.account.activeSites.firstOrNull { it.id==siteId }?.name.orEmpty()
    var editor by rememberSaveable { mutableStateOf("") }

    var workstationId by rememberSaveable { mutableStateOf("") }
    var customer by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var garments by rememberSaveable { mutableStateOf("") }
    var total by rememberSaveable { mutableStateOf("") }
    var deposit by rememberSaveable { mutableStateOf("0") }
    var depositPaymentMethod by rememberSaveable { mutableStateOf("") }
    var depositCashSessionId by rememberSaveable { mutableStateOf("") }
    var promisedPickup by rememberSaveable {
        mutableStateOf(AppointmentTime.format(System.currentTimeMillis() + 86_400_000L))
    }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var advanceReasons by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val orders by remember(siteId) {
        repository.dao.observePressingOrders(session.account.organizationId, siteId)
    }.collectAsState(initial = emptyList())
    val workstations by remember(siteId) {
        repository.dao.observeWorkstations(session.account.organizationId, siteId)
    }.collectAsState(initial = emptyList())
    val cashSessions by remember(siteId) {
        repository.dao.observeCashSessions(session.account.organizationId, siteId)
    }.collectAsState(initial = emptyList())
    val openCashSessions = cashSessions.filter { it.status == "open" }
    val depositXafValue = cashAmount(deposit) ?: 0L
    val depositPaymentReady = depositXafValue == 0L ||
        (depositPaymentMethod in setOf("cash", "mobile_money", "other") &&
            (depositPaymentMethod != "cash" ||
                openCashSessions.any { it.id == depositCashSessionId }))

    if (editor=="ticket") {
        EntrySheet(siteName,busy,english,{editor=""}) {
                    Text(when (session.account.defaultLocale) { "ar" -> "تذكرة غسيل جديدة";  "en" -> "New laundry ticket"; "ff-CM" -> "Kayit lootugol kesol"; else -> "Nouveau ticket pressing" }, fontWeight = FontWeight.Bold)
                    Text(when (session.account.defaultLocale) { "ar" -> "الاستقبال أو الورشة";  "en" -> "Counter / workshop"; "ff-CM" -> "Jaɓɓorgo / nokkuure golle"; else -> "Comptoir / atelier" }, fontWeight = FontWeight.SemiBold)
                    OutlinedButton(onClick = { workstationId = "" }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (workstationId.isBlank()) (when (session.account.defaultLocale) { "ar" -> "✓ الموقع بأكمله دون محطة مخصّصة";  "en" -> "✓ Site-wide (no dedicated workstation)"; "ff-CM" -> "✓ Nokkuure jaaygol (alaa nokkuure golle keeriiɗe)"; else -> "✓ Point de vente (sans poste dédié)" }) else when (session.account.defaultLocale) { "ar" -> "بلا محطة مخصّصة";  "en" -> "No dedicated workstation"; "ff-CM" -> "Alaa nokkuure golle keeriiɗe"; else -> "Aucun poste dédié" })
                    }
                    workstations.filter { it.status == "active" }.forEach { workstation ->
                        OutlinedButton(onClick = { workstationId = workstation.id }, modifier = Modifier.fillMaxWidth()) {
                            Text((if (workstationId == workstation.id) "✓ " else "") + workstation.name + " · " + workstation.kind)
                        }
                    }
                    OutlinedTextField(customer, { customer = it }, Modifier.fillMaxWidth().testTag("ticket-customer"), label = { Text(stringResource(R.string.customer_name)) }, singleLine = true)
                    OutlinedTextField(phone, { phone = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.customer_phone)) }, singleLine = true)
                    OutlinedTextField(garments, { garments = it }, Modifier.fillMaxWidth(), label = { Text(when (session.account.defaultLocale) { "ar" -> "الملابس (النوع واللون والعلامة والحالة والبقع والمعالجة المطلوبة)";  "en" -> "Garments (type, color, brand, condition/stains and requested treatment)"; "ff-CM" -> "Comci (fannu, noone, marque, ngonka/tache e lootugol ɗaɓɓitaangol)"; else -> "Pièces (type, couleur, marque, état/taches et traitement demandé)" }) }, minLines = 3)
                    CashAmountField(total,{ total=it },stringResource(R.string.total_amount_xaf),allowZero=false,enabled=!busy)
                    CashAmountField(deposit,{ deposit=it },stringResource(R.string.deposit_amount_xaf),allowZero=true,enabled=!busy)
                    if (depositXafValue > (cashAmount(total) ?: Long.MAX_VALUE)) {
                        Text(localizedArabic("العربون أكبر من الإجمالي.","L’acompte dépasse le total.","The deposit exceeds the total.","Ceede adiiɗe ɓurii."),color=MaterialTheme.colorScheme.error)
                    }
                    if (depositXafValue > 0) {
                        Text(when (session.account.defaultLocale) { "ar" -> "طريقة تحصيل العربون";  "en" -> "Deposit collection method"; "ff-CM" -> "Heɓugol ceede adiiɗe"; else -> "Encaissement de l'acompte" }, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { depositPaymentMethod = "cash"; depositCashSessionId = "" },
                                modifier = Modifier.weight(1f)
                            ) { Text((if (depositPaymentMethod == "cash") "✓ " else "") + when (session.account.defaultLocale) { "ar" -> "نقدًا";  "en" -> "Cash"; "ff-CM" -> "Ceede e juuɗe"; else -> "Espèces" }) }
                            OutlinedButton(
                                onClick = { depositPaymentMethod = "mobile_money"; depositCashSessionId = "" },
                                modifier = Modifier.weight(1f)
                            ) { Text((if (depositPaymentMethod == "mobile_money") "✓ " else "") + "Mobile Money") }
                        }
                        OutlinedButton(
                            onClick = { depositPaymentMethod = "other"; depositCashSessionId = "" },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text((if (depositPaymentMethod == "other") "✓ " else "") + when (session.account.defaultLocale) { "ar" -> "تحويل مصرفي أو غيره — بانتظار التأكيد";  "en" -> "Bank transfer / other — pending confirmation"; "ff-CM" -> "Virement / goɗɗum — tabbitin"; else -> "Virement / autre — à confirmer" }) }
                        if (depositPaymentMethod == "cash") {
                            Text(
                                when (session.account.defaultLocale) { "ar" -> "اختر وردية الصندوق التي تستلم النقد فعلًا.";  "en" -> "Select the cash session that actually receives the cash."; "ff-CM" -> "Suɓo keesu ngu heɓi ceede e juuɗe."; else -> "Choisis la session de caisse qui reçoit réellement les espèces." },
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (openCashSessions.isEmpty()) {
                                Text(
                                    when (session.account.defaultLocale) { "ar" -> "لا توجد وردية مفتوحة في هذا الموقع. افتح الصندوق قبل تسجيل العربون النقدي.";  "en" -> "No open cash session at this site. Open a register before recording this cash deposit."; "ff-CM" -> "Alaa keesu udditaangu e nokkuure ndee. Uddit keesu hade danndude ceede adiiɗe."; else -> "Aucune session ouverte sur ce point de vente. Ouvre une caisse avant d'enregistrer cet acompte en espèces." },
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            openCashSessions.forEach { cashSession ->
                                OutlinedButton(
                                    onClick = { depositCashSessionId = cashSession.id },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        (if (depositCashSessionId == cashSession.id) "✓ " else "") +
                                            cashSession.registerName + " · " +
                                            businessTimestamp(cashSession.openedAtMillis,displayLocale.language=="ar")
                                    )
                                }
                            }
                        } else if (depositPaymentMethod in setOf("mobile_money", "other")) {
                            Text(
                                when (session.account.defaultLocale) { "ar" -> "سجّل فقط العربون المستلم خارج التطبيق. يُستبعد من النقد الفعلي.";  "en" -> "Record only a deposit already received outside the app; it is excluded from physical cash."; "ff-CM" -> "Winndu tan ceede adiiɗe keɓaaɗe tawa aplikasiyoŋ alaa; ɗe naatataa e keesu."; else -> "Saisis uniquement l'acompte déjà reçu hors application ; il n'entre pas dans le solde des espèces." },
                                color = MaterialTheme.colorScheme.secondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            Text(
                                when (session.account.defaultLocale) { "ar" -> "اختر طريقة تحصيل العربون. لا توجد طريقة مفترضة.";  "en" -> "Select how the deposit is collected; no payment method is assumed."; "ff-CM" -> "Suɓo laawol heɓugol ceede. Njoɓdi limtaaka so tabbitinaaka."; else -> "Sélectionne le mode d'encaissement ; aucun paiement ne sera supposé." },
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    } else {
                        Text(
                            when (session.account.defaultLocale) { "ar" -> "لم يُحصّل عربون عند إنشاء التذكرة.";  "en" -> "No deposit collected when this ticket is created."; "ff-CM" -> "Alaa ceede adiiɗe e sosde kayit."; else -> "Aucun acompte à encaisser à la création du ticket." },
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    OutlinedTextField(
                        promisedPickup,
                        { promisedPickup = it },
                        Modifier.fillMaxWidth(), textStyle=chronologicalText,
                        label = { Text(when (session.account.defaultLocale) { "ar" -> "الاستلام بتوقيت الكاميرون (YYYY-MM-DD HH:MM)";  "en" -> "Pickup in Cameroon (YYYY-MM-DD HH:MM)"; "ff-CM" -> "Heɓtugol fodoonde (AAAA-MM-JJ HH:MM)"; else -> "Retrait au Cameroun (AAAA-MM-JJ HH:MM)" }) },
                        singleLine = true
                    )
                    if (!error.isNullOrBlank()) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    Button(
                        onClick = {
                            if (busy) return@Button
                            busy = true
                            scope.launch {
                                error = null
                                runCatching {
                                    val promisedAt = AppointmentTime.parse(promisedPickup)
                                        ?: throw IllegalArgumentException(when (session.account.defaultLocale) { "ar" -> "موعد الاستلام غير صالح.";  "en" -> "Invalid promised pickup date."; "ff-CM" -> "Ñalnde heɓtugol feewaani."; else -> "Date de retrait invalide." })
                                    require(promisedAt > System.currentTimeMillis()) {
                                        when (session.account.defaultLocale) { "ar" -> "يجب أن يكون الاستلام في المستقبل.";  "en" -> "Promised pickup must be in the future."; "ff-CM" -> "Ñalnde heɓtugol foti arde caggal hannde."; else -> "Le retrait promis doit être dans le futur." }
                                    }
                                    repository.createPressingOrder(
                                        orgId = session.account.organizationId,
                                        siteId = siteId,
                                        workstationId = workstationId.takeIf { it.isNotBlank() },
                                        customerName = customer,
                                        customerPhone = phone,
                                        itemsSummary = garments,
                                        totalXaf = total.toLong(),
                                        depositXaf = requireNotNull(cashAmount(deposit)),
                                        promisedAtMillis = promisedAt,
                                        actorMemberId = session.account.memberId,
                                        depositPaymentMethod = depositPaymentMethod.takeIf { depositXafValue > 0 },
                                        depositCashSessionId = depositCashSessionId.takeIf { depositPaymentMethod == "cash" && depositXafValue > 0 }
                                    )
                                }.onSuccess { newOrder ->
                                    editor=""
                                    customer = ""; phone = ""; garments = ""; total = ""; deposit = "0"
                                    depositPaymentMethod = ""; depositCashSessionId = ""
                                    notice = if (fr) {
                                        "Ticket créé : " + newOrder.ticketNumber + " · acompte " +
                                            (if (newOrder.depositPaymentStatus == "confirmed") "encaissé en espèces" else if (newOrder.depositPaymentStatus == "pending") "en attente de confirmation" else "non encaissé")
                                    } else {
                                        "Ticket created: " + newOrder.ticketNumber + " · deposit " +
                                            (if (newOrder.depositPaymentStatus == "confirmed") "received in cash" else if (newOrder.depositPaymentStatus == "pending") "awaiting confirmation" else "not collected")
                                    }
                                    error = null
                                }.onFailure { error = when (session.account.defaultLocale) { "ar" -> "تعذّر إنشاء التذكرة.";  "en" -> "Unable to create ticket."; "ff-CM" -> "Sosugol kayit waawataa."; else -> "Création du ticket impossible." } }
                                busy = false
                            }
                        },
                        enabled = !busy && siteId.isNotBlank() && customer.isNotBlank() && garments.isNotBlank() &&
                            (cashAmount(total) ?: 0L) > 0 && cashAmount(deposit) != null && depositXafValue <= (cashAmount(total) ?: 0L) && depositPaymentReady,
                        modifier = Modifier.fillMaxWidth()
                    ) { if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary) else Text(stringResource(R.string.create_pressing_ticket)) }
        }
    }
    var lookup by remember(siteId) { mutableStateOf("") }
    var readyOnly by rememberSaveable(siteId) { mutableStateOf(false) }
    val shown = remember(orders,lookup,readyOnly) {
        orders.filter { ticket ->
            (!readyOnly || ticket.status=="ready") && matchesModule(lookup,ticket.ticketNumber,ticket.customerName)
        }
    }
    LazyColumn(modifier.testTag("ns-ticket-list").fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Spacer(Modifier.height(12.dp))
            ModulePageTitle(
                when (session.account.defaultLocale) { "ar" -> "تذاكر الغسيل";  "en" -> "Laundry tickets"; "ff-CM" -> "Lootugol — kayite e heɓtugol"; else -> "Tickets pressing" },
                when (session.account.defaultLocale) { "ar" -> "من الإيداع إلى الاستلام.";  "en" -> "From drop-off to pickup."; "ff-CM" -> "Kayit kala e innol mum, nokkuure mum, ñalnde fodoonde e jaŋtol feere mum."; else -> "Du dépôt au retrait." }
            )
            AuthorizedSitePicker(
                session.account.activeSiteIds,
                siteId,
                session.account.activeSites.associate { it.id to (it.name + if (it.addressLabel.isBlank()) "" else " · " + it.addressLabel) }
            ) { if(!busy) siteId = it }
            LocalOnlyNotice(when (session.account.defaultLocale) { "ar" -> "تنبيهات الاستلام التلقائية غير متاحة.";  "en" -> "Automatic pickup alerts are unavailable."; "ff-CM" -> "Rewindo kayite maa haa heɓtugol. Tintine heɓtugol neldeteeɗe e hoore mum alaa jooni."; else -> "Les alertes de retrait ne sont pas envoyées automatiquement." })
        }
        item {
            Button(onClick={error=null;editor="ticket"},enabled=siteId.isNotBlank(),modifier=Modifier.fillMaxWidth().testTag("ns-new-ticket")) {
                Text(localizedArabic("تذكرة جديدة","Nouveau ticket","New ticket","Kayit kesum"))
            }
            notice?.let { Text(it,color=MaterialTheme.colorScheme.secondary) }
        }
        if (orders.isNotEmpty() || lookup.isNotEmpty() || readyOnly) item {
            ServiceLookup(lookup, {lookup=it},localizedArabic("تذكرة أو عميل","Ticket ou client","Ticket or customer","Kayit walla kiliyaan"),
                readyOnly,{ readyOnly=it },localizedArabic("جاهز للاستلام","Prêts au retrait","Ready for pickup","Hebii"),shown.size)
        }
        if (orders.isNotEmpty() && shown.isEmpty()) item {
            Text(localizedArabic("لا توجد تذاكر مطابقة.","Aucun ticket pour cette recherche.","No tickets match.","Alaa ko yiytaa."))
        }
        if (orders.isEmpty()) {
            item { Text(stringResource(R.string.no_local_pressing_tickets), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(shown, key={ "press-"+it.id }) { order ->
                val events by remember(order.id, siteId) {
                    repository.dao.observePressingStatusEvents(order.id, session.account.organizationId, siteId)
                }.collectAsState(initial = emptyList())
                if(cm.naxa.naxaservices.data.ServiceCard.eligible(order.status,order.totalXaf,order.depositXaf,order.depositPaymentStatus))
                    DirectCard(repository,session,order.orgId,order.siteId,"order:"+order.id)
                PressingOrderCard(
                    order = order,
                    events = events,
                    locale = session.account.defaultLocale,
                    reason = advanceReasons[order.id].orEmpty(),
                    onReasonChange = { value -> advanceReasons = advanceReasons + (order.id to value) },
                    onAdvance = {
                        scope.launch {
                            runCatching {
                                repository.advancePressingOrder(order, session.account.memberId, advanceReasons[order.id].orEmpty())
                            }.onSuccess {
                                advanceReasons = advanceReasons + (order.id to "")
                                notice = when (session.account.defaultLocale) { "ar" -> "حُدّثت مرحلة الغسيل وسُجّلت.";  "en" -> "Laundry stage updated and recorded."; "ff-CM" -> "Feere lootugol hesɗitinaama e danndaama."; else -> "Étape pressing mise à jour et historisée." }
                                error = null
                            }.onFailure { error = it.uiFailure(session.account.defaultLocale, UiFailure.CHANGE) }
                        }
                    }
                )
            }
        }
        if (!error.isNullOrBlank()) item { Text(error!!, color = MaterialTheme.colorScheme.error) }
    }
    }
}


@Composable
private fun PressingOrderCard(
    order: LocalPressingOrder,
    events: List<LocalPressingStatusEvent>,
    locale: String,
    reason: String,
    onReasonChange: (String) -> Unit,
    onAdvance: () -> Unit
) {
    val status = ticketLabel(order.status)
    val promised = AppointmentTime.format(order.promisedAtMillis).let { it.take(10).split("-").reversed().joinToString("/") + " · " + it.takeLast(5) }
    val nextLabel = when (order.status) {
        "received" -> when (locale) { "ar" -> "بدء المعالجة";  "en" -> "Start processing"; "ff-CM" -> "Fuɗɗo golle"; else -> "Lancer le traitement" }
        "in_progress" -> when (locale) { "ar" -> "تحديد الغسيل كجاهز";  "en" -> "Mark laundry ready"; "ff-CM" -> "Maanto comci ko hebii"; else -> "Marquer le linge prêt" }
        "ready" -> when (locale) { "ar" -> "تأكيد الاستلام";  "en" -> "Confirm pickup"; "ff-CM" -> "Tabbitin heɓtugol"; else -> "Confirmer le retrait" }
        else -> ""
    }
    Column(Modifier.fillMaxWidth().testTag("ns-ticket")) {
        androidx.compose.material3.HorizontalDivider()
        Column(Modifier.fillMaxWidth().padding(vertical=16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(order.ticketNumber, modifier=Modifier.fillMaxWidth(), style=MaterialTheme.typography.titleSmall, fontWeight=FontWeight.Bold)
            Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Text(order.customerName, Modifier.weight(1f), style=MaterialTheme.typography.titleMedium)
                Text(status, color=if(order.status in setOf("ready","picked_up")) completionColor() else MaterialTheme.colorScheme.secondary,
                    style=MaterialTheme.typography.labelLarge)
            }
            TicketProgress(order.status)
            if (order.customerPhone.isNotBlank()) Text(order.customerPhone, style = MaterialTheme.typography.bodySmall)
            Text(order.itemsSummary, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Text((when (locale) { "ar" -> "موعد الاستلام: ";  "en" -> "Promised pickup: "; "ff-CM" -> "Heɓtugol fodoonde : "; else -> "Retrait promis : " }) + chronologicalLabel(promised,locale=="ar"), style = MaterialTheme.typography.bodySmall)
            order.workstationId?.let { Text((when (locale) { "ar" -> "محطة العمل: ";  "en" -> "Workstation: "; "ff-CM" -> "Nokkuure golle : "; else -> "Poste : " }) + it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
            Text(stringResource(R.string.pressing_total_and_deposit, order.totalXaf, order.depositXaf), style = MaterialTheme.typography.bodySmall)
            if (order.depositXaf > 0) {
                val methodLabel = when (order.depositPaymentMethod) {
                    "cash" -> when (locale) { "ar" -> "نقدًا";  "en" -> "cash"; "ff-CM" -> "ceede e juuɗe"; else -> "espèces" }
                    "mobile_money" -> "Mobile Money"
                    "other" -> when (locale) { "ar" -> "تحويل مصرفي أو غيره";  "en" -> "bank transfer / other"; "ff-CM" -> "virement / goɗɗum"; else -> "virement / autre" }
                    else -> when (locale) { "ar" -> "الطريقة غير مسجّلة";  "en" -> "method not recorded"; "ff-CM" -> "laawol winndaaka"; else -> "mode non renseigné" }
                }
                val paymentState = when (order.depositPaymentStatus) {
                    "confirmed" -> when (locale) { "ar" -> "مستلم · الوردية مرتبطة";  "en" -> "received · session linked"; "ff-CM" -> "heɓaama · keesu jokkondiraama"; else -> "encaissé · session liée" }
                    "pending" -> when (locale) { "ar" -> "بانتظار التأكيد";  "en" -> "awaiting confirmation"; "ff-CM" -> "nana fadi tabbitinol"; else -> "en attente de confirmation" }
                    else -> when (locale) { "ar" -> "غير مطابق";  "en" -> "not reconciled"; "ff-CM" -> "tabbitinaaka"; else -> "non rapproché" }
                }
                Text(
                    (when (locale) { "ar" -> "العربون: ";  "en" -> "Deposit: "; "ff-CM" -> "Ceede adiiɗe : "; else -> "Acompte : " }) + methodLabel + " · " + paymentState,
                    color = if (order.depositPaymentStatus == "confirmed") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (order.status != "picked_up") {
                OutlinedTextField(
                    reason,
                    onReasonChange,
                    Modifier.fillMaxWidth(),
                    label = { Text(when (locale) { "ar" -> "سبب المرحلة التالية مطلوب";  "en" -> "Reason required for next stage"; "ff-CM" -> "Daliilu waajib ngam feere aroore"; else -> "Motif obligatoire pour l'étape suivante" }) },
                    minLines = 1
                )
                Button(onClick = onAdvance, enabled = reason.trim().length >= 3, modifier = Modifier.fillMaxWidth()) {
                    Text(nextLabel)
                }
            }
            if (events.isNotEmpty()) {
                Text(when (locale) { "ar" -> "سجل التذكرة";  "en" -> "Ticket history"; "ff-CM" -> "Jaŋtol kayit"; else -> "Historique du ticket" }, fontWeight = FontWeight.SemiBold)
                events.filter { it.orderId==order.id && it.orgId==order.orgId && it.siteId==order.siteId }
                    .sortedByDescending { it.createdAtMillis }.forEach { event ->
                    key(event.id) {
                        val timestamp = businessTimestamp(event.createdAtMillis,locale=="ar",includeYear=true)
                        Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                            HistoryMark(event.toStatus=="picked_up")
                            Column {
                                Text(ticketLabel(event.toStatus)+" · "+timestamp,style=MaterialTheme.typography.labelLarge)
                                if(event.reason.isNotBlank()) Text(event.reason,style=MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}


@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun AgendaLocalContent(
    modifier: Modifier,
    repository: NaxaServicesLocalRepository,
    session: AuthSession
) {
    val scope = rememberCoroutineScope()
    val fr = session.account.defaultLocale != "en"
    var siteId by rememberSaveable { mutableStateOf(session.account.activeSiteIds.firstOrNull().orEmpty()) }
    val siteDrafts=rememberSaveableStateHolder()
    siteDrafts.SaveableStateProvider(siteId) {
    val english=session.account.defaultLocale=="en"
    val siteName=session.account.activeSites.firstOrNull { it.id==siteId }?.name.orEmpty()
    var editor by rememberSaveable { mutableStateOf("") }

    var workstationId by rememberSaveable { mutableStateOf("") }
    var customer by rememberSaveable { mutableStateOf("") }
    var service by rememberSaveable { mutableStateOf("") }
    var duration by rememberSaveable { mutableStateOf("30") }
    var start by rememberSaveable { mutableStateOf(AppointmentTime.format(System.currentTimeMillis() + 60L * 60L * 1000L)) }
    var deposit by rememberSaveable { mutableStateOf("0") }
    var waitlistCustomer by rememberSaveable { mutableStateOf("") }
    var waitlistService by rememberSaveable { mutableStateOf("") }
    var waitlistPreference by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val appointments by remember(siteId) { repository.dao.observeAppointments(session.account.organizationId, siteId) }.collectAsState(initial = emptyList())
    val workstations by remember(siteId) { repository.dao.observeWorkstations(session.account.organizationId, siteId) }.collectAsState(initial = emptyList())
    val services by remember(siteId) { repository.dao.observeServices(session.account.organizationId, siteId) }.collectAsState(initial = emptyList())
    val waitlist by remember(siteId) { repository.dao.observeManagementRecordsByType(session.account.organizationId, siteId, "appointment_waitlist") }.collectAsState(initial = emptyList())

    if (editor=="booking") {
        EntrySheet(siteName,busy,english,{editor=""}) {
                    Text(when (session.account.defaultLocale) { "ar" -> "حجز جديد";  "en" -> "New booking"; "ff-CM" -> "Sahaa keso"; else -> "Nouvelle réservation" }, fontWeight = FontWeight.Bold)
                    Text(when (session.account.defaultLocale) { "ar" -> "محطة العمل أو مكان الخدمة";  "en" -> "Workstation / service location"; "ff-CM" -> "Nokkuure golle"; else -> "Emplacement / poste de travail" }, fontWeight = FontWeight.SemiBold)
                    OutlinedButton(onClick = { workstationId = "" }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (workstationId.isBlank()) (when (session.account.defaultLocale) { "ar" -> "✓ لا حاجة لمحطة عمل";  "en" -> "✓ No workstation required"; "ff-CM" -> "✓ Nokkuure suɓaaka"; else -> "✓ Aucun emplacement imposé" }) else when (session.account.defaultLocale) { "ar" -> "لا حاجة لمحطة عمل";  "en" -> "No workstation required"; "ff-CM" -> "Nokkuure suɓaaka"; else -> "Aucun emplacement imposé" })
                    }
                    workstations.filter { it.status == "active" }.forEach { workstation ->
                        OutlinedButton(onClick = { workstationId = workstation.id }, modifier = Modifier.fillMaxWidth()) {
                            Text((if (workstationId == workstation.id) "✓ " else "") + workstation.name + " · " + workstation.kind)
                        }
                    }
                    OutlinedTextField(customer, { customer = it }, Modifier.fillMaxWidth().testTag("booking-customer"), label = { Text(stringResource(R.string.customer_name)) }, singleLine = true)
                    OutlinedTextField(service, { service = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.service_name)) }, singleLine = true)
                    services.filter { it.active }.take(20).forEach { item ->
                        OutlinedButton(
                            onClick = { service = item.name; duration = (item.durationMinutes ?: 30).toString() },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text((if (service == item.name) "✓ " else "") + item.name + " · " + item.durationMinutes + " min · " + item.priceXaf + " F") }
                    }
                    OutlinedTextField(start, { start = it }, Modifier.fillMaxWidth(), textStyle=chronologicalText, label = { Text(stringResource(R.string.appointment_start_local)) }, singleLine = true)
                    OutlinedTextField(duration, { duration = it }, Modifier.fillMaxWidth(), keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number), label = { Text(stringResource(R.string.appointment_duration_minutes)) }, singleLine = true)
                    CashAmountField(deposit,{ deposit=it },stringResource(R.string.deposit_amount_xaf),allowZero=true,enabled=!busy)
                    if (!error.isNullOrBlank()) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    Button(
                        onClick = {
                            if (busy) return@Button
                            busy = true
                            scope.launch {
                                error = null
                                runCatching {
                                    val startAt = AppointmentTime.parse(start)
                                        ?: throw IllegalArgumentException(when (session.account.defaultLocale) { "ar" -> "تاريخ أو وقت غير صالح. الصيغة YYYY-MM-DD HH:MM.";  "en" -> "Invalid date/time. Expected YYYY-MM-DD HH:MM."; "ff-CM" -> "Ñalnde/sahaa feewaani. Huutoro AAAA-MM-JJ HH:MM."; else -> "Date/heure invalide. Format attendu : AAAA-MM-JJ HH:MM." })
                                    val durationMinutes = duration.toLongOrNull() ?: throw IllegalArgumentException(when (session.account.defaultLocale) { "ar" -> "المدة غير صالحة.";  "en" -> "Invalid duration."; "ff-CM" -> "Sahaa feewaani."; else -> "Durée invalide." })
                                    require(durationMinutes in 5..600) { when (session.account.defaultLocale) { "ar" -> "المدة بين 5 و600 دقيقة.";  "en" -> "Duration must be between 5 and 600 minutes."; "ff-CM" -> "Sahaa foti wonde minit 5 haa 600."; else -> "La durée doit être comprise entre 5 et 600 minutes." } }
                                    repository.createAppointment(
                                        orgId = session.account.organizationId,
                                        siteId = siteId,
                                        workstationId = workstationId.takeIf { it.isNotBlank() },
                                        customerName = customer,
                                        serviceName = service,
                                        assignedMemberId = session.account.memberId,
                                        startsAtMillis = startAt,
                                        endsAtMillis = startAt + durationMinutes * 60_000L,
                                        depositXaf = requireNotNull(cashAmount(deposit)),
                                        actorMemberId = session.account.memberId
                                    )
                                }.onSuccess {
                                    editor=""
                                    customer = ""; service = ""; deposit = "0"
                                    message = when (session.account.defaultLocale) { "ar" -> "حُفظ الموعد بانتظار المزامنة.";  "en" -> "Appointment saved — awaiting synchronization."; "ff-CM" -> "Sahaa danndaama — nana fadi hesɗitingol."; else -> "Rendez-vous enregistré — en attente de synchronisation." }
                                }.onFailure { error = when (session.account.defaultLocale) { "ar" -> "تعذّر الحجز.";  "en" -> "Booking failed."; "ff-CM" -> "Sahaa waawaa danndeede."; else -> "Rendez-vous impossible." } }
                                busy = false
                            }
                        },
                        enabled = !busy && siteId in session.account.activeSiteIds && customer.isNotBlank() && service.isNotBlank() && cashAmount(deposit)!=null,
                        modifier = Modifier.fillMaxWidth()
                    ) { if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary) else Text(stringResource(R.string.create_appointment)) }
        }
    }
    if (editor=="wait") {
        EntrySheet(siteName,busy,english,{editor=""}) {
                    Text(when (session.account.defaultLocale) { "ar" -> "قائمة الانتظار";  "en" -> "Waitlist"; "ff-CM" -> "Doggol fadotooɓe"; else -> "Liste d'attente" }, fontWeight = FontWeight.Bold)
                    OutlinedTextField(waitlistCustomer, { waitlistCustomer = it }, Modifier.fillMaxWidth().testTag("waiting-customer"), label = { Text(when (session.account.defaultLocale) { "ar" -> "اسم العميل";  "en" -> "Customer name"; "ff-CM" -> "Innde soottotooɗo"; else -> "Nom du client" }) }, singleLine = true)
                    OutlinedTextField(waitlistService, { waitlistService = it }, Modifier.fillMaxWidth(), label = { Text(when (session.account.defaultLocale) { "ar" -> "الخدمة المطلوبة";  "en" -> "Requested service"; "ff-CM" -> "Golle ɗaɓɓitaande"; else -> "Prestation souhaitée" }) }, singleLine = true)
                    OutlinedTextField(waitlistPreference, { waitlistPreference = it }, Modifier.fillMaxWidth(), label = { Text(when (session.account.defaultLocale) { "ar" -> "التاريخ والوقت المفضّلان";  "en" -> "Preferred date / time"; "ff-CM" -> "Ñalnde / sahaa cuɓaaɗo"; else -> "Préférence de date / heure" }) }, singleLine = true)
                    Button(
                        onClick = {
                            if (busy) return@Button
                            busy=true
                            scope.launch {
                                runCatching {
                                    repository.createManagementRecord(
                                        session.account.organizationId, siteId, "appointment_waitlist",
                                        "ATT-" + System.currentTimeMillis(), waitlistService, waitlistCustomer,
                                        0, 0, null, "open",
                                        JSONObject().put("preferredTime", waitlistPreference.trim()).toString(),
                                        session.account.memberId
                                    )
                                }.onSuccess {
                                    editor=""
                                    waitlistCustomer = ""; waitlistService = ""; waitlistPreference = ""
                                    message = when (session.account.defaultLocale) { "ar" -> "أُضيف العميل لقائمة الانتظار.";  "en" -> "Customer added to waitlist."; "ff-CM" -> "Soottotooɗo ɓeydaama e doggol fadotooɓe."; else -> "Client ajouté à la liste d'attente." }
                                }.onFailure { error = if(session.account.defaultLocale=="ar") "تعذّرت إضافة العميل. حاول مجددًا." else if(english) "Could not add customer. Try again." else "Ajout impossible. Réessayez." }
                                busy=false
                            }
                        },
                        enabled = !busy && siteId.isNotBlank() && waitlistCustomer.isNotBlank() && waitlistService.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(when (session.account.defaultLocale) { "ar" -> "إضافة لقائمة الانتظار";  "en" -> "Add to waitlist"; "ff-CM" -> "Ɓeydu e doggol fadotooɓe"; else -> "Ajouter à la liste d'attente" }) }
                    error?.let { Text(it,color=MaterialTheme.colorScheme.error) }
        }
    }
    var lookup by remember(siteId) { mutableStateOf("") }
    var activeOnly by rememberSaveable(siteId) { mutableStateOf(false) }
    val shown = remember(appointments, lookup, activeOnly) {
        appointments.filter { visit ->
            (!activeOnly || visit.status in setOf("booked", "confirmed")) &&
                matchesModule(lookup,visit.customerName,visit.serviceName)
        }.sortedBy { it.startsAtMillis }
    }
    LazyColumn(modifier.fillMaxSize().testTag("ns-agenda").padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Spacer(Modifier.height(12.dp))
            ModulePageTitle(
                when (session.account.defaultLocale) { "ar" -> "التقويم والمواعيد";  "en" -> "Calendar and appointments"; "ff-CM" -> "Doggol sahaaaji"; else -> "Agenda et rendez-vous" },
                when (session.account.defaultLocale) { "ar" -> "تُعرض الأوقات بتوقيت الكاميرون.";  "en" -> "Times are shown in Cameroon time."; "ff-CM" -> "Sahaaaji nokkuure jaaygol, nokkuure golle e gollotooɗo; ceede adiiɗe, haaytugol e doggol fadotooɓe."; else -> "Les horaires sont indiqués à l’heure du Cameroun." }
            )
            AuthorizedSitePicker(session.account.activeSiteIds, siteId, session.account.activeSites.associate { it.id to (it.name + if (it.addressLabel.isBlank()) "" else " · " + it.addressLabel) }) {
                if(!busy) siteId = it
            }
            LocalOnlyNotice(when (session.account.defaultLocale) { "ar" -> "التذكيرات الخارجية غير متاحة.";  "en" -> "External reminders are unavailable."; "ff-CM" -> "Ƴeewto sahaaaji golle maa. Tintine goɗɗe alaa jooni."; else -> "Les rappels externes sont indisponibles." })
        }
        item {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val stacked = maxWidth < 320.dp || LocalDensity.current.fontScale > 1.15f
                val reserve: @Composable (Modifier) -> Unit = { layout ->
                    Button(onClick={error=null;editor="booking"}, enabled=siteId.isNotBlank(),
                        modifier=layout.heightIn(min=48.dp).testTag("ns-new-booking")) {
                        Text(localizedArabic("حجز","Réserver","Book","Resnu"))
                    }
                }
                val waitList: @Composable (Modifier) -> Unit = { layout ->
                    TextButton(onClick={error=null;editor="wait"}, enabled=siteId.isNotBlank(),
                        modifier=layout.heightIn(min=48.dp)) {
                        Text(localizedArabic("قائمة الانتظار","Liste d’attente","Waitlist","Doggol fadotooɓe"))
                    }
                }
                if (stacked) Column(Modifier.fillMaxWidth()) {
                    reserve(Modifier.fillMaxWidth())
                    waitList(Modifier.fillMaxWidth())
                } else Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    reserve(Modifier.weight(1f))
                    waitList(Modifier.weight(1f))
                }
            }
            message?.let { Text(it,color=MaterialTheme.colorScheme.secondary) }
        }
        if (appointments.isEmpty()) item { Text(stringResource(R.string.appointments_local_list), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        if (appointments.isNotEmpty() || lookup.isNotEmpty() || activeOnly) item {
            ServiceLookup(lookup,{lookup=it}, localizedArabic("العميل أو الخدمة","Client ou prestation","Customer or service","Kiliyaan walla golle"),
                activeOnly,{ activeOnly=it },localizedArabic("محجوز أو مؤكد","Réservés ou confirmés","Booked or confirmed","Sahaaaji"),shown.size)
        }
        if (appointments.isNotEmpty() && shown.isEmpty()) item {
            Text(localizedArabic("لا توجد مواعيد مطابقة.","Aucun rendez-vous pour cette recherche.","No appointments match.","Alaa ko yiytaa."))
        }
        if (appointments.isEmpty()) item { Text(stringResource(R.string.no_local_appointments), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if(shown.isNotEmpty()) stickyHeader {
            Surface(Modifier.fillMaxWidth()) {
                Text(siteName+"  ·  "+(if(session.account.defaultLocale=="ar") "المواعيد" else if(english) "Appointments" else "Rendez-vous"),
                    modifier=Modifier.padding(vertical=10.dp),style=MaterialTheme.typography.titleMedium)
            }
        }
        items(shown, key={ "agenda-"+it.id }) { appointment ->
            val events by remember(appointment.id, siteId) {
                repository.dao.observeWorkflowEvents(session.account.organizationId, siteId, "appointment", appointment.id)
            }.collectAsState(initial = emptyList())
            var reason by remember(appointment) { mutableStateOf("") }
            var proposedStart by remember(appointment) {
                mutableStateOf(AppointmentTime.format(appointment.startsAtMillis))
            }
            Box(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(vertical=8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(16.dp)) {
                        val local = AppointmentTime.format(appointment.startsAtMillis)
                        Column {
                            Text(local.takeLast(5), style=MaterialTheme.typography.titleLarge, color=MaterialTheme.colorScheme.secondary)
                            Text(local.take(10).split("-").reversed().joinToString("/"),style=MaterialTheme.typography.labelMedium.copy(textDirection=androidx.compose.ui.text.style.TextDirection.Ltr))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(appointment.customerName, style=MaterialTheme.typography.titleMedium)
                            Text(appointment.serviceName, color=MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text(stringResource(R.string.appointment_local_status, operationLabel(appointment.status)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if(appointment.status=="completed") DirectCard(repository,session,appointment.orgId,appointment.siteId,"")
                    if (appointment.status in setOf("booked", "confirmed")) {
                        OutlinedTextField(reason, { reason = it }, Modifier.fillMaxWidth(),
                            maxLines = 4,
                            isError = reason.length > 500,
                            supportingText = if(reason.length > 500) { {
                                Text(localizedArabic("الحد الأقصى ٥٠٠ حرف","500 caractères maximum","Maximum 500 characters","Harfe 500 tan"),
                                    Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                            } } else null,
                            label = { Text(when (session.account.defaultLocale) { "ar" -> "سبب التغيير مطلوب";  "en" -> "Reason for change is required"; "ff-CM" -> "Daliilu waylugol ko waajib"; else -> "Motif de modification obligatoire" }) })
                        val statuses = if (appointment.status == "booked") listOf("confirmed" to (when (session.account.defaultLocale) { "ar" -> "تأكيد";  "en" -> "Confirm"; "ff-CM" -> "Tabbitin"; else -> "Confirmer" }), "cancelled" to (when (session.account.defaultLocale) { "ar" -> "إلغاء";  "en" -> "Cancel"; "ff-CM" -> "Haaytu"; else -> "Annuler" }), "no_show" to (when (session.account.defaultLocale) { "ar" -> "لم يحضر";  "en" -> "No-show"; "ff-CM" -> "Alaa ɗoo"; else -> "Absent" })) else listOf("completed" to (when (session.account.defaultLocale) { "ar" -> "إتمام";  "en" -> "Complete"; "ff-CM" -> "Timmin"; else -> "Terminer" }), "cancelled" to (when (session.account.defaultLocale) { "ar" -> "إلغاء";  "en" -> "Cancel"; "ff-CM" -> "Haaytu"; else -> "Annuler" }), "no_show" to (when (session.account.defaultLocale) { "ar" -> "لم يحضر";  "en" -> "No-show"; "ff-CM" -> "Alaa ɗoo"; else -> "Absent" }))
                        statuses.forEach { (nextStatus, label) ->
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        runCatching {
                                            repository.transitionAppointmentStatus(session.account.organizationId, siteId, appointment.id, nextStatus, reason, session.account.memberId, expected = appointment)
                                        }.onSuccess { reason = ""; message = when (session.account.defaultLocale) { "ar" -> "حُدّث الموعد وسُجّل للتدقيق.";  "en" -> "Appointment updated and audited."; "ff-CM" -> "Sahaa hesɗitinaama e danndaama."; else -> "Rendez-vous mis à jour et historisé." } }
                                            .onFailure { error = it.uiFailure(session.account.defaultLocale, UiFailure.CHANGE) }
                                    }
                                },
                                enabled = reason.trim().length >= 3 && reason.length <= 500,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(label) }
                        }
                        OutlinedTextField(proposedStart, { proposedStart = it }, Modifier.fillMaxWidth(), textStyle=chronologicalText, label = { Text(when (session.account.defaultLocale) { "ar" -> "التاريخ والوقت الجديدان (YYYY-MM-DD HH:MM)";  "en" -> "New date/time (YYYY-MM-DD HH:MM)"; "ff-CM" -> "Ñalnde/sahaa keso (AAAA-MM-JJ HH:MM)"; else -> "Nouvelle date/heure (AAAA-MM-JJ HH:MM)" }) }, singleLine = true)
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    runCatching {
                                        val parsed = AppointmentTime.parse(proposedStart)
                                            ?: throw IllegalArgumentException("Invalid date/time")
                                        repository.rescheduleAppointment(
                                            session.account.organizationId, siteId, appointment.id,
                                            parsed, parsed + (appointment.endsAtMillis - appointment.startsAtMillis),
                                            reason, session.account.memberId, expected = appointment
                                        )
                                    }.onSuccess { reason = ""; message = when (session.account.defaultLocale) { "ar" -> "أُعيدت جدولة الموعد بعد التحقق من التعارضات.";  "en" -> "Appointment rescheduled after conflict check."; "ff-CM" -> "Sahaa waylaama, ƴeewtaama."; else -> "Créneau déplacé ; contrôle de conflit effectué." } }
                                        .onFailure { error = it.uiFailure(session.account.defaultLocale, UiFailure.CHANGE) }
                                }
                            },
                            enabled = reason.trim().length >= 3 && reason.length <= 500 && proposedStart.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(when (session.account.defaultLocale) { "ar" -> "إعادة الجدولة";  "en" -> "Reschedule"; "ff-CM" -> "Waylu sahaa"; else -> "Reprogrammer" }) }
                    }
                    events.take(5).forEach { event ->
                        Text(operationLabel(event.toStatus) + " · " + businessTimestamp(event.createdAtMillis,session.account.defaultLocale=="ar") + " " + event.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item { Text(when (session.account.defaultLocale) { "ar" -> "العملاء المنتظرون";  "en" -> "Waiting customers"; "ff-CM" -> "Soottotooɓe fadotooɓe"; else -> "Clients en attente" }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        items(waitlist) { row ->
            var waitReason by rememberSaveable(row.id) { mutableStateOf("") }
            var waitStart by rememberSaveable(row.id) {
                mutableStateOf(AppointmentTime.format(System.currentTimeMillis() + 60L * 60L * 1000L))
            }
            var waitDuration by rememberSaveable(row.id) { mutableStateOf("30") }
            var waitDeposit by rememberSaveable(row.id) { mutableStateOf("0") }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(row.counterparty, fontWeight = FontWeight.Bold)
                    Text(row.title + " · " + operationLabel(row.status))
                    OutlinedTextField(waitReason, { waitReason = it }, Modifier.fillMaxWidth(), label = { Text(when (session.account.defaultLocale) { "ar" -> "سبب التحديث أو التحويل";  "en" -> "Reason for update / conversion"; "ff-CM" -> "Daliilu waylugol"; else -> "Motif de mise à jour / conversion" }) })
                    if (row.status in setOf("open", "contacted")) {
                        OutlinedTextField(waitStart, { waitStart = it }, Modifier.fillMaxWidth(), textStyle=chronologicalText, label = { Text(when (session.account.defaultLocale) { "ar" -> "الموعد المحجوز (YYYY-MM-DD HH:MM)";  "en" -> "Booked slot (YYYY-MM-DD HH:MM)"; "ff-CM" -> "Sahaa cuɓaaɗo (AAAA-MM-JJ HH:MM)"; else -> "Créneau retenu (AAAA-MM-JJ HH:MM)" }) }, singleLine = true)
                        OutlinedTextField(waitDuration, { waitDuration = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(), label = { Text(when (session.account.defaultLocale) { "ar" -> "المدة بالدقائق";  "en" -> "Duration (minutes)"; "ff-CM" -> "Sahaa (minit)"; else -> "Durée (minutes)" }) }, singleLine = true)
                        OutlinedTextField(waitDeposit, { waitDeposit = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(), label = { Text(when (session.account.defaultLocale) { "ar" -> "العربون (XAF)";  "en" -> "Deposit (XAF)"; "ff-CM" -> "Ceede adiiɗe (FCFA)"; else -> "Acompte (FCFA)" }) }, singleLine = true)
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    runCatching {
                                        val parsed = AppointmentTime.parse(waitStart)
                                            ?: throw IllegalArgumentException(when (session.account.defaultLocale) { "ar" -> "التاريخ غير صالح.";  "en" -> "Invalid date."; "ff-CM" -> "Ñalnde feewaani."; else -> "Date invalide." })
                                        repository.convertWaitlistToAppointment(
                                            session.account.organizationId, siteId, row.id,
                                            workstationId.takeIf { it.isNotBlank() },
                                            parsed, waitDuration.toIntOrNull() ?: 0,
                                            waitDeposit.toLongOrNull() ?: 0L,
                                            waitReason, session.account.memberId
                                        )
                                    }.onSuccess {
                                        waitReason = ""
                                        message = when (session.account.defaultLocale) { "ar" -> "حُوّل الانتظار إلى موعد فعلي.";  "en" -> "Waitlist entry converted into a real appointment."; "ff-CM" -> "Sahaa goonga sosaama e doggol fadotooɓe."; else -> "La liste d'attente a été convertie en rendez-vous réel." }
                                    }.onFailure { error = it.uiFailure(session.account.defaultLocale, UiFailure.CHANGE) }
                                }
                            },
                            enabled = waitReason.trim().length >= 3 && (waitDuration.toIntOrNull()?.let { it in 5..600 } == true),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(when (session.account.defaultLocale) { "ar" -> "إنشاء موعد وتحويل";  "en" -> "Create appointment and convert"; "ff-CM" -> "Sos sahaa e waylu"; else -> "Créer le rendez-vous et convertir" }) }
                    }
                    if (row.status == "open") {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    runCatching {
                                        repository.transitionManagementRecord(session.account.organizationId, siteId, row.id, "contacted", waitReason, session.account.memberId)
                                    }.onSuccess { waitReason = ""; message = when (session.account.defaultLocale) { "ar" -> "تم تسجيل التواصل مع العميل.";  "en" -> "Customer marked as contacted."; "ff-CM" -> "Maantaama ko jokkondiraama e soottotooɗo."; else -> "Client marqué comme contacté." } }
                                        .onFailure { error = it.uiFailure(session.account.defaultLocale, UiFailure.CHANGE) }
                                }
                            },
                            enabled = waitReason.trim().length >= 3,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(when (session.account.defaultLocale) { "ar" -> "تسجيل التواصل مع العميل";  "en" -> "Mark customer as contacted"; "ff-CM" -> "Maanto ko jokkondiraama e soottotooɗo"; else -> "Marquer le client comme contacté" }) }
                    }
                    if (row.status in setOf("open", "contacted")) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    runCatching {
                                        repository.transitionManagementRecord(session.account.organizationId, siteId, row.id, "cancelled", waitReason, session.account.memberId)
                                    }.onSuccess { waitReason = ""; message = when (session.account.defaultLocale) { "ar" -> "أُزيل القيد من قائمة الانتظار.";  "en" -> "Entry removed from waitlist."; "ff-CM" -> "Ittaama e doggol."; else -> "Entrée retirée de la liste." } }
                                        .onFailure { error = it.uiFailure(session.account.defaultLocale, UiFailure.CHANGE) }
                                }
                            },
                            enabled = waitReason.trim().length >= 3,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(when (session.account.defaultLocale) { "ar" -> "إزالة من قائمة الانتظار";  "en" -> "Remove from waitlist"; "ff-CM" -> "Ittu e doggol"; else -> "Retirer de la liste" }) }
                    }
                }
            }
        }
        if (!error.isNullOrBlank()) item { Text(error!!, color = MaterialTheme.colorScheme.error) }

    }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun CashLocalContent(
    modifier: Modifier,
    repository: NaxaServicesLocalRepository,
    session: AuthSession
) {
    val scope = rememberCoroutineScope()
    var siteId by rememberSaveable { mutableStateOf(session.account.activeSiteIds.firstOrNull().orEmpty()) }
    val siteDrafts=rememberSaveableStateHolder()
    siteDrafts.SaveableStateProvider(siteId) {
    val english=session.account.defaultLocale=="en"
    val siteName=session.account.activeSites.firstOrNull { it.id==siteId }?.name.orEmpty()


    val sessions by remember(siteId) { repository.dao.observeCashSessions(session.account.organizationId, siteId) }.collectAsState(initial = emptyList())
    val sales by remember(siteId) { repository.dao.observeSales(session.account.organizationId, siteId) }.collectAsState(initial = emptyList())
    val pressingOrders by remember(siteId) { repository.dao.observePressingOrders(session.account.organizationId, siteId) }.collectAsState(initial = emptyList())
    val stockItems by remember(siteId) { repository.dao.observeInventoryItems(session.account.organizationId, siteId) }.collectAsState(initial = emptyList())
    val stockValuations by remember(siteId) { repository.dao.observeInventoryValuations(session.account.organizationId, siteId) }.collectAsState(initial = emptyList())
    val pendingOutbox by repository.dao.observePendingOutboxCount(session.account.organizationId).collectAsState(initial = 0)
    val openSession = sessions.firstOrNull { it.status == "open" }
    val pressingCashDepositsForOpenSession = openSession?.let { active ->
        pressingOrders.filter {
            it.depositCashSessionId == active.id &&
                it.depositPaymentMethod == "cash" &&
                it.depositPaymentStatus == "confirmed"
        }.sumOf { it.depositXaf }
    } ?: 0L

    var selectedStockItemId by rememberSaveable { mutableStateOf("") }
    var saleStockQuantity by rememberSaveable { mutableStateOf("1") }
    val selectedStockItem = stockItems.firstOrNull { it.id == selectedStockItemId }
    val selectedStockValuation = selectedStockItem?.let { item -> stockValuations.firstOrNull { it.inventoryItemId == item.id } }
    val parsedStockSaleQuantity: Double = saleStockQuantity.replace(",", ".").toDoubleOrNull() ?: 0.0
    val linkedStockPrice = selectedStockValuation?.sellingPriceXaf ?: 0L
    val linkedStockTotal = (parsedStockSaleQuantity * linkedStockPrice.toDouble()).takeIf { it.isFinite() && it <= Long.MAX_VALUE.toDouble() }?.toLong() ?: 0L

    var registerId by rememberSaveable { mutableStateOf("") }
    var editedRegisterName by rememberSaveable { mutableStateOf<String?>(null) }
    val registerName = editedRegisterName ?: if(session.account.defaultLocale=="ar") "الصندوق الرئيسي" else if(english) "Main register" else "Caisse principale"
    var openingFloat by rememberSaveable { mutableStateOf("0") }
    var saleDescription by rememberSaveable { mutableStateOf("") }
    var saleTotal by rememberSaveable { mutableStateOf("") }
    var paymentMethod by rememberSaveable { mutableStateOf("cash") }
    var expenseCategory by rememberSaveable { mutableStateOf("") }
    var expenseDescription by rememberSaveable { mutableStateOf("") }
    var expenseAmount by rememberSaveable { mutableStateOf("") }
    var countedClose by rememberSaveable { mutableStateOf("") }
    var varianceReason by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var receiptSale by remember { mutableStateOf<LocalSale?>(null) }
    var busy by remember { mutableStateOf(false) }

    LazyColumn(modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.cash_local_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            AuthorizedSitePicker(session.account.activeSiteIds, siteId, session.account.activeSites.associate { it.id to (it.name + if (it.addressLabel.isBlank()) "" else " · " + it.addressLabel) }) { if(!busy) siteId = it }
            if (pendingOutbox > 0) LocalOnlyNotice(stringResource(R.string.outbox_pending_count, pendingOutbox))
        }
        if(openSession!=null) stickyHeader {
            Surface(Modifier.fillMaxWidth(),color=MaterialTheme.colorScheme.surface) {
                Column(Modifier.padding(vertical=8.dp)) {
                    Text(siteName,style=MaterialTheme.typography.labelMedium)
                    Text((if(session.account.defaultLocale=="ar") "إجمالي البيع  " else if(english) "Sale total  " else "Total de la vente  ")+
                        (cashAmount(saleTotal)?.let { localizedXaf(it,session.account.defaultLocale) } ?: "—"),
                        style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
                }
            }
        }
        if (openSession == null) {
            item {
                Box(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(vertical=8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(stringResource(R.string.cash_open_session_title), style = MaterialTheme.typography.titleLarge)
                        OutlinedTextField(registerId, { registerId = it.trim() }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.cash_register_id)) }, singleLine = true)
                        OutlinedTextField(registerName, { editedRegisterName = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.cash_register_name)) }, singleLine = true)
                        CashAmountField(openingFloat, { openingFloat=it }, stringResource(R.string.cash_opening_float), allowZero=true, enabled=!busy)
                        Button(
                            onClick = {
                                if (busy) return@Button
                                busy = true
                                scope.launch {
                                    error = null
                                    notice = null
                                    runCatching {
                                        repository.openCashSession(session.account.organizationId, siteId, registerId, registerName, requireNotNull(cashAmount(openingFloat)), session.account.memberId)
                                    }.onSuccess { notice = if(session.account.defaultLocale=="ar") "الصندوق مفتوح." else if(english) "Register open." else "Caisse ouverte." }
                                        .onFailure { error = it.uiFailure(session.account.defaultLocale, UiFailure.CHANGE) }
                                    busy = false
                                }
                            },
                            enabled = !busy && siteId in session.account.activeSiteIds && registerId.isNotBlank() && registerName.isNotBlank() && cashAmount(openingFloat) != null,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(stringResource(R.string.open_cash_session)) }
                    }
                }
            }
        } else {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.cash_session_open, openSession.registerName), fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.cash_opening_amount_xaf, openSession.openingFloatXaf))
                        Text(
                            (if(session.account.defaultLocale == "ar") "عربون الغسيل النقدي المؤكد في الوردية: " else if (session.account.defaultLocale == "en") "Confirmed pressing cash deposits in this session: " else "Acomptes pressing espèces confirmés sur cette session : ") +
                                pressingCashDepositsForOpenSession.toString() + " F",
                            color = MaterialTheme.colorScheme.secondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(localizedArabic("بيع حر أو صنف مرتبط بالمخزون","Vente libre ou article lié au stock","Direct sale or stock item","Jaaygol walla jawdi e stock"), fontWeight = FontWeight.SemiBold)
                        OutlinedButton(
                            onClick = {
                                selectedStockItemId = ""
                                saleStockQuantity = "1"
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (selectedStockItemId.isBlank()) "✓ Vente libre / prestation" else "Passer en vente libre / prestation") }
                        stockItems.forEach { item ->
                            OutlinedButton(
                                onClick = {
                                    selectedStockItemId = item.id
                                    saleDescription = item.name
                                    val valuation = stockValuations.firstOrNull { it.inventoryItemId == item.id }
                                    saleTotal = ((saleStockQuantity.replace(",", ".").toDoubleOrNull() ?: 1.0) * (valuation?.sellingPriceXaf ?: 0L)).toLong().takeIf { it > 0 }?.toString() ?: ""
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text((if (selectedStockItemId == item.id) "✓ " else "") + item.name + " · " + item.quantity + " " + item.unit)
                            }
                        }
                        if (selectedStockItem != null) {
                            OutlinedTextField(
                                saleStockQuantity,
                                {
                                    saleStockQuantity = it
                                    val q = it.replace(",", ".").toDoubleOrNull() ?: 0.0
                                    val amount = (q * linkedStockPrice.toDouble()).toLong()
                                    saleTotal = if (amount > 0L) amount.toString() else ""
                                },
                                Modifier.fillMaxWidth(),
                                label = { Text(localizedArabic("الكمية المباعة (","Quantité vendue (","Quantity sold (","Keewal jaayngal (") + selectedStockItem.unit + ")") },
                                singleLine = true
                            )
                            Text(localizedArabic("سعر الوحدة ","Prix unitaire : ","Unit price: ","Njoɓdi gootal : ") + linkedStockPrice + (if(session.account.defaultLocale=="ar") " فرنك CFA · المجموع " else if(english) " FCFA · Total " else " FCFA · Total calculé ") + linkedStockTotal + (if(session.account.defaultLocale=="ar") " فرنك CFA · المخزون " else if(english) " FCFA · In stock " else " FCFA · Stock disponible ") + selectedStockItem.quantity,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (selectedStockValuation == null || linkedStockPrice <= 0L) {
                                Text(localizedArabic("لا يوجد سعر بيع لهذا الصنف. حدّد قيمته في وحدة المخزون.","Aucun prix de vente configuré pour cet article. Enregistre sa valorisation dans le module Stock.","No sale price set for this item. Set its valuation in Inventory.","Alaa njoɓdi jaaygol jawdi ndii. Danndu njoɓdi e nokkuure jawdi."), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(localizedArabic("أدخل فقط المدفوعات المستلمة خارج التطبيق. يُسجّل البيع وخروج المخزون معًا.","Saisis uniquement les paiements déjà reçus hors application. La vente et la sortie de stock sont enregistrées ensemble.","Enter only payments already received outside the app. The sale and stock issue are recorded together.","Winndu tan ceede keɓaaɗe tawa aplikasiyoŋ alaa. Jaaygol e yaltugol jawdi ndanndetee gootum."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedTextField(saleDescription, { saleDescription = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.sale_description)) }, singleLine = true)
                        CashAmountField(saleTotal, { saleTotal=it }, stringResource(R.string.sale_total_xaf), allowZero=false, enabled=!busy && selectedStockItem==null)
                        Text(localizedArabic("طريقة الدفع","Moyen de paiement","Payment method","Feere yoɓgol"),style=MaterialTheme.typography.titleMedium)
                        listOf("cash","mobile_money").forEach { method ->
                            Row(Modifier.fillMaxWidth().selectable(
                                selected=paymentMethod==method, enabled=!busy,
                                role=androidx.compose.ui.semantics.Role.RadioButton,onClick={paymentMethod=method}
                            ).padding(vertical=13.dp),verticalAlignment=Alignment.CenterVertically) {
                                RadioButton(selected=paymentMethod==method,onClick=null,enabled=!busy)
                                Spacer(Modifier.width(12.dp))
                                Text(if(method=="cash") localizedArabic("نقدًا","Espèces","Cash","Ceede") else "Mobile Money")
                            }
                        }
                        if(paymentMethod=="mobile_money") Text(
                            if(session.account.defaultLocale=="ar") "تحقّق من الإيصال على هاتفك أولًا. لن يتم الاتصال بالمشغّل." else if(english) "Check the receipt on your phone first. The operator is not contacted."
                            else "Vérifiez d’abord la réception sur votre téléphone. L’application ne consulte pas l’opérateur.",
                            style=MaterialTheme.typography.bodySmall)
                        Button(
                            onClick = {
                                if (busy) return@Button
                                busy = true
                                scope.launch {
                                    error = null
                                    notice = null
                                    runCatching {
                                        repository.recordSale(
                                            session.account.organizationId,
                                            siteId,
                                            openSession.id,
                                            saleDescription,
                                            saleTotal.toLong(),
                                            paymentMethod,
                                            session.account.memberId,
                                            inventoryItemId = selectedStockItem?.id,
                                            stockQuantity = selectedStockItem?.let { saleStockQuantity.replace(",", ".").toDoubleOrNull() }
                                        )
                                    }.onSuccess { pair ->
                                        saleDescription = ""
                                        saleTotal = ""
                                        selectedStockItemId = ""
                                        saleStockQuantity = "1"
                                        receiptSale = pair.first
                                        notice = if (pair.first.status == "pending") {
                                            if(session.account.defaultLocale=="ar") "دفعة الهاتف بانتظار التأكيد." else if(english) "Mobile Money payment awaiting confirmation." else "Paiement Mobile Money en attente de confirmation."
                                        } else if(pair.first.paymentMethod=="mobile_money") {
                                            if(session.account.defaultLocale=="ar") "صُرّح باستلام دفعة الهاتف." else if(english) "Mobile Money receipt declared." else "Encaissement Mobile Money déclaré."
                                        } else {
                                            if (pair.first.inventoryItemId != null) {
                                                if(session.account.defaultLocale=="ar") "سُجّل الدفع وحُدّث المخزون." else if(english) "Payment recorded. Stock updated." else "Encaissement enregistré. Stock mis à jour."
                                            } else {
                                                if(session.account.defaultLocale=="ar") "سُجّل الدفع والإيصال جاهز." else if(english) "Payment recorded. Your receipt is ready." else "Encaissement enregistré. Votre reçu est prêt."
                                            }
                                        }
                                    }.onFailure { error = it.uiFailure(session.account.defaultLocale, UiFailure.SAVE) }
                                    busy = false
                                }
                            },
                            enabled = !busy &&
                                saleDescription.isNotBlank() &&
                                (cashAmount(saleTotal) ?: 0L) > 0 &&
                                paymentMethod in setOf("cash", "mobile_money") &&
                                (selectedStockItem == null || (
                                    linkedStockPrice > 0L &&
                                    saleStockQuantity.isNotBlank() &&
                                    parsedStockSaleQuantity > 0.0 &&
                                    parsedStockSaleQuantity <= selectedStockItem.quantity
                                )),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if(paymentMethod=="mobile_money") {
                                if(session.account.defaultLocale=="ar") "تسجيل دفعة هاتف مستلمة" else if(english) "Record Mobile Money received" else "Déclarer le règlement Mobile Money reçu"
                            } else stringResource(R.string.record_sale_local))
                        }
                        Divider()
                        Text(stringResource(R.string.cash_expense_title), fontWeight = FontWeight.Bold)
                        OutlinedTextField(expenseCategory, { expenseCategory = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.expense_category)) }, singleLine = true)
                        OutlinedTextField(expenseDescription, { expenseDescription = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.expense_description)) }, singleLine = true)
                        CashAmountField(expenseAmount, { expenseAmount=it }, stringResource(R.string.expense_amount_xaf), allowZero=false, enabled=!busy)
                        Button(
                            onClick = {
                                if (busy) return@Button
                                busy = true
                                scope.launch {
                                    error = null
                                    notice = null
                                    runCatching {
                                        repository.addExpense(session.account.organizationId, siteId, openSession.id, expenseCategory, expenseDescription, expenseAmount.toLong(), session.account.memberId)
                                    }.onSuccess { expenseCategory = ""; expenseDescription = ""; expenseAmount = ""; notice = if(session.account.defaultLocale=="ar") "سُجّل المصروف بانتظار التأكيد." else if(english) "Expense recorded, awaiting confirmation." else "Dépense enregistrée, en attente de confirmation." }
                                        .onFailure { error = it.uiFailure(session.account.defaultLocale, UiFailure.SAVE) }
                                    busy = false
                                }
                            },
                            enabled = !busy && expenseCategory.isNotBlank() && expenseDescription.isNotBlank() && (cashAmount(expenseAmount) ?: 0L) > 0,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(stringResource(R.string.record_expense_local)) }
                        Divider()
                        Text(stringResource(R.string.cash_close_title), fontWeight = FontWeight.Bold)
                        CashAmountField(countedClose, { countedClose=it }, stringResource(R.string.cash_counted_amount), allowZero=true, enabled=!busy)
                        OutlinedTextField(varianceReason, { varianceReason = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.cash_variance_reason)) }, minLines = 2)
                        Button(
                            onClick = {
                                if (busy) return@Button
                                busy = true
                                scope.launch {
                                    error = null
                                    notice = null
                                    runCatching {
                                        repository.closeCashSession(session.account.organizationId, siteId, openSession.id, countedClose.toLong(), varianceReason, session.account.memberId)
                                    }.onSuccess { notice = (if(session.account.defaultLocale=="ar") "سُجّل الإغلاق بانتظار التأكيد. الفرق " else if(english) "Closing recorded, awaiting confirmation. Difference " else "Clôture en attente de confirmation. Écart de ") + localizedXaf(it.varianceXaf ?: 0L,session.account.defaultLocale) }
                                        .onFailure { error = it.uiFailure(session.account.defaultLocale, UiFailure.CLOSE) }
                                    busy = false
                                }
                            },
                            enabled = !busy && (cashAmount(countedClose) ?: -1L) >= 0,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(stringResource(R.string.close_cash_session)) }
                    }
                }
            }
        }
        if (!error.isNullOrBlank()) item { Text(error!!, color = MaterialTheme.colorScheme.error) }
        if (!notice.isNullOrBlank()) item { Text(notice!!, color = MaterialTheme.colorScheme.secondary) }
        item { Text(stringResource(R.string.local_sales), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        if (sales.isEmpty()) item { Text(stringResource(R.string.no_local_sales), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        else items(sales, key={ "sale-"+it.id }) { sale ->
            var cancellationReason by rememberSaveable(sale.id) { mutableStateOf("") }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(sale.description, fontWeight = FontWeight.Bold)
                            Text(sale.saleNumber + " · " + paymentEvidence(sale.status,sale.paymentMethod,english),
                                color = if(sale.status=="pending") pendingInk() else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            if (sale.inventoryItemId != null && sale.stockQuantity != null) {
                                Text(localizedArabic("المخزون المرتبط ","Stock lié : ","Linked stock: ","Jawdi jokkondiraandi : ") + sale.stockQuantity + " unité(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { receiptSale = sale }) { Text(localizedArabic("إيصال","Reçu","Receipt","Heɓaama")) }
                            if(sale.status=="confirmed" && sale.totalXaf>0L)
                                DirectCard(repository,session,sale.orgId,sale.siteId,"sale:"+sale.id)
                        }
                        Text(sale.totalXaf.toString() + " F")
                    }
                    if (sale.paymentMethod == "mobile_money" && sale.status == "pending") {
                        Text(localizedArabic("الحجز ينتظر التأكيد. الأصناف محجوزة.","Réservation en attente de confirmation. Les articles sont réservés.","Awaiting confirmation. The items are reserved.","Nana fadi tabbitinol. Jawdi ndii suuɗaama."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        OutlinedTextField(
                            cancellationReason,
                            { cancellationReason = it },
                            Modifier.fillMaxWidth(),
                            label = { Text(localizedArabic("يلزم سبب لإلغاء البيع المعلّق","Motif obligatoire pour annuler la vente en attente","Reason required to cancel pending sale","Daliilu waajib ngam haaytude jaaygol fadotoongol")) },
                            minLines = 1
                        )
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    runCatching {
                                        repository.cancelPendingMobileMoneySale(
                                            session.account.organizationId,
                                            siteId,
                                            sale.id,
                                            cancellationReason,
                                            session.account.memberId
                                        )
                                    }.onSuccess {
                                        cancellationReason = ""
                                        notice = if(session.account.defaultLocale=="ar") "أُلغي البيع وأُتيحت الأصناف المحجوزة مجددًا." else if(english) "Sale cancelled. Reserved items are available again." else "Vente annulée. Les articles réservés sont de nouveau disponibles."
                                        error = null
                                    notice = null
                                    }.onFailure { error = it.uiFailure(session.account.defaultLocale, UiFailure.CHANGE) }
                                }
                            },
                            enabled = cancellationReason.trim().length >= 3,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(localizedArabic("إلغاء البيع المعلق عبر الهاتف","Annuler la vente Mobile Money en attente","Cancel pending Mobile Money sale","Haaytu jaaygol Mobile Money fadotoongol")) }
                    }
                }
            }
        }
    }
    receiptSale?.let { sale ->
        val current = sales.firstOrNull { it.id==sale.id && it.orgId==sale.orgId && it.siteId==sale.siteId } ?: sale
        if(current.siteId==siteId && current.orgId==session.account.organizationId) {
            CashReceiptActions(current, session) { receiptSale = null }
        }
    }
    }
}

@Composable
private fun OrganizationModeContent(
    modifier: Modifier,
    route: AppRoute,
    session: AuthSession
) {
    var mode by rememberSaveable { mutableStateOf("solo") }
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Spacer(Modifier.height(12.dp))
            Text(
                when (route) {
                    AppRoute.ORGANIZATION -> stringResource(R.string.organization_modes_title)
                    AppRoute.NETWORK -> stringResource(R.string.network_scope_title)
                    AppRoute.SITES -> stringResource(R.string.site_autonomy_title)
                    else -> stringResource(R.string.workstation_scope_title)
                },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(stringResource(R.string.organization_modes_desc), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (route == AppRoute.ORGANIZATION) {
            item {
                ArchitectureModeCard(
                    stringResource(R.string.mode_pme_title),
                    stringResource(R.string.mode_pme_desc),
                    selected = mode == "solo",
                    onClick = { mode = "solo" }
                )
            }
            item {
                ArchitectureModeCard(
                    stringResource(R.string.mode_manager_title),
                    stringResource(R.string.mode_manager_desc),
                    selected = mode == "single_site_multi_workstation",
                    onClick = { mode = "single_site_multi_workstation" }
                )
            }
            item {
                ArchitectureModeCard(
                    stringResource(R.string.mode_promoter_title),
                    stringResource(R.string.mode_promoter_desc),
                    selected = mode == "multi_site_network",
                    onClick = { mode = "multi_site_network" }
                )
            }
            item {
                Text(stringResource(R.string.structure_selection_preview), color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodySmall)
            }
        }
        if (route == AppRoute.NETWORK || route == AppRoute.SITES) {
            item {
                Text(stringResource(R.string.authorized_site_scope), fontWeight = FontWeight.Bold)
                if (session.account.activeSiteIds.isEmpty()) {
                    Text(stringResource(R.string.no_active_sites), color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    session.account.activeSiteIds.forEachIndexed { index, siteId ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(16.dp)) {
                            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text((index + 1).toString().padStart(2, '0'), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(stringResource(R.string.site_reference, index + 1), fontWeight = FontWeight.SemiBold)
                                    Text(siteId, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(stringResource(R.string.scope_authorized), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(18.dp)) {
                        Text(stringResource(R.string.network_non_mixing_title), fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.network_non_mixing_desc), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        if (route == AppRoute.WORKSTATIONS) {
            item {
                Text(stringResource(R.string.workstation_types_title), fontWeight = FontWeight.Bold)
                listOf(
                    R.string.workstation_hair,
                    R.string.workstation_pressing,
                    R.string.workstation_reception,
                    R.string.workstation_cash
                ).forEachIndexed { index, label ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(16.dp)) {
                        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(label), fontWeight = FontWeight.SemiBold)
                                Text(stringResource(R.string.workstation_not_created), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                            Text((index + 1).toString().padStart(2, '0'), color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
        item {
            Text(stringResource(R.string.organization_scope_safety), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun ArchitectureModeCard(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.Top) {
            Text(if (selected) "●" else "○", color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 13.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, fontWeight = FontWeight.Bold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TeamManagementContent(
    modifier: Modifier,
    api: AuthApi,
    session: AuthSession
) {
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    val assignableRoles = when (session.account.roleCode) {
        "promoter" -> listOf("network_manager", "site_manager", "cashier", "receptionist", "hair_stylist", "pressing_operator", "stock_manager", "accountant")
        "network_manager" -> listOf("site_manager", "cashier", "receptionist", "hair_stylist", "pressing_operator", "stock_manager", "accountant")
        "site_manager" -> listOf("cashier", "receptionist", "hair_stylist", "pressing_operator", "stock_manager", "accountant")
        else -> emptyList()
    }
    var role by rememberSaveable { mutableStateOf(assignableRoles.firstOrNull() ?: "cashier") }
    var roleMenuExpanded by remember { mutableStateOf(false) }
    var selectedSiteIds by rememberSaveable { mutableStateOf(session.account.activeSiteIds.take(1)) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var provisioned by remember { mutableStateOf<ProvisionedAccess?>(null) }

    val canSuspend = session.account.roleCode == "promoter" && !session.requirePasswordChange
    var staffRows by remember(session.account.memberId,session.deviceId,session.accessToken) { mutableStateOf<List<StaffAccessB1>>(emptyList()) }
    var staffLoaded by remember(session.account.memberId,session.deviceId,session.accessToken) { mutableStateOf(false) }
    var staffBusy by remember(session.account.memberId,session.deviceId,session.accessToken) { mutableStateOf(false) }
    var staffMessage by remember(session.account.memberId,session.deviceId,session.accessToken) { mutableStateOf("") }
    var staffTarget by remember(session.account.memberId,session.deviceId,session.accessToken) { mutableStateOf<StaffAccessB1?>(null) }

    fun loadStaff(){
        if(!canSuspend || staffBusy)return
        staffBusy=true;staffLoaded=false;staffRows=emptyList();staffTarget=null;staffMessage=""
        scope.launch {
            try {
                staffRows=api.listStaffB1(session.accessToken)
                staffLoaded=true
            } catch(e:CancellationException){throw e}
            catch(_:Exception){staffMessage=(if(session.account.defaultLocale=="ar") "القائمة غير متاحة. حدّثها قبل أي إجراء." else "Liste indisponible. Actualisez avant toute action.")}
            finally{staffBusy=false}
        }
    }

    LazyColumn(modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.team_access_admin_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.team_access_admin_desc), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.member_display_name)) }, singleLine = true)
                    OutlinedTextField(phone, { phone = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.member_phone_optional)) }, singleLine = true)
                    Box(Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { roleMenuExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = assignableRoles.isNotEmpty()
                        ) {
                            Text(localizedArabic("الدور المطلوب ","Rôle à attribuer : ","Role to assign: ","Golle suɓeteeɗe : ") + workspaceRole(role,session.account.defaultLocale=="en",session.account.defaultLocale=="ar"))
                        }
                        DropdownMenu(
                            expanded = roleMenuExpanded,
                            onDismissRequest = { roleMenuExpanded = false }
                        ) {
                            assignableRoles.forEach { value ->
                                DropdownMenuItem(
                                    text = { Text(workspaceRole(value,session.account.defaultLocale=="en",session.account.defaultLocale=="ar")) },
                                    onClick = { role = value; roleMenuExpanded = false }
                                )
                            }
                        }
                    }
                    if (assignableRoles.isEmpty()) {
                        Text(localizedArabic("لا يسمح دورك بإنشاء حسابات للعاملين.","Ton rôle ne permet pas de créer des comptes collaborateurs.","You are not authorized to create staff accounts.","A yamiraaka sosde konte golluɓe."), color = MaterialTheme.colorScheme.error)
                    }
                    Text(localizedArabic("تعيين نقاط البيع المصرح بها","Affectation aux points de vente autorisés","Assign authorized locations","Suɓo nokkuuji jaaygol yamiraaɗi"), fontWeight = FontWeight.SemiBold)
                    if (session.account.activeSiteIds.isEmpty()) {
                        Text(stringResource(R.string.no_active_sites), color = MaterialTheme.colorScheme.error)
                    } else {
                        session.account.activeSites.forEachIndexed { index, site ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = site.id in selectedSiteIds,
                                    onCheckedChange = { checked ->
                                        val updated = if (checked) (selectedSiteIds + site.id).distinct() else selectedSiteIds - site.id
                                        selectedSiteIds = updated
                                    }
                                )
                                Column {
                                    Text(site.name.ifBlank { stringResource(R.string.site_reference, index + 1) })
                                    Text(listOf(site.code, site.addressLabel).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    Text(localizedArabic("يمكن تعيين عدة نقاط بيع للعامل. يُفعّل الدخول إلى محطة محددة بعد تخصيص تصفية بياناتها.","Un collaborateur peut recevoir plusieurs points de vente. L’accès individuel à un poste précis sera activé après le filtrage dédié de ses données.","Staff can be assigned to multiple locations. Workstation-only access is not available yet.","Gollotooɗo waawi heɓde nokkuuji keewɗi. Naatugol e nokkuure golle wootere alaa tawo."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!error.isNullOrBlank()) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    Button(
                        onClick = {
                            scope.launch {
                                busy = true
                                error = null
                                provisioned = null
                                runCatching {
                                    api.provisionMember(
                                        accessToken = session.accessToken,
                                        displayName = name,
                                        roleCode = role,
                                        scopes = selectedSiteIds.map { ProvisionScope(it) },
                                        contactPhone = phone
                                    )
                                }.onSuccess {
                                    provisioned = it
                                    name = ""
                                    phone = ""
                                }.onFailure {
                                    error = it.uiFailure(session.account.defaultLocale, UiFailure.SAVE)
                                }
                                busy = false
                            }
                        },
                        enabled = !busy && assignableRoles.isNotEmpty() && name.isNotBlank() && selectedSiteIds.isNotEmpty() && role in assignableRoles,
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        else Text(stringResource(R.string.provision_member))
                    }
                }
            }
        }
        if(canSuspend){
            item {
                Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),shape=RoundedCornerShape(20.dp)){
                    Column(Modifier.fillMaxWidth().padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                        Text(localizedArabic("إدارة دخول العاملين","Gestion des accès collaborateurs","Staff access management","Toppitagol konte golluɓe"),fontWeight=FontWeight.Bold)
                        Text(localizedArabic("يمنع التعطيل الدخول ويحتفظ بالسجل.","La désactivation bloque les accès et conserve l’historique.","Suspension blocks access and preserves history.",""))
                        OutlinedButton(onClick={loadStaff()},enabled=!staffBusy,modifier=Modifier.fillMaxWidth()){Text(localizedArabic("تحميل العاملين","Charger les collaborateurs","Load staff",""))}
                        if(staffMessage.isNotBlank())Text(staffMessage)
                        if(staffLoaded&&staffRows.isEmpty())Text(localizedArabic("لا يوجد عاملون.","Aucun collaborateur.","No staff.",""))
                        staffRows.forEach { row ->
                            Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
                                Text(row.displayName,fontWeight=FontWeight.SemiBold)
                                Text(workspaceRole(row.roleCode,session.account.defaultLocale=="en",session.account.defaultLocale=="ar")+" · "+if(row.status=="active") localizedArabic("نشط","Actif","Active","Golle") else localizedArabic("معطّل","Désactivé","Suspended","Dartinaama"))
                                if(row.status=="active")OutlinedButton(onClick={staffTarget=row},enabled=!staffBusy&&staffTarget==null){Text(localizedArabic("تعطيل","Désactiver","Suspend",""))}
                            }
                        }
                        staffTarget?.let { target ->
                            Text(localizedArabic("تأكيد تعطيل ","Confirmer la désactivation de ","Deactivate ","Dartin ")+target.displayName+" ?")
                            Row {
                                TextButton(onClick={staffTarget=null},enabled=!staffBusy){Text(localizedArabic("إلغاء","Annuler","Cancel",""))}
                                Button(onClick={
                                    if(!staffBusy && staffLoaded && canSuspend && target.status=="active"){
                                        staffBusy=true;staffTarget=null;staffMessage=""
                                        scope.launch {
                                            try {
                                                api.suspendStaffB1(session.accessToken,target.id)
                                                staffRows=staffRows.map{if(it.id==target.id)it.copy(status="suspended")else it}
                                                staffMessage=(if(session.account.defaultLocale=="ar") "عُطّل الموظف وأُلغيت جلساته." else "Collaborateur désactivé. Sessions révoquées.")
                                            }catch(e:CancellationException){throw e}
                                            catch(_:Exception){staffRows=emptyList();staffLoaded=false;staffMessage=(if(session.account.defaultLocale=="ar") "لم يتأكد التعطيل. حدّث قبل إعادة المحاولة." else "Désactivation non confirmée. Actualisez avant toute nouvelle tentative.")}
                                            finally{staffBusy=false}
                                        }
                                    }
                                },enabled=!staffBusy){Text(localizedArabic("تأكيد","Confirmer","Confirm",""))}
                            }
                        }
                    }
                }
            }
        }
        if (provisioned != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.provisioned_credentials_title), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                        Text(stringResource(R.string.provisioned_login_id) + ": " + provisioned!!.loginId)
                        TemporaryCredential(provisioned!!.temporaryPassword)
                        Text(stringResource(R.string.provisioned_one_time_warning), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { provisioned = null }) { Text(stringResource(R.string.hide_credentials)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccessManagementContent(
    modifier: Modifier,
    api: AuthApi,
    session: AuthSession
) {
    val scope = rememberCoroutineScope()
    var received by remember(session.account.memberId) { mutableStateOf(false) }
    var requests by remember(session.account.memberId) { mutableStateOf<List<RecoveryRequestItem>>(emptyList()) }
    var selected by remember { mutableStateOf<RecoveryRequestItem?>(null) }
    var verificationMethod by rememberSaveable { mutableStateOf("Présence physique") }
    var verificationNote by rememberSaveable { mutableStateOf("") }
    var installationId by rememberSaveable { mutableStateOf("") }
    var accountId by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reset by remember { mutableStateOf<RecoveryReset?>(null) }

    fun reload() {
        received = false
        selected = null
        busy = true
        error = null
        scope.launch {
            runCatching { api.listRecoveryRequests(session.accessToken) }
                .onSuccess { requests = it; received = true }
                .onFailure { error = it.uiFailure(session.account.defaultLocale, UiFailure.LOAD) }
            busy = false
        }
    }
    LaunchedEffect(session.account.memberId) { reload() }

    LazyColumn(modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.recovery_queue_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.recovery_queue_desc), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(enabled = !busy, onClick = { reload() }) { Text(stringResource(R.string.refresh_queue)) }
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            }
            if (!error.isNullOrBlank()) Text(error!!, Modifier.testTag("recovery-list-error").semantics { liveRegion=LiveRegionMode.Assertive }, color = MaterialTheme.colorScheme.error)
        }
        if (BuildConfig.CENTRAL_BRIDGE_ENABLED) item { NativeSecurityBridge(session) }
        if (received && requests.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                    Text(stringResource(R.string.no_recovery_requests), Modifier.padding(18.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else if (received) {
            items(requests) { item ->
                Card(
                    onClick = { selected = item; reset = null },
                    colors = CardDefaults.cardColors(containerColor = if (selected?.id == item.id) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(item.displayName, fontWeight = FontWeight.Bold)
                        Text(item.loginId + " · " + item.roleCode, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodySmall)
                        Text(item.note.ifBlank { stringResource(R.string.no_recovery_note) }, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        Text(item.requestedAt, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        if (selected != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.verify_identity_title), fontWeight = FontWeight.Bold)
                        Text(selected!!.displayName + " · " + selected!!.loginId)
                        OutlinedTextField(verificationMethod, { verificationMethod = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.identity_check_method)) }, singleLine = true)
                        OutlinedTextField(verificationNote, { verificationNote = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.identity_check_note)) }, minLines = 3)
                        Button(
                            onClick = {
                                scope.launch {
                                    busy = true
                                    error = null
                                    runCatching {
                                        api.completeRecovery(session.accessToken, selected!!.id, verificationMethod, verificationNote)
                                    }.onSuccess {
                                        reset = it
                                        selected = null
                                        verificationNote = ""
                                        reload()
                                    }.onFailure { error = it.uiFailure(session.account.defaultLocale, UiFailure.CHANGE) }
                                    busy = false
                                }
                            },
                            enabled = !busy && verificationMethod.isNotBlank() && verificationNote.length >= 12,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(stringResource(R.string.complete_recovery)) }
                    }
                }
            }
        }
        if (reset != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.reset_credentials_title), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                        Text(stringResource(R.string.provisioned_login_id) + ": " + reset!!.loginId)
                        TemporaryCredential(reset!!.temporaryPassword)
                        Text(stringResource(R.string.provisioned_one_time_warning), style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { reset = null }) { Text(stringResource(R.string.hide_credentials)) }
                    }
                }
            }
        }
        item {
            Divider()
            Text(stringResource(R.string.revoke_device_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(accountId, { accountId = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.device_account_id_optional)) }, singleLine = true)
            OutlinedTextField(installationId, { installationId = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.device_installation_id)) }, singleLine = true)
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        runCatching { api.revokeDevice(session.accessToken, installationId, accountId.ifBlank { null }) }
                            .onSuccess { error = null; installationId = ""; accountId = "" }
                            .onFailure { error = it.uiFailure(session.account.defaultLocale, UiFailure.REVOKE) }
                        busy = false
                    }
                },
                enabled = !busy && installationId.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.revoke_device)) }
        }
    }
}

@Composable
private fun DashboardContent(
    modifier: Modifier,
    name: String,
    role: String,
    locale: String,
    activityProfile: String?,
    localRepository: NaxaServicesLocalRepository,
    session: AuthSession,
    onNavigate: (AppRoute) -> Unit,
    onLogout: () -> Unit,
    tourActive: Boolean,
    tourStep: Int,
    onTourNext: () -> Unit,
    onTourSkip: suspend () -> Unit,
    offlineLocal:Boolean
) {
    val dashboardContext = androidx.compose.ui.platform.LocalContext.current
    val syncApi = remember(dashboardContext) { AuthApi(dashboardContext) }
    val syncScope = rememberCoroutineScope()
    var syncBusy by remember { mutableStateOf(false) }
    var syncMessage by remember { mutableStateOf<String?>(null) }
    val syncEnabled = !offlineLocal && SupplierSyncCoordinator.isConfigured() && session.deviceId.isNotBlank()
    var hour by remember { mutableIntStateOf(Calendar.getInstance(java.util.TimeZone.getTimeZone("Africa/Douala")).get(Calendar.HOUR_OF_DAY)) }
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            val clock = Calendar.getInstance(java.util.TimeZone.getTimeZone("Africa/Douala"))
            hour = clock.get(Calendar.HOUR_OF_DAY)
            nowMillis = System.currentTimeMillis()
            delay(60_000L)
        }
    }
    val siteIds = session.account.activeSiteIds
    var siteId by rememberSaveable(session.account.organizationId) {
        mutableStateOf(siteIds.firstOrNull().orEmpty())
    }
    val dayStartMillis = remember(nowMillis) {
        Calendar.getInstance(java.util.TimeZone.getTimeZone("Africa/Douala")).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val salesToday = key(siteId,dayStartMillis) { remember(siteId, dayStartMillis, nowMillis) {
        localRepository.dao.observeSalesTotal(session.account.organizationId, siteId, dayStartMillis, nowMillis)
    }.collectAsState(initial = null).value }
    val expensesToday = key(siteId,dayStartMillis) { remember(siteId, dayStartMillis, nowMillis) {
        localRepository.dao.observeExpensesTotal(session.account.organizationId, siteId, dayStartMillis, nowMillis)
    }.collectAsState(initial = null).value }
    val appointmentsToday = key(siteId, dayStartMillis) {
        remember(siteId,dayStartMillis) {
            localRepository.dao.observeAppointmentCount(session.account.organizationId,siteId,
                dayStartMillis, AppointmentTime.endOfDayInclusive(dayStartMillis))
        }.collectAsState(initial = null).value
    }
    val pressingTicketsToday = key(siteId,dayStartMillis) {
        remember(siteId,dayStartMillis,nowMillis) {
            localRepository.dao.observePressingCount(session.account.organizationId,siteId,dayStartMillis,nowMillis)
        }.collectAsState(initial = null).value
    }
    val inventoryItems = key(siteId) {
        remember(siteId) { localRepository.dao.observeInventoryItems(session.account.organizationId, siteId) }
            .collectAsState(initial = null).value
    }
    val pendingOperations by localRepository.dao.observePendingOutboxCount(session.account.organizationId)
        .collectAsState(initial = 0)
    val remoteReviewCount by localRepository.dao.observeRemoteReviewCount(session.account.organizationId)
        .collectAsState(initial = 0)
    val remoteChangesNeedingReview by localRepository.dao.observeRemoteChangesNeedingReview(session.account.organizationId)
        .collectAsState(initial = emptyList())
    val lowStockCount = inventoryItems?.count { it.quantity <= it.reorderLevel }
    val siteLabels = session.account.activeSites.associate {
        it.id to (it.name + if (it.addressLabel.isBlank()) "" else " · " + it.addressLabel)
    }
    val dateLabel = remember(dayStartMillis,locale) {
        SimpleDateFormat("EEEE d MMMM", Locale.forLanguageTag(locale)).apply {
            timeZone = java.util.TimeZone.getTimeZone("Africa/Douala")
        }.format(Date(nowMillis))
    }
    val greeting = if(locale=="ar") {
        if(hour in 6..11) "صباح الخير، $name" else "مساء الخير، $name"
    } else if (locale == "ff-CM") {
        if (hour >= 18 || hour < 6) "Jam waali, $name" else "Jam weeti, $name"
    } else if (locale == "en") {
        when(hour) { in 6..11 -> "Good morning, $name"; in 12..17 -> "Good afternoon, $name"; else -> "Good evening, $name" }
    } else {
        if (hour >= 18 || hour < 6) "Bonsoir, $name" else "Bonjour, $name"
    }
    val motionAllowed=android.animation.ValueAnimator.areAnimatorsEnabled()
    val selectedSite=session.account.activeSiteIds.firstOrNull()
    val siteNotice by produceState<String?>(null,session.accessToken,selectedSite,offlineLocal,locale) {
        value=when {
            selectedSite==null->if(locale=="ar") "لا يوجد موقع نشط" else if(locale=="en") "No active site" else "Aucun site actif"
            role!="promoter" || offlineLocal->null
            else->try{
                if(syncApi.listWorkstations(session.accessToken,selectedSite).isEmpty())
                    if(locale=="ar") "لا توجد محطة عمل لهذا الموقع" else if(locale=="en") "No workstation for this site" else "Aucun poste pour ce site"
                else null
            }catch(e:kotlinx.coroutines.CancellationException){throw e}
            catch(_:Exception){if(locale=="ar") "تحقّق من محطات العمل المتاحة" else if(locale=="en")"Check workstation availability" else "Vérifiez les postes disponibles"}
        }
    }
    val dashboardList=rememberLazyListState()
    val destination=workspaceTabs(AppRoute.values().filter {
        canAccessConfiguredRoute(it,role,activityProfile) && (!offlineLocal || it in offlineLocalRoutes)
    }.toSet())[1]
    Box(modifier.fillMaxSize()) {
    LazyColumn(state=dashboardList,modifier=Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Spacer(Modifier.height(8.dp))
            AccessibilityControl()
            Spacer(Modifier.height(8.dp))
            siteNotice?.let { notice->
                Text(notice,Modifier.semantics{liveRegion=LiveRegionMode.Polite})
                if(role=="promoter")TextButton(onClick={onNavigate(if(selectedSite==null) AppRoute.SITES else AppRoute.WORKSTATIONS)}){
                    Text(if(selectedSite==null)stringResource(R.string.module_sites) else stringResource(R.string.module_workstations))
                } else Text(if(locale=="ar") "تواصل مع المسؤول" else if(locale=="en")"Contact your administrator" else "Contactez votre responsable")
            }
            Text(dateLabel.replaceFirstChar { it.titlecase() }, color=MaterialTheme.colorScheme.onSurfaceVariant,
                style=MaterialTheme.typography.labelLarge)
            Text(greeting,modifier=Modifier.semantics { heading() },style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
        }
        item {
            Box(Modifier.fillMaxWidth().heightIn(min=158.dp).clip(MaterialTheme.shapes.large).clickable { onNavigate(destination) }) {
                BusinessPhotoBackdrop(activity=activityProfile,modifier=Modifier.matchParentSize().graphicsLayer {
                    val offset=if(motionAllowed && dashboardList.firstVisibleItemIndex==1) dashboardList.firstVisibleItemScrollOffset else 0
                    scaleX=1.08f; scaleY=1.08f; translationY=(offset*.12f).coerceAtMost(size.height*.035f)
                })
                Column(Modifier.align(Alignment.BottomStart).fillMaxWidth()
                    .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent,Color(0xDF000000))))
                    .padding(start=18.dp,top=12.dp,bottom=18.dp,end=18.dp)) {
                    Box(Modifier.background(Color(0xCC0E1116), MaterialTheme.shapes.small).padding(horizontal=8.dp)) {
                        NaxaServicesWordmark()
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(tabTitle(destination,locale=="en",locale=="ar"),color=Color.White,
                        style=MaterialTheme.typography.headlineMedium)
                    if (destination == AppRoute.AGENDA && siteId in siteIds && appointmentsToday != null) {
                        Text((if(locale=="ar") "مواعيد اليوم" else if(locale=="en") "Appointments today" else "Rendez-vous du jour")+" · "+appointmentsToday,
                            color=Color.White,style=MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
        item {
            key(siteId) {
                Column(Modifier.fillMaxWidth().padding(vertical=12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(localizedArabic("نشاط اليوم","Activité du jour","Today's activity","Golle hannde"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    AuthorizedSitePicker(siteIds, siteId, siteLabels) { siteId = it }
                    if(siteId in siteIds && (canAccessConfiguredRoute(AppRoute.CASH,role,activityProfile) || canAccessConfiguredRoute(AppRoute.REPORTS,role,activityProfile))) {
                        if(salesToday==null || expensesToday==null) {
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                        } else {
                            if (salesToday >= 0L && expensesToday >= 0L && maxOf(salesToday,expensesToday)>0L) {
                                SiteComparison(salesToday,expensesToday,locale=="en")
                            } else {
                                Text(localizedArabic("الإيراد المسجّل","Chiffre d’affaires enregistré","Recorded revenue","Ceede jaaygol danndaaɗe"),style=MaterialTheme.typography.bodyMedium)
                                Text(localizedXaf(salesToday,locale),style=MaterialTheme.typography.headlineLarge,fontWeight=FontWeight.Bold)
                                DashboardMetricRow(if(locale=="ar") "المصروفات" else if(locale=="en") "Expenses" else "Dépenses",localizedXaf(expensesToday,locale))
                            }
                            DashboardMetricRow(if(locale=="ar") "الرصيد قبل تكاليف المخزون والمورّدين" else if(locale=="en") "Balance before inventory and supplier costs" else "Solde avant stock et fournisseurs",localizedXaf(salesToday-expensesToday,locale))
                        }
                    }
                    if (canAccessConfiguredRoute(AppRoute.AGENDA,role,activityProfile)) {
                        if (destination != AppRoute.AGENDA && appointmentsToday != null && siteId in siteIds) DashboardMetricRow(if(locale=="ar") "مواعيد اليوم" else if (locale == "en") "Appointments today" else "Rendez-vous du jour", appointmentsToday.toString())
                    }
                    if (siteId in siteIds && pressingTicketsToday != null && activityProfile=="pressing" && canAccessConfiguredRoute(AppRoute.PRESSING,role,activityProfile)) {
                        DashboardMetricRow(if(locale=="ar") "تذاكر الغسيل اليوم" else if (locale == "en") "Laundry tickets today" else "Tickets pressing du jour", pressingTicketsToday.toString())
                    }
                    if(siteId in siteIds && inventoryItems != null && canAccessConfiguredRoute(AppRoute.STOCK,role,activityProfile)) DashboardMetricRow(if(locale=="ar") "أصناف دون الحدّ الأدنى" else if (locale == "en") "Low-stock items" else "Articles sous seuil", lowStockCount.toString() + " / " + inventoryItems.size.toString())
                    HorizontalDivider()
                    DashboardMetricRow(if(locale=="ar") "عمليات محلية معلّقة" else if (locale == "en") "Pending local operations" else "Opérations locales en attente", pendingOperations.toString())
                    DashboardMetricRow(if(locale=="ar") "تغييرات واردة للمراجعة" else if (locale == "en") "Peer changes to review" else "Changements reçus à examiner", remoteReviewCount.toString())
                    if (remoteChangesNeedingReview.isNotEmpty()) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    if(locale=="ar") "قائمة مراجعة المزامنة" else if (locale == "en") "Synchronization review queue" else "File de revue de synchronisation",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                remoteChangesNeedingReview.forEach { change ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            change.actionCode + " · " + change.aggregateType + " / " + change.aggregateId.take(12),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            change.lastErrorCode ?: if(locale=="ar") "تجب المراجعة اليدوية" else if (locale == "en") "Manual review required" else "Revue manuelle requise",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    if(locale=="ar") "تُحفظ هذه التغييرات محليًا. عالج التعارض قبل الاعتماد على بيانات هذا الجهاز." else if (locale == "en") "These changes are retained locally and not silently discarded. Resolve the business conflict before relying on this device's view." else "Ces changements sont conservés localement et ne sont pas supprimés. Résous le conflit métier avant de te fier à la vue de cet appareil.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Button(
                        onClick = {
                            syncScope.launch {
                                syncBusy = true
                                syncMessage = null
                                try {
                                    val summary = runNaxaServicesSyncCycle(localRepository, syncApi, session)
                                    syncMessage = if(locale=="ar") "أُرسلت ${summary.outgoing.applied} · استُلمت ${summary.incomingApplied} · محظورة ${summary.outgoing.blocked} · مرفوضة ${summary.outgoing.rejected} · متبقية ${summary.outgoing.remaining}" else if (locale == "en") {
                                        "Sent: ${summary.outgoing.applied} · Received from peers: ${summary.incomingApplied} · Blocked: ${summary.outgoing.blocked} · Rejected: ${summary.outgoing.rejected} · Remaining: ${summary.outgoing.remaining}"
                                    } else {
                                        "Envoyées : ${summary.outgoing.applied} · Reçues des autres appareils : ${summary.incomingApplied} · Bloquées : ${summary.outgoing.blocked} · Rejetées : ${summary.outgoing.rejected} · Restantes : ${summary.outgoing.remaining}"
                                    }
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (failure: Exception) {
                                    syncMessage = failure.uiFailure(locale, UiFailure.SYNC)
                                } finally {
                                    syncBusy = false
                                }
                            }
                        },
                        enabled = syncEnabled && !syncBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (syncBusy) (if(locale=="ar") "جارٍ المزامنة…" else if (locale == "en") "Synchronizing…" else "Synchronisation…") else (if(locale=="ar") "زامن الآن" else if (locale == "en") "Synchronize now" else "Synchroniser maintenant"))
                    }
                    if (syncMessage != null) {
                        Text(syncMessage!!, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    if (!syncEnabled) {
                        Text(
                            if(locale=="ar") "التحديث غير متاح حاليًا." else if (locale == "en") "ERP sync remains disabled until the dedicated Famille NAXA endpoint and registered device are configured." else "L’actualisation est momentanément indisponible.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text(
                        if(locale == "ar") "أرقام الموقع المتاحة بما فيها العمليات المعلّقة." else if (locale == "en")
                            "Available figures for this location, including operations pending confirmation."
                        else
                            "Chiffres disponibles pour ce point de vente, y compris les opérations en attente de confirmation.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        if (!offlineLocal && BuildConfig.BRIEFING_ENABLED) { item { DailyBriefingCard(session, siteId) } }
        if (!offlineLocal && BuildConfig.MEETINGS_ENABLED && rosterAvailable(session.account.businessMode)) { item { InternalMeetingsCard(session, siteId) } }
        if (!offlineLocal && BuildConfig.ROSTER_ENABLED && rosterAvailable(session.account.businessMode)) {
            item { StaffRosterCard(session, siteId) }
        }
        item {
            Text(stringResource(R.string.quick_actions), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        items(visibleModuleSpecs(role, activityProfile).map { it.route }.filter { !offlineLocal || it in offlineLocalRoutes }
            .filter { it !in setOf(AppRoute.NETWORK, AppRoute.SITES, AppRoute.WORKSTATIONS, AppRoute.ORGANIZATION, AppRoute.SECURITY, AppRoute.SETTINGS, AppRoute.HELP, AppRoute.PROFILE, AppRoute.APPEARANCE, AppRoute.LIVECHAT, AppRoute.SUBSCRIPTIONS, AppRoute.TAXES, AppRoute.AI_INSIGHTS) }
            .distinct().take(8)) { target ->
            val spec = modules.firstOrNull { it.route == target }
            if (spec != null) {
                Column(Modifier.fillMaxWidth().clickable { onNavigate(target) }) {
                    Row(Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(spec.title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(stringResource(spec.description), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        item {
            TextButton(onClick = { onNavigate(AppRoute.MENU) }) { Text(stringResource(R.string.nav_more)) }
            if (!offlineLocal) TextButton(onClick = { onNavigate(AppRoute.PROFILE) }) { Text(localizedArabic("ملفي الشخصي","Mon profil","My profile","Humpito am")) }
            if (!offlineLocal && canAccessRoute(AppRoute.NETWORK, role)) {
                TextButton(onClick = { onNavigate(AppRoute.NETWORK) }) { Text(stringResource(R.string.network_overview)) }
            }
            if (!offlineLocal && canAccessRoute(AppRoute.SECURITY, role)) {
                TextButton(onClick = { onNavigate(AppRoute.SECURITY) }) { Text(stringResource(R.string.security_devices)) }
            }
            TextButton(onClick = onLogout) { Text(stringResource(R.string.sign_out)) }
            Spacer(Modifier.height(18.dp))
        }
    }
    if (tourActive) {
        FirstUseTourContent(locale, tourStep, onTourNext, onTourSkip)
    }
    }
}

internal fun localizedXaf(amount:Long,tag:String):String =
    if(tag=="ar") java.text.NumberFormat.getIntegerInstance(Locale.forLanguageTag(tag)).format(amount)+" فرنك CFA" else dashboardXaf(amount)

private fun dashboardXaf(amount: Long): String =
    "%,d FCFA".format(amount).replace(',', ' ')

@Composable
private fun DashboardMetricRow(label: String, value: String) {
    if (value.length > 13 || androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.25f) {
        Column(Modifier.fillMaxWidth().padding(vertical=4.dp)) {
            Text(label, color=MaterialTheme.colorScheme.onSurfaceVariant, style=MaterialTheme.typography.bodyMedium)
            Text(value, style=MaterialTheme.typography.titleMedium)
        }
        return
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 36.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        if(value.toIntOrNull()!=null) CountValue(value.toInt())
        else Text(value, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun ModuleContent(modifier: Modifier, spec: ModuleSpec, onNavigate: (AppRoute) -> Unit) {
    var formOpen by remember(spec.route) { mutableStateOf(false) }
    var entry by remember(spec.route) { mutableStateOf("") }
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Spacer(Modifier.height(12.dp))
            Text(stringResource(spec.title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(stringResource(spec.description), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Text(stringResource(R.string.module_status_title), fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.module_status_pending), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.no_synced_data), color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        item { Text(stringResource(R.string.available_workflows), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(spec.actions) { action ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(16.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(action), modifier = Modifier.weight(1f))
                }
            }
        }
        item {
            Button(onClick = { formOpen = true }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text(stringResource(spec.actions.firstOrNull() ?: R.string.action_create))
            }
            TextButton(onClick = { onNavigate(AppRoute.DASHBOARD) }) { Text(stringResource(R.string.back_dashboard)) }
            Spacer(Modifier.height(16.dp))
        }
    }
    if (formOpen) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { formOpen = false },
            title = { Text(stringResource(R.string.form_prepare_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.form_prepare_explainer), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(entry, { entry = it }, label = { Text(stringResource(R.string.form_reference)) }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = { formOpen = false; entry = "" }) { Text(stringResource(R.string.close)) }
            },
            dismissButton = {
                TextButton(onClick = { formOpen = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun ModuleMenu(modifier: Modifier, roleCode: String, activityProfile: String?, onNavigate: (AppRoute) -> Unit, onLogout: () -> Unit,offlineLocal:Boolean) {
    val visibleModules = visibleModuleSpecs(roleCode, activityProfile).filter { !offlineLocal || it.route in offlineLocalRoutes }
    val context = androidx.compose.ui.platform.LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    val results = visibleModules.filter { spec ->
        // Search only permitted modules, including the destination's own title.
        val description = context.getString(spec.description)
        val index = if (spec.route == AppRoute.STOCK) {
            when (context.resources.configuration.locales[0].language) {
                "ar" -> "$description المخزون"
                "en" -> "$description Inventory stock"
                else -> "$description Stocks et consommables"
            }
        } else description
        matchesModule(query, context.getString(spec.title), index)
    }
    val groups = listOf(
        localizedArabic("عند المنضدة","Au comptoir","Front desk","Golle") to setOf(AppRoute.AGENDA, AppRoute.CUSTOMERS,
            AppRoute.PRESSING, AppRoute.WORK_ORDERS, AppRoute.SERVICES, AppRoute.CUSTOMER_PROMOTIONS),
        localizedArabic("الحسابات والمخزون","Comptes et stocks","Money and stock","Ceede") to setOf(AppRoute.CASH, AppRoute.BILLING,
            AppRoute.PURCHASES, AppRoute.STOCK, AppRoute.CHARGES, AppRoute.TAXES),
        localizedArabic("الفريق والنتائج","Équipe et résultats","Team and results","Gollotooɓe") to setOf(AppRoute.REPORTS,
            AppRoute.AI_INSIGHTS, AppRoute.OBJECTIVES, AppRoute.NETWORK, AppRoute.TEAM, AppRoute.TEAM_PERFORMANCE),
        localizedArabic("المؤسسة والدخول","Organisation et accès","Organization and access","Fedde") to setOf(AppRoute.ORGANIZATION,
            AppRoute.SITES, AppRoute.WORKSTATIONS, AppRoute.LOCAL_SITES, AppRoute.SECURITY, AppRoute.SUBSCRIPTIONS)
    )
    val other = localizedArabic("الحساب والمساعدة","Compte et aide","Account and help","Ballal")
    val sections = results.groupBy { spec -> groups.firstOrNull { spec.route in it.second }?.first ?: other }
    val menuState = rememberLazyListState()
    LazyColumn(modifier.testTag("ns-module-menu").fillMaxSize().padding(horizontal = 20.dp),
        state=menuState, contentPadding=PaddingValues(vertical=12.dp)) {
        item("search") {
            val titleFocus=remember { FocusRequester() }
            val keyboard=androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
            Text(stringResource(R.string.all_modules),Modifier.focusRequester(titleFocus).focusable().semantics { heading() },
                style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(value=query, onValueChange={ query=it }, singleLine=true,
                keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),keyboardActions=KeyboardActions(onSearch={
                    keyboard?.hide()
                    titleFocus.requestFocus()
                }),
                modifier=Modifier.fillMaxWidth().testTag("ns-module-search"),
                label={ Text(localizedArabic("البحث عن نشاط","Rechercher une activité","Find a task","Yiylo")) },
                trailingIcon = if (query.isEmpty()) null else ({
                    TextButton(onClick={query=""}) { Text(localizedArabic("مسح","Effacer","Clear","Momtu")) }
                }))
        }
        if(results.isEmpty()) item("empty") {
            Text(localizedArabic("لا نتائج. جرّب كلمة أخرى.","Aucun résultat. Essayez un autre mot.","No results. Try another word.","Alaa ko yiytaa."),
                modifier=Modifier.padding(vertical=22.dp))
        }
        for (section in groups.map { it.first } + other) {
            val entries=sections[section] ?: continue
            item("section-"+section) {
                Text(section,style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier=Modifier.padding(top=24.dp,bottom=8.dp))
                HorizontalDivider()
            }
            items(entries, key={ "module-"+it.route.name }) { spec ->
                Column(Modifier.fillMaxWidth().testTag("ns-module-"+spec.route.name)
                    .clickable { onNavigate(spec.route) }.heightIn(min=56.dp).padding(vertical=13.dp)) {
                    Text(stringResource(spec.title),style=MaterialTheme.typography.titleMedium)
                    Text(stringResource(spec.description), color=MaterialTheme.colorScheme.onSurfaceVariant,
                        style=MaterialTheme.typography.bodyMedium)
                }
                HorizontalDivider()
            }
        }
        item("exit") {
            TextButton(onClick=onLogout) { Text(stringResource(R.string.sign_out)) }
        }
    }
}

internal fun matchesModule(query: String, title: String, description: String): Boolean {
    if(query.isBlank()) return true
    fun key(s: String) = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT)
    val words = key("$title $description")
    return key(query.trim()).split(Regex("\\s+")).all { it in words }
}

@Composable
private fun ServiceLookup(
    text:String, change:(String)->Unit, hint:String,
    filtered:Boolean, filter:(Boolean)->Unit, caption:String, count:Int
) {
    val focus=LocalFocusManager.current
    Column(Modifier.fillMaxWidth()) {
        OutlinedTextField(text, change, Modifier.fillMaxWidth().testTag("ns-lookup"), singleLine=true,
            keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),
            keyboardActions=KeyboardActions(onSearch={ focus.clearFocus() }),
            label={Text(hint)}, trailingIcon=if(text.isBlank()) null else ({
                TextButton(onClick={ change("") }) { Text(localizedArabic("مسح","Effacer","Clear","Momtu")) }
            }))
        Row(Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("ns-lookup-filter").toggleable(filtered,role=Role.Checkbox,onValueChange={ value -> focus.clearFocus(); filter(value) }),
            verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Checkbox(checked=filtered,onCheckedChange=null)
            Text(caption,Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium)
            CountValue(count)
        }
    }
}

internal fun cashAmount(text: String): Long? =
    text.takeIf { it.isNotEmpty() && it.all { ch -> ch in '0'..'9' } }?.toLongOrNull()

@Composable
private fun CashAmountField(
    value:String, update:(String)->Unit, label:String, allowZero:Boolean, enabled:Boolean
) {
    val number = cashAmount(value)
    val invalid = value.isNotEmpty() && (number==null || (!allowZero && number==0L))
    OutlinedTextField(value,update,Modifier.fillMaxWidth(),enabled=enabled,
        label={ Text(label) },singleLine=true,isError=invalid,
        keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),
        supportingText=if(!invalid) null else ({
            Text(if(allowZero) localizedArabic("أدخل صفرًا أو مبلغًا صحيحًا بالفرنك الإفريقي.","Saisissez 0 ou un montant entier en FCFA.","Enter 0 or a whole FCFA amount.","Naɓɓu 0 walla ceede FCFA.")
                else localizedArabic("أدخل عددًا صحيحًا موجبًا بالفرنك الإفريقي.","Saisissez un montant entier supérieur à 0 en FCFA.","Enter a whole FCFA amount above 0.","Naɓɓu ceede FCFA ɓurɗe 0."))
        }))
}
