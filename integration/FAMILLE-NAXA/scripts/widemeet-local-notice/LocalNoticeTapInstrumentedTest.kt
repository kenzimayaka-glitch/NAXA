package cm.naxa.widemeet

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.firebase.messaging.RemoteMessage
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/**
 * Offline test of the production service callback and SystemUI. The authenticated API,
 * prior consent and message are fixtures. No FCM credentials or delivery claim.
 */
@RunWith(AndroidJUnit4::class)
class LocalNoticeTapInstrumentedTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val runner get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = runner.targetContext

    private fun hasTag(s: String) = ui.onAllNodesWithTag(s).fetchSemanticsNodes().isNotEmpty()
    private fun hasTextNode(s: String) = ui.onAllNodesWithText(s).fetchSemanticsNodes().isNotEmpty()

    private fun login() {
        ui.onNodeWithTag("wm-login").performScrollTo().performClick()
        ui.waitUntil(12_000) { hasTag("wm-signin-submit") }
        val fields = ui.onAllNodes(hasSetTextAction())
        fields.assertCountEquals(2)
        fields[0].performScrollTo().performTextInput("WM-QAONLY01")
        fields[1].performScrollTo().performTextInput("DisposableTestOnly")
        ui.onNodeWithTag("wm-signin-submit").performScrollTo().performClick()
    }

    private fun fixture(): JSONObject {
        val c = URL("https://127.0.0.1:18283/seed").openConnection() as HttpsURLConnection
        try {
            c.requestMethod = "POST"
            c.instanceFollowRedirects = false
            c.connectTimeout = 10_000
            c.readTimeout = 10_000
            c.doOutput = true
            c.setRequestProperty("Content-Type","application/json")
            c.outputStream.use { it.write(JSONObject().put("app_id","WIDEMEET")
                .toString().toByteArray(Charsets.UTF_8)) }
            assertEquals(200, c.responseCode)
            return JSONObject(c.inputStream.bufferedReader().use { it.readText() })
        } finally { c.disconnect() }
    }

    private fun service(): WideMeetMessagingService {
        // Use only the documented ContextWrapper lifecycle hook for this test instance.
        // Neither the production callback nor its guards are replaced.
        val instance = WideMeetMessagingService()
        val attach = android.content.ContextWrapper::class.java.getDeclaredMethod(
            "attachBaseContext", Context::class.java)
        attach.isAccessible = true
        attach.invoke(instance, context.applicationContext)
        return instance
    }

    private fun tapNotification() {
        val automation = runner.uiAutomation
        ParcelFileDescriptor.AutoCloseInputStream(
            automation.executeShellCommand("cmd statusbar expand-notifications")
        ).use { it.readBytes() }
        val until = SystemClock.elapsedRealtime() + 20_000
        while (SystemClock.elapsedRealtime() < until) {
            val root = automation.rootInActiveWindow
            val texts = root?.findAccessibilityNodeInfosByText("Nouvelle notification").orEmpty()
            for (text in texts) {
                if (root?.packageName?.toString() != "com.android.systemui") continue
                var node: AccessibilityNodeInfo? = text
                while (node != null) {
                    if (node.isClickable && node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return
                    node = node.parent
                }
            }
            SystemClock.sleep(300)
        }
        throw AssertionError("SystemUI did not expose the WideMeet notification")
    }

    @Test fun syntheticCallbackRoutesSystemTapAndRespectsLocalRevocation() {
        var phase = "configuration"
        val manager = context.getSystemService(NotificationManager::class.java)
        val prefs = context.getSharedPreferences("wm-push-consent", Context.MODE_PRIVATE)
        try {
            assertTrue(BuildConfig.DEBUG && BuildConfig.WIDEMEET_PUSH_ENABLED && BuildConfig.WIDEMEET_NOTICES_ENABLED)
            assertEquals("https://127.0.0.1:18283/widemeet-auth", BuildConfig.WIDEMEET_AUTH_URL)
            val meta = requireNotNull(context.packageManager.getApplicationInfo(
                context.packageName, android.content.pm.PackageManager.GET_META_DATA).metaData)
            for (key in listOf("firebase_messaging_auto_init_enabled","firebase_messaging_installation_id_enabled")) {
                assertTrue(meta.containsKey(key))
                assertFalse(meta.getBoolean(key,true))
            }
            assertFalse(prefs.getBoolean("device-enabled",false))
            manager.cancelAll()
            phase = "login"
            login()
            ui.waitUntil(20_000) { hasTextNode("Espace de recette") }
            phase = "fixture"
            val data = fixture()
            val id = data.getString("id")
            val scope = data.getString("scope")
            assertTrue(canonicalNoticeId(id))
            val api = service()
            val synthetic = RemoteMessage.Builder("fixture@localhost")
                .addData("app_id","WIDEMEET").addData("notification_id",id).build()
            phase = "refuse-before-consent"
            api.onMessageReceived(synthetic)
            assertFalse(manager.activeNotifications.any { it.tag == id })
            assertTrue(prefs.edit().putBoolean("device-enabled",true).putBoolean(scope,true).commit())
            phase = "post"
            api.onMessageReceived(synthetic)
            ui.waitUntil(10_000) {
                manager.activeNotifications.any {
                    it.tag == id && it.id == 1 && it.notification.channelId == "widemeet-notices" &&
                    it.notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() == "WideMeet" &&
                    it.notification.contentIntent?.creatorPackage == context.packageName
                }
            }
            phase = "tap"
            tapNotification()
            phase = "resume"
            val title = "Salle autorisée WideMeet"
            ui.waitUntil(25_000) { hasTag("wm-login") || hasTextNode(title) }
            // A separate private launcher alias may require signing in again.
            if (hasTag("wm-login")) login()
            phase = "room"
            ui.waitUntil(30_000) { hasTextNode(title) }
            ui.onNodeWithTag("wm-tab-1").assertIsSelected()
            ui.onNodeWithText(title).performScrollTo().assertIsDisplayed()
            ui.onNodeWithText("Autre salle WideMeet").assertDoesNotExist()
            phase = "revoke"
            disableLocalPush(context,scope)
            assertFalse(prefs.getBoolean("device-enabled",true))
            assertFalse(prefs.getBoolean(scope,true))
            ui.waitUntil(5_000) { manager.activeNotifications.none { it.tag == id } }
            api.onMessageReceived(synthetic)
            SystemClock.sleep(1_000)
            assertFalse(manager.activeNotifications.any { it.tag == id })
        } catch (e: Throwable) {
            throw AssertionError("WM_LOCAL_FAIL stage=" + phase + " type=" + e.javaClass.simpleName)
        } finally {
            manager.cancelAll()
            prefs.edit().clear().commit()
        }
    }
}
