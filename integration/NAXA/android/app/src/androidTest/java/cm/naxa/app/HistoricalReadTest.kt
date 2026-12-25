package cm.naxa.app

import android.content.Intent
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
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
class HistoricalReadTest {
    private val user = "30000000-0000-4000-8000-000000000001"
    private val site = "40000000-0000-4000-8000-000000000002"
    private val item = "50000000-0000-4000-8000-000000000003"
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val ctx = inst.targetContext
    private val device = UiDevice.getInstance(inst)
    private val local = "http://127.0.0.1:3000"

    private fun launch(role:String, path:String, checkUI:()->Unit) {
        check(BuildConfig.DEBUG && BuildConfig.NAXA_BASE_URL == local && BuildConfig.SUPABASE_URL == local)
        val repository = AuthRepository(SecureTokenStore(ctx))
        val auth = runBlocking { repository.signIn("$role@example.invalid","fixture") }
        assertEquals(role, auth.profile.effectiveRole)
        val intent = Intent(ctx, MainActivity::class.java).putExtra("openPath",path)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        ActivityScenario.launch<MainActivity>(intent).use { checkUI() }
    }
    private fun expect(label:String) = requireNotNull(device.wait(Until.findObject(By.textContains(label)),13000)) {
        "Absent: $label"
    }
    private fun save(id:String, vararg labels:String) {
        try {
            for(label in labels) expect(label)
            device.waitForIdle(1500)
            assertTrue(device.takeScreenshot(File(ctx.filesDir, "$id.png")))
        } finally {
            device.dumpWindowHierarchy(File(ctx.filesDir,"$id.xml"))
        }
    }
    @Test fun cart()=launch("client","/panier") { save("078","Votre panier est vide") }
    @Test fun search()=launch("client","/recherche") { save("158","Nom ou substance","Rechercher") }
    @Test fun courier()=launch("livreur","") { save("123","Secteur Delta","Commande n°") }
    @Test fun notificationReport()=launch("comptable","/notifications") {
        save("075","Cloture Delta")
        expect("Cloture Delta").click()
        expect("Consulter le rapport").click()
        save("170","Rapport de service","Site de formation Delta","Fin de service")
    }
    @Test fun isolatedOtp() {
        check(BuildConfig.DEBUG && BuildConfig.NAXA_BASE_URL == local)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    NaxaTheme {
                        Surface { Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) { AccountOtp("1234",false,false){} } }
                    }
                }
            }
            try {
                assertTrue("Absent: Code de vérification",device.wait(Until.hasObject(By.descContains("Code de vérification")),9000))
            } finally {
                save("066")
            }
        }
    }
}
