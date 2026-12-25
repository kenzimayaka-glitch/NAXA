package cm.naxa.app

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.*
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith

/** Isolated native components only. A retry state does not qualify a populated journey. */
@RunWith(AndroidJUnit4::class)
class DeltaActionsTest {
    private val user="30000000-0000-4000-8000-000000000001"
    private val office="10000000-0000-4000-8000-000000000001"

    @Test fun isolatedStates() {
        val inst=InstrumentationRegistry.getInstrumentation()
        val context=inst.targetContext
        org.junit.Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("naxaVisualEvidence")=="guest")
        check(BuildConfig.DEBUG && BuildConfig.NAXA_BASE_URL.trimEnd('/')=="https://naxa.invalid")
        check(context.packageName=="cm.naxa.app.alpha4")
        val device=UiDevice.getInstance(inst)
        val ledger=File(context.filesDir,"surfaces.tsv").apply { writeText("") }
        val errors=mutableListOf<String>()
        val seen=mutableSetOf<String>()
        val targets=InstrumentationRegistry.getArguments().getString("joblyTargets")
            ?.split(",")?.map { it.trim() }?.toSet().orEmpty()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val active=mutableStateOf<Pair<String,@Composable () -> Unit>?>(null)
            scenario.onActivity { activity ->
                activity.setContent {
                    NaxaTheme {
                        Surface(Modifier.fillMaxSize().safeDrawingPadding()) {
                            active.value?.let { (id,content) -> key(id) { content() } }
                        }
                    }
                }
            }
            fun inspect(id:String,title:String,role:String="client",marker:String="",state:String="local",
                        body:@Composable (NativeOperations)->Unit) {
                if(targets.isNotEmpty() && id !in targets) return
                require(seen.add(id))
                val outcome=runCatching {
                    scenario.onActivity { active.value=null }
                    inst.waitForIdleSync()
                    Thread.sleep(125)
                    scenario.onActivity { activity ->
                        val profile=when(role){
                            "directeur" -> NaxaProfile(user,role,true,activeCenterId=office,activeWorkspace="medical_exams")
                            "owner","owner-soins","promoteur-partenaire" -> NaxaProfile(user,role.substringBefore('-'),true,activePartnerId=office,activeWorkspace="partner",activePartnerType=if(role=="owner-soins")"professionnel_domicile" else "parapharmacie")
                            else -> NaxaProfile(user,role,true,activePharmacyId=if(role in setOf("admin","client","agent")) null else office)
                        }
                        val ops=NativeOperations(AuthRepository(SecureTokenStore(activity)),profile)
                        val content:@Composable ()->Unit = { body(ops) }
                        active.value=Pair(id,content)
                    }
                    fun visible(label:String) {
                        val node=device.wait(Until.findObject(By.textContains(label)),5000) ?: error("Absent $label")
                        check(!node.visibleBounds.isEmpty)
                    }
                    fun clickLabel(label:String) {
                        val n=device.wait(Until.findObject(By.textContains(label)),3500) ?: error("Cible absente $label")
                        n.click()
                        Thread.sleep(420)
                    }
                    fun typeValues(vararg values:String) {
                        val selector=By.clazz("android.widget.EditText")
                        check(device.wait(Until.hasObject(selector),3500))
                        Thread.sleep(200)
                        values.forEachIndexed {index,value->
                            device.findObjects(selector)[index].text=value
                            Thread.sleep(250)
                        }
                    }
                    fun faq(query:String,question:String){
                        typeValues(query)
                        clickLabel(question)
                    }
                    when(id) {
                        "090"->faq("sert","À quoi sert l’espace Pharmacie")
                        "134"->faq("promoteur","Mon Responsable ou mon Promoteur")
                        "152"->faq("politique","Politique de sécurité et de protection")
                        "055-1"->faq("plateforme","Qu’est-ce que NAXA")
                        "055-2"->faq("signaler","Comment signaler un problème")
                        "055-3"->faq("directement","Comment écrire directement")
                        "057"->{clickLabel("Apparence ·");clickLabel("Sombre");clickLabel("Fermer")}
                        "063"->clickLabel("Réserver dans cette pharmacie")
                        "151"->{typeValues("Naxa","Recette","1992-03-10");clickLabel("Continuer");clickLabel("Politique de confidentialité")}
                        "164"->{typeValues("Recette","PRO-001","Autorite");clickLabel("Continuer")}
                    }
                    visible(title)
                    if(marker.isNotEmpty()) visible(marker)
                    inst.waitForIdleSync()
                    // Several headings also appear in navigation chips. Wait for the new
                    // frame and demand both the tool name in the header and its tab.
                    if(id=="131") {
                        device.waitForIdle()
                        val headings=device.findObjects(By.text(title))
                        check(headings.count { !it.visibleBounds.isEmpty }>=2) { "Entête absent : $title" }
                    }
                    Thread.sleep(160)
                    visible(title)
                    if(marker.isNotEmpty()) visible(marker)
                    device.dumpWindowHierarchy(File(context.filesDir,"surface-$id.xml"))
                    check(device.currentPackageName==context.packageName)
                    check(device.takeScreenshot(File(context.filesDir,"surface-$id.png")))
                }
                if(outcome.isFailure) errors.add("$id ${outcome.exceptionOrNull()?.message}")
                ledger.appendText(listOf(id,state,title,role,if(outcome.isSuccess)"OK" else "ABSENT").joinToString("\t")+"\n")
            }
            inspect("014","Journal d’audit","admin","Chargement impossible","registre-hors-ligne"){
                RegisterPage(it,Register.AUDIT,"Journal d’audit"){NetworkReport(it)}
            }
            inspect("031","Conventions et échéances","admin","Accès aux conventions indisponible","registre-hors-ligne"){PromoterContracts(it)}
            inspect("057","Apparence · Sombre","client",state="changement-theme"){ AppearanceButton(expanded=true) }
            inspect("063","Réserver à Site isolé","client","Confirmer la réservation","avant-confirmation"){
                val ops=it
                val state=remember { NativeCartState(listOf(NativeCartLine(office,"Article de recette",user,"Site isolé",4,200L,2))) }
                NativePatientCartScreen(state,remember{NativePatientReservationRepository(ops.auth)},remember{NativePatientDeliveryQuoteRepository(ops.auth)},
                    remember{PharmacyRepository(context)},remember{NativePatientCreditRepository(ops.auth)},user,
                    {_,_,_->emptyList()},{},{})
            }
            inspect("064","Mon profil Google","client","Sélectionnez votre compte Google","avant-oauth"){ GoogleProfilePage(it.auth,null,{},{},{}) }
            inspect("085","Convention indépendante","owner-soins","Vérification impossible","hors-ligne"){
                Column { FollowAgreement(it,{}) }
            }
            inspect("086","Services","owner-soins","Chargement impossible","registre-hors-ligne"){ RegisterPage(it,Register.HOME_OFFERS,"Services") }
            inspect("088","Demandes","owner","Chargement impossible","registre-hors-ligne"){RegisterPage(it,Register.PARTNER_ORDERS,"Demandes")}
            inspect("090","Il permet notamment de rechercher","pharmacie",state="faq-consultée"){ NativeHelp({}) }
            inspect("093-2","Dossiers d’assurance","caisse","Chargement impossible","registre-hors-ligne"){RegisterPage(it,Register.INSURANCE,"Dossiers d’assurance")}
            inspect("093-7","Notifications","caisse","Notifications indisponibles","hors-ligne"){
                NativeNotificationsScreen(remember{NativeNotificationsRepository(SecureTokenStore(context))},user,onBack={})
            }
            inspect("094","Comptoir","caisse","Revérifiez la caisse","caisse-isolée"){
                CashDesk(it,remember{org.json.JSONObject().put("id",office).put("nom","Poste de recette")})
            }
            inspect("115","Historique des lots","gestionnaire_stock","Chargement impossible","registre-hors-ligne"){ RegisterPage(it,Register.LOTS,"Historique des lots") }
            inspect("122","Stock de l’officine","gestionnaire_stock","Tout le stock","stock-hors-ligne"){ NativeStockScreen(remember{ NativeStockRepository(it.auth) },office) }
            inspect("134","Non. Chaque dossier est personnel","promoteur",state="faq-consultée"){ NativeHelp({}) }
            inspect("136","Plan comptable","promoteur","Plan indisponible","hors-ligne"){ AccountingPlan(it) }
            inspect("149","Pharmacie temporairement suspendue","pharmacie","Les accès Promoteur","suspension"){ SuspendedPharmacy({}) }
            inspect("151","Retour au formulaire","client","NAXA","politique-locale"){NativeAccountFlow(true,it.auth,{})}
            inspect("152","NAXA vérifie votre identité","client",state="politique-sécurité"){NativeHelp({})}
            inspect("162","Photo","client","Image ou PDF","scanner-sans-capture"){ NativeScannerScreen({}) }
            inspect("164","2 sur 2 · Justificatif","pharmacien","Joindre un justificatif privé","demande-locale"){
                Column(Modifier.verticalScroll(rememberScrollState())){ FollowApplication(it,null,{}) }
            }
            inspect("055-1","NAXA est une plateforme","client",state="faq-consultée"){NativeHelp({})}
            inspect("055-2","Ouvre une demande auprès de l’équipe","client",state="faq-consultée"){NativeHelp({})}
            inspect("055-3","Ouvrez le menu de votre espace","client",state="faq-consultée"){NativeHelp({})}
            inspect("055-6","Notifications","client","Notifications indisponibles","hors-ligne"){
                NativeNotificationsScreen(remember{NativeNotificationsRepository(SecureTokenStore(context))},user,onBack={})
            }
        }
        check(targets.isEmpty() || seen==targets) { "Cibles absentes : ${targets-seen}" }
        check(errors.isEmpty()) { errors.joinToString() }
    }
}