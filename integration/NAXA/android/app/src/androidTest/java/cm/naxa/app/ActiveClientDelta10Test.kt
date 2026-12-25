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
class ActiveClientDelta10Test {
    private val user = "30000000-0000-4000-8000-000000000001"
    private val site = "40000000-0000-4000-8000-000000000002"
    private val item = "50000000-0000-4000-8000-000000000003"
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val ctx = inst.targetContext
    private val device = UiDevice.getInstance(inst)
    private val local = "http://127.0.0.1:3000"

    @Test fun switchedModules() {
        val roles = listOf("client", "pharmacien", "caisse")
        val modules = listOf("my-account", "dispensing-sections", "cash-sections")
        val file = File(ctx.filesDir, "scope.tsv")
        file.writeText("base\tactive\tworkspace\tsite\tmodule\texpected\tactual\n")
        for (base in roles + "admin") for (role in roles) {
            if (role == base) continue
            for (workspace in listOf("client", "pharmacy", "admin")) for (pharmacy in listOf(null, site, "invalide")) {
                val profile = NaxaProfile(user, base, true, activeRole = role, activePharmacyId = pharmacy, activeWorkspace = workspace)
                val allowed = if (workspace == "pharmacy" && pharmacy == site) when(role) {
                    "pharmacien" -> "dispensing-sections"
                    "caisse" -> "cash-sections"
                    else -> ""
                } else ""
                for (module in modules) {
                    val actual = canOpenModule(profile, ModuleRoute(module))
                    val expected = allowed == module
                    file.appendText(listOf(base, role, workspace, pharmacy, module, expected, actual).joinToString("\t") + "\n")
                    assertEquals("$base/$role/$workspace/$pharmacy/$module", expected, actual)
                }
            }
        }
        assertEquals(244, file.readLines().size)
    }

    private fun route(id: String, path: String, vararg labels: String) {
        check(BuildConfig.DEBUG && BuildConfig.NAXA_BASE_URL == local && BuildConfig.SUPABASE_URL == local)
        val repository = AuthRepository(SecureTokenStore(ctx))
        val auth = runBlocking { repository.signIn("client@example.invalid","fixture") }
        assertEquals(NaxaProfile(user,"client",true), auth.profile)
        val intent = Intent(ctx, MainActivity::class.java).putExtra("openPath", path)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        ActivityScenario.launch<MainActivity>(intent).use {
            try {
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
    @Test fun activeHealth() = route("163","/suivi","Appareils Bluetooth","Le consentement explicite","Donner mon consentement")
}
