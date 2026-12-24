package cm.naxa.app

import android.graphics.BitmapFactory
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import java.time.Instant
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NaxaMarketplaceDeviceTest {
    @Test fun photoExamplesDecodeWithCredits() {
        val resources = InstrumentationRegistry.getInstrumentation().targetContext.resources
        val names = listOf("Paracétamol", "Coartem", "Ibuprofène", "Métronidazole",
            "Cétirizine", "Oméprazole", "Ciprofloxacine", "Diclofénac", "Azithromycine",
            "Amoxicilline + acide clavulanique")
        val ids = names.map { name ->
            val example = requireNotNull(medicineExample(name))
            assertTrue(name, example.source.startsWith("https://commons.wikimedia.org/") &&
                example.author.isNotBlank() && example.license.isNotBlank())
            requireNotNull(BitmapFactory.decodeResource(resources, example.resource)).recycle()
            example.resource
        }
        assertEquals(names.size, ids.distinct().size)
        assertNull(medicineExample("Paracétamol inconnu"))
    }

    @Test fun dutyRequiresFreshEvidenceAndActiveInterval() {
        val now = Instant.parse("2026-12-24T12:00:00Z")
        val row = JSONObject().put("source", "fixture").put("start", now.toString())
            .put("end", now.plusSeconds(3600).toString()).put("gardeVerifieeLe", now.toString())
        assertTrue(currentDuty(row, now))
        assertFalse(currentDuty(row, now.plusSeconds(3600)))
        assertFalse(currentDuty(row, now.minusSeconds(1)))
        assertFalse(currentDuty(row.put("gardeVerifieeLe", now.minusSeconds(86400).toString()), now))
        assertFalse(currentDuty(row.put("gardeVerifieeLe", now.toString()).put("source", ""), now))
    }

    @Test fun languageChangesUpdateVisibleLabelAndLayoutDirection() {
        val inst = InstrumentationRegistry.getInstrumentation()
        val device = UiDevice.getInstance(inst)
        val prefs = inst.targetContext.getSharedPreferences("client_language", 0)
        val previous = prefs.getString("app.locale", null)
        try {
            selectLocale(inst.targetContext, "fr")
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity { activity -> activity.setContent {
                    StoreLanguage {
                        NaxaTheme {
                            Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
                                Text(ui("Recherche") + " " + LocalLayoutDirection.current.name)
                            }
                        }
                    }
                } }
                for ((code, label) in listOf("fr" to "Recherche Ltr", "en" to "Search Ltr",
                    "ar" to "البحث Rtl", "fr" to "Recherche Ltr")) {
                    scenario.onActivity { selectLocale(it, code) }
                    assertTrue(label, device.wait(Until.hasObject(By.text(label)), 10000))
                }
            }
        } finally {
            prefs.edit().putString("app.locale", previous).apply()
        }
    }
}
