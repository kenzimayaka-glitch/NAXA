package cm.naxa.mynaxa

import android.app.*
import android.content.*
import android.graphics.BitmapFactory
import android.os.Build
import android.os.SystemClock
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.google.android.gms.tasks.Tasks
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject

internal typealias NoticeCall = (JSONObject) -> JSONObject

internal class StaffNotices(
    val app: Context, val deadline: Long, val sender: String,
    private val call: NoticeCall, val lang: String
) {
    companion object {
        val current = AtomicReference<StaffNotices?>()
        val categories = linkedMapOf(
            "mandats" to listOf("Mandats","Mandates","التفويضات"),
            "dossiers" to listOf("Dossiers","Cases","الملفات"),
            "pilotage" to listOf("Indicateurs","Metrics","المؤشرات"),
            "support" to listOf("Assistance","Support","الدعم"),
            "commercial" to listOf("Contrats","Contracts","العقود"),
            "finances" to listOf("Rapprochements","Reconciliation","المطابقة"))
        val screens = mapOf("mandats" to "affectations","dossiers" to "demandes",
            "pilotage" to "indicateurs","support" to "tickets","commercial" to "contrats",
            "finances" to "rapprochements")
        private val handle = Regex("[a-f0-9]{32}")
        const val tag = "staff.v1"
        fun clear(app: Context) {
            val manager = app.getSystemService(NotificationManager::class.java)
            manager.activeNotifications.filter { it.tag == tag }.forEach { manager.cancel(tag, it.id) }
        }
    }
    private val manager = app.getSystemService(NotificationManager::class.java)
    val installation = UUID.randomUUID().toString().replace("-","")
    private val allowed = AtomicReference<Set<String>>(emptySet())
    private val displayed = mutableMapOf<String,Pair<String, Long>>()
    private val seen = mutableSetOf<String>()
    val pending = MutableStateFlow<String?>(null)
    private val index get() = when(lang) { "ar" -> 2; "en" -> 1; else -> 0 }
    fun ready() = current.get() === this && SystemClock.elapsedRealtime() < deadline &&
        manager.areNotificationsEnabled()
    fun accepts(category: String): Boolean = ready() && category in allowed.get() &&
        (manager.getNotificationChannel("$tag.$category")?.importance ?: 0) > 0
    private fun request(action: String) = JSONObject().put("action",action).put("installation",installation)
    fun register(token: String, choices: Set<String>): Boolean {
        if (!ready() || choices.isEmpty() || !categories.keys.containsAll(choices)) return false
        val enabled = choices.filter { category ->
            val id = "$tag.$category"
            manager.createNotificationChannel(NotificationChannel(id,categories.getValue(category)[index],
                NotificationManager.IMPORTANCE_DEFAULT).apply { lockscreenVisibility = Notification.VISIBILITY_PRIVATE })
            manager.getNotificationChannel(id)?.importance != NotificationManager.IMPORTANCE_NONE
        }.toSet()
        if (enabled.isEmpty()) return false
        val result = call(request("register").put("token",token).put("categories",JSONArray(enabled)))
        if (!ready() || result.opt("ok") != true) return false
        allowed.set(enabled)
        return true
    }
    fun rotate(token: String) {
        val choices = allowed.getAndSet(emptySet())
        if (choices.isNotEmpty() && !runCatching { register(token,choices) }.getOrDefault(false)) close()
    }
    @Synchronized fun close() {
        allowed.set(emptySet())
        pending.value = null
        displayed.clear()
        if (current.compareAndSet(this,null)) clear(app)
    }
    fun revoke() {
        close()
        runCatching { call(request("revoke")) }
    }
    fun receive(origin: String?, data: Map<String,String>): Boolean {
        val id = data["notice"] ?: return false
        if (origin != sender || sender.isBlank() || data.keys != setOf("v","notice") ||
            data["v"] != "1" || !handle.matches(id) || !ready() || allowed.get().isEmpty()) return false
        synchronized(this) { if (id in seen || seen.size >= 300) return false }
        val start = SystemClock.elapsedRealtime()
        val result = call(request("display").put("notice",id))
        val category = result.opt("category") as? String ?: return false
        val ttl = result.opt("remaining") as? Int ?: return false
        if (ttl !in 1..43200 || result.opt("ok") != true || !accepts(category)) return false
        val until = minOf(deadline,start+ttl*1000L)
        synchronized(this) {
            val left = until-SystemClock.elapsedRealtime()
            if (left <= 0L || !accepts(category) || !seen.add(id)) return false
            val intent = Intent(app,NoticeEntry::class.java).setAction(id).putExtra("instance",installation)
            val pi = PendingIntent.getActivity(app,0,intent,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT)
            val label = app.getString(R.string.app_name)
            val line = listOf("Ouvrir l’espace sécurisé","Open secure workspace","فتح المساحة الآمنة")[index]
            fun builder() = Notification.Builder(app,"$tag.$category")
                .setSmallIcon(R.drawable.ic_staff_notice).setContentTitle(label).setContentText(line)
                .setTimeoutAfter(left).setOnlyAlertOnce(true).setShowWhen(false)
            val note = builder().setLargeIcon(BitmapFactory.decodeResource(app.resources,R.drawable.my_naxa_official))
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setPublicVersion(builder().build()).setContentIntent(pi).setAutoCancel(true).build()
            displayed[id] = category to until
            manager.notify(tag,seen.size,note)
            return true
        }
    }
    @Synchronized fun queue(id: String?, instance: String?): Boolean {
        if (instance != installation || id == null || !ready() || id !in displayed) return false
        pending.value = id
        return true
    }
    fun open(id: String): String? {
        val (category,until) = synchronized(this) { displayed.remove(id) } ?: return null
        if (!accepts(category) || SystemClock.elapsedRealtime() >= until) return null
        val r = call(request("open").put("notice",id))
        if (!accepts(category) || SystemClock.elapsedRealtime() >= until || r.opt("ok") != true ||
            r.opt("category") != category || r.opt("screen") != screens[category]) return null
        return screens[category]
    }
}

