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
import androidx.test.uiautomator.UiObject2
import java.io.File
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
        device.wakeUp()
        device.executeShellCommand("wm dismiss-keyguard")
        device.waitForIdle()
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
            fun missing(message: String): Nothing {
                // Synthetic fixture only. Log the accessibility hierarchy to identify any window/tag issue.
                val dir=InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
                val file=File(dir,"express-ui-${fontScale}.xml")
                val hierarchy=runCatching { device.dumpWindowHierarchy(file);file.readText().take(14000) }.getOrDefault("Indisponible")
                file.delete()
                throw AssertionError("$message (fontScale=$fontScale) · $hierarchy")
            }
            fun locate(tag:String, description:String?=null, timeout:Long=10000): UiObject2 {
                // A target may already exist in the semantics tree while disabled, in particular
                // immediately after text input. Wait for the actual enabled state, not mere presence.
                val objectByTag=device.wait(Until.findObject(By.res(tag).enabled(true)),timeout)
                val node=objectByTag ?: description?.let { device.wait(Until.findObject(By.desc(it).enabled(true)),5000) }
                    ?: missing("Contrôle absent ou resté désactivé: $tag")
                if(description!=null) assertEquals("Description accessible du contrôle $tag",description,node.contentDescription)
                assertTrue("Contrôle activé: $tag",node.isEnabled)
                return node
            }
            fun requireTotal(amount:Int, message:String) {
                val text="$amount FCFA"
                val visible = device.wait(Until.hasObject(By.res("express-total").text(text)),10000) ||
                    device.hasObject(By.desc("Total du panier : $text"))
                if(!visible) missing(message)
            }
            if(!device.wait(Until.hasObject(By.text("Ticket express")),30000)) missing("Dialogue Ticket Express non affiché")
            // The visible title establishes that the modal opened; resource IDs locate its actual action targets.
            locate("express-plus-$product","Ajouter une unité de Produit test",30000).click()
            requireTotal(300,"Plus doit afficher le vrai total confirmé")
            assertEquals(1,plus.get())
            locate("express-minus-$product","Retirer une unité de Produit test").click()
            requireTotal(200,"Moins doit afficher le vrai total confirmé")
            assertEquals(1,minus.get())
            if (InstrumentationRegistry.getArguments().getString("naxaVisualEvidence")=="guest") {
                val ctx=InstrumentationRegistry.getInstrumentation().targetContext
                check(BuildConfig.DEBUG && BuildConfig.NAXA_BASE_URL.trimEnd('/')=="https://naxa.invalid")
                device.waitForIdle()
                check(ctx.packageName=="cm.naxa.app.alpha4" && device.currentPackageName==ctx.packageName)
                check(device.takeScreenshot(File(ctx.filesDir,"095-$fontScale.png")))
            }
            if(!includeScanner) return
            locate("express-scanner-alternative","Scanner alternatif").click()
            assertTrue("Libellé du lecteur alternatif attendu",device.wait(Until.hasObject(By.text("Lecteur de codes-barres · Entrée")),10000))
            val field=device.wait(Until.findObject(By.res("express-scanner-input")),10000) ?: device.findObject(By.clazz("android.widget.EditText"))
            assertNotNull("Alternative scanner input expected",field)
            field.text="12345678"
            val accepted=device.wait(Until.hasObject(By.res("express-scanner-input").text("12345678")),10000) ||
                device.hasObject(By.clazz("android.widget.EditText").text("12345678"))
            if(!accepted) missing("La saisie du lecteur n'a pas été reflétée dans le champ natif")
            locate("express-scanner-add","Ajouter le code lu").click()
            requireTotal(300,"Rescan doit ajouter précisément une unité dans le total visible")
            assertEquals(1,scans.get())
        }
    }
}
