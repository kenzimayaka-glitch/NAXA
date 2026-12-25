package cm.naxa.app

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.*
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QaCashFileR9Test {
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
    private val office="30000000-0000-4000-8000-000000000003"
    private fun press(label:String) {
        val target=visible(label)
        check(target.visibleBounds.height()>10)
        target.click()
        Thread.sleep(280)
    }
    @Test fun dsfTypesAndCancellation() {
        guard()
        ActivityScenario.launch(MainActivity::class.java).use { sc->
            sc.onActivity { a->
                val ops=NativeOperations(AuthRepository(SecureTokenStore(a)),NaxaProfile(owner,"comptable",true,activePharmacyId=office))
                a.setContent {
                    NaxaTheme { Surface(Modifier.fillMaxSize().safeDrawingPadding()){
                        Column(Modifier.verticalScroll(rememberScrollState()).padding(12.dp)){
                            NaxaDsfWorkbookPanel(ops,true,false)
                        }
                    }}
                }
            }
            visible("74 feuilles")
            visible("20 divisions par zéro")
            photo("172-normal")
            press("SMT")
            visible("28 feuilles")
            photo("172-smt")
            scrollTo("Ouvrir le portail officiel DGI")
            photo("172-handoff")
        }
    }
    @Test fun backupWaitsForConsent() {
        guard()
        ActivityScenario.launch(MainActivity::class.java).use { sc->
            sc.onActivity { a->
                val ops=NativeOperations(AuthRepository(SecureTokenStore(a)),NaxaProfile(owner,"client",true))
                a.setContent { NaxaTheme { Surface(Modifier.fillMaxSize().safeDrawingPadding()){ NaxaBackupPanel(ops){} } } }
            }
            visible("Google Drive · Profil personnel")
            scrollTo("Associer mon Google Drive")
            check(!d.hasObject(By.textContains("Déconnecter et révoquer")))
            photo("drive-consent")
        }
    }
    private fun runCash(mode:String,block:()->Unit){
        guard()
        ActivityScenario.launch(MainActivity::class.java).use { sc ->
            sc.onActivity { a->
                val store=SecureTokenStore(a)
                store.save(mode,"unused-local")
                val ops=NativeOperations(AuthRepository(store),NaxaProfile(owner,"caisse",true,activePharmacyId=office))
                a.setContent { NaxaTheme { Surface(Modifier.fillMaxSize().safeDrawingPadding()){ NativeCashSections(ops){} } } }
            }
            visible("Officine locale")
            block()
        }
    }
    private fun inputFirst(text:String){
        val edit=d.wait(Until.findObject(By.clazz("android.widget.EditText")),6000)?:error("Saisie absente")
        edit.text=text
        Thread.sleep(450)
    }
    @Test fun cancelOnTestServer() = runCash("cancel-test") {
        press("Mes ventes")
        press("Demander l’annulation")
        visible("La vente reste inchangée")
        inputFirst("Justificatif test")
        press("Vérifier")
        press("Envoyer la demande")
        visible("Demande transmise")
        visible("Demande en attente")
        photo("093-cancel")
    }
    @Test fun cashOnTestServer() = runCash("cash-test") {
        press("Crédits")
        press("Encaisser en espèces")
        visible("Montant en FCFA")
        inputFirst("200")
        visible("Solde prévu")
        press("Vérifier")
        press("Confirmer les espèces reçues")
        visible("Reçu espèces")
        visible("Solde 800 FCFA")
        photo("093-receipt")
    }
    @Test fun changedProfileStopsBeforeSubmission() = runCash("changed-test") {
        press("Mes ventes")
        press("Demander l’annulation")
        visible("La vente reste inchangée")
        inputFirst("Justificatif test")
        press("Vérifier")
        // Change the isolated test identity after the confirmation was displayed.
        SecureTokenStore(ctx).save("other-user","unused-local")
        press("Envoyer la demande")
        visible("Opération non confirmée")
        visible("Données indisponibles")
        photo("093-refusal")
    }
}