class NoticeEntry : Activity() {
    override fun onCreate(state: android.os.Bundle?) {
        super.onCreate(state)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        if (StaffNotices.current.get()?.queue(intent.action,intent.getStringExtra("instance")) == true)
            startActivity(Intent(this,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
        finish()
    }
}

class StaffFirebaseService : FirebaseMessagingService() {
    override fun handleIntent(intent: Intent) {
        // Never let a mixed payload trigger an automatic background notification.
        if (intent.extras?.keySet()?.any { it.startsWith("gcm.n.") || it.startsWith("gcm.notification.") } == true) return
        super.handleIntent(intent)
    }
    override fun onMessageReceived(message: RemoteMessage) {
        if (message.notification == null) runCatching { StaffNotices.current.get()?.receive(message.from,message.data) }
    }
    override fun onNewToken(token: String) { StaffNotices.current.get()?.rotate(token) }
}

internal object StaffFirebase {
    private val lock = Any()
    val configured get() = BuildConfig.MN_SENDER.isNotEmpty()
    fun enable(channel: StaffNotices, selected: Set<String>): Boolean = synchronized(lock) {
        if (!configured || !channel.ready()) return false
        if (FirebaseApp.getApps(channel.app).none { it.name == FirebaseApp.DEFAULT_APP_NAME })
            FirebaseApp.initializeApp(channel.app,FirebaseOptions.Builder().setApplicationId(BuildConfig.MN_APP)
                .setApiKey(BuildConfig.MN_KEY).setProjectId(BuildConfig.MN_PROJECT)
                .setGcmSenderId(BuildConfig.MN_SENDER).build())
        val messaging = FirebaseMessaging.getInstance()
        messaging.isAutoInitEnabled = false
        val token = Tasks.await(messaging.token,15,TimeUnit.SECONDS)
        channel.register(token,selected)
    }
    fun stop(channel: StaffNotices) {
        channel.close()
        CoroutineScope(Dispatchers.IO).launch {
            channel.revoke()
            synchronized(lock) {
                if (configured && StaffNotices.current.get()==null) runCatching {
                    val messaging = FirebaseMessaging.getInstance()
                    messaging.isAutoInitEnabled = false
                    Tasks.await(messaging.deleteToken(),10,TimeUnit.SECONDS)
                }
            }
        }
    }
}
