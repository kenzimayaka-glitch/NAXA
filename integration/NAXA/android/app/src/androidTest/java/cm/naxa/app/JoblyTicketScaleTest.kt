package cm.naxa.app

import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.*
import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith

/** System scale reaches Android Dialog's own window. Never infer scale from a PNG checksum. */
@RunWith(AndroidJUnit4::class)
class JoblyTicketScaleTest {
    @Test fun measureDialogAtSystemScale() {
        val requested=InstrumentationRegistry.getArguments().getString("joblyScale")
        org.junit.Assume.assumeTrue(requested in setOf("1.0","2.0"))
        val expected=requireNotNull(requested).toFloat()
        val inst=InstrumentationRegistry.getInstrumentation()
        val ctx=inst.targetContext
        check(BuildConfig.DEBUG && BuildConfig.NAXA_BASE_URL.trimEnd('/')=="https://naxa.invalid")
        check(ctx.packageName=="cm.naxa.app.alpha4")
        val device=UiDevice.getInstance(inst)
        val product="30000000-0000-0000-8000-000000000001"
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                check(activity.resources.configuration.fontScale==expected)
                activity.setContent {
                    var qty by remember { mutableIntStateOf(2) }
                    val draft=JSONObject().put("total_net",qty*100)
                        .put("vente_lignes",JSONArray().put(JSONObject()
                            .put("produit_id",product).put("quantite",qty).put("total_ligne",qty*100)
                            .put("produits",JSONObject().put("nom","Produit test").put("dosage",""))))
                    NaxaTheme {
                        ExpressScanDialog(draft=draft,busy=false,notice=null,
                            onCode={},onClose={},onCheckout={},onRemove={},
                            onIncrement={_,_->qty++},onDecrement={_,_->qty--})
                    }
                }
            }
            fun node(selector:BySelector)=requireNotNull(device.wait(Until.findObject(selector),8000)) {
                "Contrôle absent : $selector à l’échelle $expected"
            }
            val labels=listOf(By.text("Ticket express"),By.res("express-total").text("200 FCFA"),By.text("Vérifier et encaisser"))
            node(labels.first())
            device.waitForIdle()
            check(device.currentPackageName==ctx.packageName)
            check(device.takeScreenshot(File(ctx.filesDir,"095-system.png")))
            val metrics=labels.flatMap { selector ->
                val bounds=node(selector).visibleBounds
                check(!bounds.isEmpty)
                listOf(bounds.width(),bounds.height())
            }
            val values=listOf(expected.toString(),"${device.displayWidth}x${device.displayHeight}")+metrics.map { it.toString() }
            File(ctx.filesDir,"095.tsv").writeText(values.joinToString("\t")+"\n")
            fun tap(tag:String) {
                val selector=By.res("express-$tag-$product").enabled(true)
                val basket=node(By.res("express-basket")).visibleBounds
                repeat(4) {
                    val target=device.findObject(selector)
                    if(target!=null && target.visibleBounds.height()>=40) {
                        target.click()
                        return
                    }
                    check(basket.height()>20) { "Panier sans espace utilisable" }
                    device.swipe(basket.centerX(),basket.bottom-6,basket.centerX(),basket.top+6,12)
                    device.waitForIdle()
                }
                error("Commande de quantité inaccessible : $tag")
            }
            // With camera permission absent the fallback must not be
            // clipped by the amount or the basket below it.
            if(expected==2.0f && device.displayWidth==320) {
                val options=node(By.res("express-camera-options")).visibleBounds
                check(options.height()>=80)
                device.swipe(options.centerX(),options.bottom-5,options.centerX(),options.top+5,14)
                device.waitForIdle()
                val scan=node(By.text("Scanner une boîte")).visibleBounds
                check(scan.height()>=28 && scan.bottom<=options.bottom) { "Scanner inaccessible après défilement" }
                check(device.takeScreenshot(File(ctx.filesDir,"095-scanner.png")))
            }
            tap("plus")
            node(By.res("express-total").text("300 FCFA"))
            tap("minus")
            node(By.res("express-total").text("200 FCFA"))
        }
    }
}
