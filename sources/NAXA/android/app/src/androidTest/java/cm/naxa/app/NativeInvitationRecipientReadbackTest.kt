package cm.naxa.app

import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class NativeInvitationRecipientReadbackTest {
    private val i = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(i)
    private val context = i.targetContext
    private val host = "http://10.0.2.2:8765"
    private val theme = InstrumentationRegistry.getArguments().getString("theme") ?: "default"
    private val http = OkHttpClient()

    @Test fun matchingRecipientIsReadBackAfterExplicitAcceptance() {
        recipient("same", "Invitation acceptée.")
    }

    @Test fun foreignSessionAfterAcceptanceNeedsReconnectNotAnAccessSwitch() {
        recipient("foreign", "Invitation acceptée. Reconnectez-vous pour actualiser vos accès.")
    }

    private fun recipient(mode: String, expected: String) {
        assertEquals(host, BuildConfig.NAXA_BASE_URL)
        assertEquals(host, BuildConfig.SUPABASE_URL)
        http.newCall(Request.Builder().url("$host/lab/reset/$mode")
            .post("".toRequestBody(null)).build()).execute().use { assertEquals(200, it.code) }
        val store = SecureTokenStore(context).also { it.save("ui-fixture-token", "ui-fixture-refresh") }
        try {
            val address = "https://10.0.2.2:8765/invitation/acces#token=" + "4a".repeat(32)
            val entry = Intent(Intent.ACTION_VIEW, Uri.parse(address), context, MainActivity::class.java)
            ActivityScenario.launch<MainActivity>(entry).use {
                try {
                    check(device.wait(Until.hasObject(By.pkg(context.packageName).depth(0)), 15_000)) {
                        "La fenêtre Android active n’est pas celle du candidat NAXA"
                    }
                    node("Accepter une invitation")
                    verify("before")
                    node("Accepter l’invitation").click()
                    node(expected)
                    verify(mode)
                    if (mode == "foreign") assertFalse(device.hasObject(By.text("Invitation acceptée.")))
                    assertTrue(device.takeScreenshot(File(context.filesDir, "$theme-recipient-$mode.png")))
                } catch (failure: Throwable) {
                    runCatching { device.dumpWindowHierarchy(File(context.filesDir, "$theme-recipient-$mode-failure.xml")) }
                    runCatching { device.takeScreenshot(File(context.filesDir, "$theme-recipient-$mode-failure.png")) }
                    throw failure
                }
            }
        } finally { store.clear() }
    }

    private fun node(label: String) = checkNotNull(device.wait(Until.findObject(By.text(label)), 25_000)) {
        "Libellé absent : $label"
    }

    private fun verify(stage: String) {
        http.newCall(Request.Builder().url("$host/lab/check/$stage").build()).execute()
            .use { assertEquals(it.body?.string(), 200, it.code) }
    }
}
