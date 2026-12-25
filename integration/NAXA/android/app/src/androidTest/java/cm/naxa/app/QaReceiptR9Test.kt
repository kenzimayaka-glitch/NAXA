package cm.naxa.app

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.*
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QaReceiptR9Test {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val ctx=inst.targetContext
    private val d=UiDevice.getInstance(inst)
    private val base="http://127.0.0.1:3000"
    private val owner="30000000-0000-4000-8000-000000000001"
    private val booking="30000000-0000-4000-8000-000000000123"
    private fun guard(){
        check(BuildConfig.DEBUG && ctx.packageName=="cm.naxa.app.alpha4")
        check(BuildConfig.NAXA_BASE_URL==base && BuildConfig.SUPABASE_URL==base)
    }
    private fun visible(label:String)=requireNotNull(d.wait(Until.findObject(By.textContains(label)),12000)){"Texte absent: "+label}.also{
        check(!it.visibleBounds.isEmpty)
    }
    private fun photo(id:String){
        inst.waitForIdleSync()
        Thread.sleep(450)
        check(d.currentPackageName==ctx.packageName)
        check(d.takeScreenshot(File(ctx.filesDir,id+".png")))
    }
    private fun scrollTo(label:String) {
        for (i in 1..15) {
            val u=d.findObject(By.textContains(label))
            if(u!=null && u.visibleBounds.height()>12) return
            d.swipe(d.displayWidth/2,d.displayHeight*78/100,d.displayWidth/2,d.displayHeight*42/100,32)
            Thread.sleep(310)
        }
        visible(label)
    }
    @Test fun promoterReceiptConfirmedThenInvalidated() {
        guard()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val store=SecureTokenStore(activity)
                store.save("promoter-local","unused-local")
                val ops=NativeOperations(AuthRepository(store),NaxaProfile(owner,"promoteur",true))
                activity.setContent {
                    NaxaTheme { Surface(Modifier.fillMaxSize().safeDrawingPadding()) { PromoterReceiptPage(ops) {} } }
                }
            }
            visible("Reçus de paiement")
            visible("N° TEST-156")
            photo("156-history")
            visible("N° TEST-156").click()
            visible("Reçu n° TEST-156")
            visible("Encaissement confirmé par NAXA")
            photo("156-detail")
            scrollTo("Enregistrer en PDF")
            photo("156-export")
            d.pressBack()
            visible("Reçus de paiement")
            scenario.onActivity { activity -> SecureTokenStore(activity).save("promoter-local","unused-local") }
            visible("Actualiser").click()
            visible("Les reçus sont indisponibles")
            check(!d.hasObject(By.textContains("TEST-156")))
            photo("156-owner-refusal")
        }
    }
    @Test fun reservationReceiptAndOutOfBalanceRefusal(){
        guard()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val api=NativePatientOrderActionsRepository { "patient-local" }
            val order=ClientReservationHistory(booking,"retrait","payee",null,"payee",null,750L,
                "2026-12-25T07:15:00Z","Officine témoin",null,null,emptyList())
            scenario.onActivity { activity ->
                activity.setContent {
                    NaxaTheme { Surface(Modifier.fillMaxSize().safeDrawingPadding()) { Column { ClientReceipt(api,order) } } }
                }
            }
            visible("Consulter le reçu de caisse").click()
            visible("Total net de la vente")
            visible("750 FCFA")
            photo("160-sale")
            scrollTo("Code de réservation")
            visible("000291")
            check(d.hasObject(By.descContains("Code du reçu")))
            photo("160-code")
            for (i in 1..13) {
                if (d.hasObject(By.text("Fermer"))) break
                d.swipe(d.displayWidth/2,d.displayHeight*44/100,d.displayWidth/2,d.displayHeight*76/100,32)
                Thread.sleep(200)
            }
            if(d.hasObject(By.text("Fermer"))) d.findObject(By.text("Fermer")).click()
            else if(!d.hasObject(By.text("Consulter le reçu de caisse"))) d.pressBack()
            Thread.sleep(750)
            visible("Consulter le reçu de caisse").click()
            visible("Aucun reçu vérifiable")
            check(!d.hasObject(By.textContains("750 FCFA")))
            photo("160-incoherent")
        }
    }
}
