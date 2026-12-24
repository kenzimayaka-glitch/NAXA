package cm.naxa.app

import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicInteger

@RunWith(AndroidJUnit4::class)
class ExpressQuantityUiTest {
    @Test fun plusMinusControlsAndScanKeepConfirmedTotal() = exercise(1f,true)

    @Test fun plusMinusControlsKeepTotalAtTwoHundredPercentText() = exercise(2f,false)

    private fun exercise(fontScale:Float, includeScanner:Boolean) {
        val device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val product="30000000-0000-0000-0000-000000000001"
        val plus=AtomicInteger()
        val minus=AtomicInteger()
        val scans=AtomicInteger()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    var qty by remember { mutableIntStateOf(2) }
                    val draft=JSONObject().put("total_net",qty*100)
                        .put("vente_lignes",JSONArray().apply {
                            if(qty>0) put(JSONObject().put("produit_id",product).put("quantite",qty)
                                .put("total_ligne",qty*100).put("produits",JSONObject().put("nom","Produit test").put("dosage","")))
                        })
                    NaxaTheme {
                        val density=LocalDensity.current
                        CompositionLocalProvider(LocalDensity provides Density(density.density,fontScale)){
                        ExpressScanDialog(draft=draft,busy=false,notice=null,
                            onCode={ if(it=="12345678"){ scans.incrementAndGet(); qty+=1 } },
                            onClose={},onCheckout={},onRemove={ qty=0 },
                            onDecrement={ id,expected-> assertEquals(product,id);assertEquals(qty,expected);minus.incrementAndGet();qty-=1 },
                            onIncrement={ id,expected-> assertEquals(product,id);assertEquals(qty,expected);plus.incrementAndGet();qty+=1 })
                        }
                    }
                }
            }
            assertTrue(device.wait(Until.hasObject(By.desc("Ajouter une unité de Produit test")),30000))
            device.findObject(By.desc("Ajouter une unité de Produit test")).click()
            assertTrue("Plus must show confirmed total", device.wait(Until.hasObject(By.text("300 FCFA")),10000))
            assertEquals(1,plus.get())
            device.findObject(By.desc("Retirer une unité de Produit test")).click()
            assertTrue("Minus must show confirmed total", device.wait(Until.hasObject(By.text("200 FCFA")),10000))
            assertEquals(1,minus.get())
            if(!includeScanner) return
            device.findObject(By.desc("Scanner alternatif")).click()
            assertTrue(device.wait(Until.hasObject(By.text("Lecteur de codes-barres · Entrée")),10000))
            val field=device.findObject(By.clazz("android.widget.EditText"))
            assertNotNull("Alternative scanner input expected",field)
            field.text="12345678"
            device.findObject(By.desc("Ajouter le code lu")).click()
            assertTrue("Rescan must add precisely one unit in the visible total", device.wait(Until.hasObject(By.text("300 FCFA")),10000))
            assertEquals(1,scans.get())
        }
    }
}
