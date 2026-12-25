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
class RegisterReadDelta10Test {
    private val user = "30000000-0000-4000-8000-000000000001"
    private val site = "40000000-0000-4000-8000-000000000002"
    private val item = "50000000-0000-4000-8000-000000000003"
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val ctx = inst.targetContext
    private val device = UiDevice.getInstance(inst)
    private val local = "http://127.0.0.1:3000"

    private fun openRole(id:String, role:String, expected:String, shift:Boolean) {
        check(BuildConfig.DEBUG && BuildConfig.NAXA_BASE_URL == local && BuildConfig.SUPABASE_URL == local)
        val repository = AuthRepository(SecureTokenStore(ctx))
        val auth = runBlocking { repository.signIn("$role@example.invalid","fixture") }
        assertEquals(role, auth.profile.effectiveRole)
        assertEquals(if (role=="admin") "admin" else "pharmacy", auth.profile.activeWorkspace)
        assertEquals(if (role=="admin") null else site, auth.profile.activePharmacyId)
        val operations=NativeOperations(repository,auth.profile)
        val source = when(role) {
            "admin" -> administrationPages.getValue("Livraisons")
            "promoteur" -> additionalRegisters("pharmacy",role).getValue("Livraisons")
            else -> additionalRegisters("pharmacy",role).getValue("Mon service")
        }
        val rows = runBlocking { operations.read(source,0) }
        assertEquals("Unexpected row count $role",1,rows.size)
        val intent = Intent(ctx, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        ActivityScenario.launch<MainActivity>(intent).use {
            try {
                if (role=="promoteur") {
                    val office=device.wait(Until.findObject(By.textContains("Officine Delta")),12000)
                    requireNotNull(office) {"Officine introuvable"}.click()
                    device.waitForIdle(1200)
                }
                val menu = "Ouvrir le menu"
                val target = if (shift) "Mon service" else "Livraisons"
                val button = device.wait(Until.findObject(By.descContains(menu)), 20000)
                requireNotNull(button) { "Absent ($id): $menu" }.click()
                device.waitForIdle(1000)
                if (!device.wait(Until.hasObject(By.text(target)), 2000)) {
                    val search = device.wait(Until.findObject(By.clazz("android.widget.EditText")),3000)
                    if(search!=null) search.text = if(shift) "service" else "livraisons"
                }
                val action = device.wait(Until.findObject(By.text(target)), 6000)
                requireNotNull(action) { "Absent ($id): $target" }
                assertTrue(device.takeScreenshot(File(ctx.filesDir, "$id-menu.png")))
                action.click()
                if (device.wait(Until.hasObject(By.text("Réessayer")),2100)) device.findObject(By.text("Réessayer"))?.click()
                assertTrue("Absent ($id): $expected", device.wait(Until.hasObject(By.textContains(expected)), 20000))
                device.waitForIdle(1800)
                assertTrue(device.hasObject(By.textContains(expected)))
                if (shift) assertTrue(device.hasObject(By.textContains("Terminer mon service")))
                assertTrue(device.takeScreenshot(File(ctx.filesDir, "$id.png")))
            } finally {
                device.dumpWindowHierarchy(File(ctx.filesDir, "$id.xml"))
            }
        }
    }

    @Test fun accounting() = openRole("112", "comptable", "Delta comptabilite",true)
    @Test fun dispensing() = openRole("130", "pharmacien", "Delta pharmacie",true)
    @Test fun admin() = openRole("015", "admin", "22/12/2026",false)
    @Test fun promoter() = openRole("139", "promoteur", "24/12/2026",false)
}
