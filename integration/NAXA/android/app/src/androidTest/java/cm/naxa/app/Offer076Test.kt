package cm.naxa.app

import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

/** Runs only in the isolated Jobly emulator build, without real credentials. */
class Offer076Test {
    private val user = "30000000-0000-4000-8000-000000000001"
    private val site = "40000000-0000-4000-8000-000000000002"
    private val item = "50000000-0000-4000-8000-000000000003"
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val ctx = inst.targetContext
    private val device = UiDevice.getInstance(inst)
    private val local = "http://127.0.0.1:3000"

    private fun route(id: String, path: String, vararg labels: String) {
        check(BuildConfig.DEBUG && BuildConfig.NAXA_BASE_URL == local && BuildConfig.SUPABASE_URL == local)
        val repository = AuthRepository(SecureTokenStore(ctx))
        val auth = runBlocking { repository.signIn("client@example.invalid","fixture") }
        assertEquals(NaxaProfile(user,"client",true), auth.profile)
        val ops = NativeOperations(repository,auth.profile)
        val response = runBlocking { ops.offer(item,site) }
        assertEquals("Site Delta", response.getJSONObject("office").getString("nom"))
        assertEquals(900,response.getInt("prix"))
        val intent = Intent(ctx, MainActivity::class.java).putExtra("openPath", path)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        ActivityScenario.launch<MainActivity>(intent).use {
            try {
                if (device.wait(Until.hasObject(By.textContains("Réessayer")),4000)) {
                    device.findObject(By.textContains("Réessayer"))?.click()
                }
                for (label in labels) assertTrue("Absent ($id) $label", device.wait(Until.hasObject(By.textContains(label)), 20000))
                device.waitForIdle(2000)
                for (label in labels) assertTrue("Disparu ($id) $label", device.hasObject(By.textContains(label)))
                assertTrue(device.takeScreenshot(File(ctx.filesDir, "$id.png")))
            } finally {
                device.dumpWindowHierarchy(File(ctx.filesDir, "$id.xml"))
            }
        }
    }
    @Test fun activeOffer() = route("076","/offre/$site/$item","Article Delta","Site Delta","900")
}
