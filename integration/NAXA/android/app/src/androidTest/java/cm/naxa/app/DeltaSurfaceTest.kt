package cm.naxa.app

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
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
class DeltaSurfaceTest {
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
            fun reg(id:String,role:String,title:String){
                inspect(id,title,role,"Chargement impossible","registre-hors-ligne") {
                    val scope=it.profile.activeWorkspace
                    val source=if(role=="admin") administrationPages.getValue(title)
                        else additionalRegisters(scope,role)[title] ?: requireNotNull(professionalRegister(scope,role,title))
                    RegisterPage(it,source,title)
                }
            }
            reg("011","admin","Suivi des examens")
            reg("034","admin","Professionnels de santé")
            reg("040","directeur","Agenda")
            reg("041","directeur","Comptabilité du centre")
            reg("042","directeur","Équipements")
            reg("044","directeur","Messagerie du centre")
            reg("046","directeur","Équipe")
            reg("047","directeur","Résultats")
            reg("048","directeur","Sécurité")
            reg("089","pharmacie","Équipe")
            reg("093-3","caisse","Historique")
            reg("097","promoteur","Caisses")
            reg("112","comptable","Mon service")
            reg("120","gestionnaire_stock","Réservations")
            reg("121","gestionnaire_stock","Mon service")
            reg("128-1","pharmacien","Accueil")
            reg("128-3","pharmacien","Ordonnances")
            reg("130","pharmacien","Mon service")
            reg("137","promoteur","Conventions")
            reg("141","promoteur","Paiements")
            reg("144","promoteur","Pharmacies")
            reg("148","responsable","Validations")
            for((id,role) in mapOf("030" to "admin","107" to "comptable","119" to "gestionnaire_stock","124" to "livreur",
              "143" to "promoteur","093-6" to "caisse","128-7" to "pharmacien")){
                inspect(id,"Mon profil",role,role.replace('_',' '),"profil-hors-ligne"){ ProfessionalProfile(it,{}) }
            }
            for((id,role,title) in listOf(Triple("045","directeur","Espace Examens médicaux"),Triple("093","caisse","Espace Caisse"),
               Triple("106","comptable","Espace Comptable"),Triple("118","gestionnaire_stock","Espace Gestionnaire de stock"),
               Triple("126","pharmacie","Espace Pharmacie"),Triple("128","pharmacien","Espace Pharmacien"),Triple("140","promoteur","Espace Promoteur"))){
                inspect(id,title,role,state="poste-hors-ligne"){
                    NativeProfessionalWorkspaceScreen(it.profile,it.profile.activeWorkspace,it.auth,{},{},{},{})
                }
            }
            for((id,r,s) in listOf(Triple("020","admin",""),Triple("021","admin","REPORT"),Triple("024","admin","ORDERS"),Triple("025","admin","TERMS"),
               Triple("132","promoteur",""),Triple("133","promoteur","REPORT"))){
                inspect(id,"Pilotage",r,"Données indisponibles","indicateurs-hors-ligne"){
                    check(canOpenModule(it.profile,ModuleRoute("reports",s)))
                    PilotagePage(it,{},s)
                }
            }
            for((id,section) in mapOf("051" to PatientSection.PHARMACY_INBOX,"054" to PatientSection.DOSAGE,"056" to PatientSection.ADDRESS,"060" to PatientSection.PROFILE)){
                inspect(id,section.title,"client","Mon compte","dossier-hors-ligne"){ PatientFilePage(it,section,{}) }
            }
            inspect("005","Achat à crédit",marker="Justificatif",state="formulaire"){
                NativeCreditDialog("Site isolé",remember(it){ NativePatientCreditRepository(it.auth) },{_,_,_->},{})
            }
            inspect("006","Masquer mes crédits",marker="Suivi de crédit indisponible",state="historique-hors-ligne"){
                NativePatientCreditHistory(remember(it){ NativePatientCreditRepository(it.auth) },user,true)
            }
            inspect("007","Première connexion","agent","Identifiant provisoire","accès-local"){ NativeProfessionalActivationPage({},{}) }
            inspect("008","Règlements à vérifier","admin","Abonnement indisponible","hors-ligne"){ SubscriptionPage(it) }
            inspect("017","Mon réseau","admin","Réessayer","hors-ligne"){
                NativeAdminDashboardScreen(remember{ AdminDashboardRepository(SecureTokenStore(context)) },null,{},{})
            }
            inspect("022","Règlements promoteurs","admin","Modification des destinations indisponible","hors-ligne"){ SettlementsPage(it,true,{}) }
            inspect("023","Règlements promoteurs","admin","Consultation des règlements indisponible","hors-ligne"){ SettlementsPage(it,false,{}) }
            inspect("035","Confirmez votre mot de passe administrateur","admin","Mot de passe","barrière-auth"){ StaffSupportPage(it,{}) }
            inspect("038","Assistance","client","Nouveau dossier","hors-ligne"){ NativeSupportScreen(it.profile,it.auth,{}) }
            inspect("043","Assistant du centre","directeur","Journal personnel","hors-ligne"){ ClinicalOperationsPage("assistant",it,{}) }
            inspect("050","Mon activité","client",state="hors-ligne"){ NativeClientHistoryScreen(remember{ ClientHistoryRepository(SecureTokenStore(context)) },user,{}) }
            inspect("062",Market.BABY.label,marker="Réessayer",state="hors-ligne"){ MarketPage(it,Market.BABY,back={},order={}) }
            inspect("065",NATIVE_TERMS_TITLE,state="conditions-locales"){ NativeTermsSheet({}) }
            inspect("068","Nom d’utilisateur Agent","agent","Mot de passe","barrière-auth"){ StaffAgentLogin({}) }
            inspect("070","Centre d’aide","client","réponse","faq-locale"){ NativeHelp({}) }
            inspect("080","Mon abonnement","owner","Abonnement indisponible","hors-ligne"){ SubscriptionPage(it) }
            inspect("081","Affectations","promoteur-partenaire","Retour","hors-ligne"){ PartnerAdministrationModule("partner-team",it,{}) }
            inspect("082","Catalogue et stock","promoteur-partenaire","Retour","hors-ligne"){ PartnerAdministrationModule("partner-catalogue",it,{}) }
            inspect("083","Centres et rendez-vous","owner","Agenda","hors-ligne"){ ClinicalOperationsPage("exams",it,{}) }
            inspect("084","Paiements marchands","owner","Coordonnées indisponibles","hors-ligne"){ PartnerMerchantPage(it,{}) }
            inspect("087","Rappels de prestations","owner-soins","Mes préférences","hors-ligne"){ ClinicalOperationsPage("reminders",it,{}) }
            inspect("100","Plan comptable","comptable","Plan indisponible","hors-ligne"){ AccountingPlan(it) }
            inspect("131","Suivi patients","pharmacien","Données indisponibles","hors-ligne"){ PharmacyToolsPage(it,{},"FOLLOW") }
            inspect("153","Demande indisponible","client","Actualiser","hors-ligne"){ CareReceipt(it,office,{}) }
            inspect("155","Fiche indisponible","client","Panier","hors-ligne"){ ProductPage(ProductRoute(office,null),it,remember{NativeCartState()},{},{},{}) }
            inspect("157","Règlement de l’abonnement","promoteur","Accès ou données indisponibles","hors-ligne"){ OfficePage(it,{},"PAYMENT") }
            inspect("159","Le suivi n’a pas pu être actualisé","client",state="hors-ligne"){ NativeClientOrderDetailScreen(remember{ClientHistoryRepository(SecureTokenStore(context))},user,office,it.auth,{}) }
            inspect("166","Accès indisponible","pharmacien","Actualiser","hors-ligne"){ FollowUpPage(it,{}) }
            inspect("168",Market.HISTORY.label,marker="Réessayer",state="hors-ligne"){ MarketPage(it,Market.HISTORY,back={},initialReceipt=office,order={}) }
        }
        check(targets.isEmpty() || seen==targets) { "Cibles absentes : ${targets-seen}" }
        check(errors.isEmpty()) { errors.joinToString() }
    }
}