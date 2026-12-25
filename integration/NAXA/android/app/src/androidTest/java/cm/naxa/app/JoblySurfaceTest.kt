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
class JoblySurfaceTest {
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
                    scenario.onActivity { activity ->
                        val profile=NaxaProfile(user,role,true,activePharmacyId=if(role in setOf("admin","client")) null else office)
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
                    if(id in setOf("142","145","146")) {
                        device.waitForIdle()
                        val headings=device.findObjects(By.text(title))
                        check(headings.count { !it.visibleBounds.isEmpty }>=2) { "Entête absent : $title" }
                    }
                    if(id=="010") visible("Langue préférée")
                    check(device.currentPackageName==context.packageName)
                    check(device.takeScreenshot(File(context.filesDir,"surface-$id.png")))
                }
                if(outcome.isFailure) errors.add("$id ${outcome.exceptionOrNull()?.message}")
                ledger.appendText(listOf(id,state,title,role,if(outcome.isSuccess)"OK" else "ABSENT").joinToString("\t")+"\n")
            }
            inspect("059","Langue") { ClientPreferences(user,"language",{}) }
            inspect("061","Moyen de paiement",marker="Orange Money") { ClientPreferences(user,"payment",{}) }
            inspect("037","Centre d’aide",marker="Tout") { NativeHelp {} }
            inspect("171","Coller le lien d’invitation") { InvitationScreen(it,back={},accepted={}) }
            for((id,route,label) in listOf(Triple("072","livreur","Livreur"),Triple("073","personnel-examen","Personnel du centre d’examens"))) {
                inspect(id,"Accepter · $label") {
                    InvitationScreen(it,back={},initial="https://naxa.invalid/invitation/$route?token=$user",accepted={})
                }
            }
            for((id,market) in mapOf("069" to Market.EXAMS,"071" to Market.DUTY,"154" to Market.HOME)) {
                inspect(id,market.label,marker="Réessayer",state="hors-ligne") { MarketPage(it,market,back={},order={}) }
            }
            for((id,section) in mapOf("049" to PatientSection.RESULTS,"052" to PatientSection.PRESCRIPTIONS,"058" to PatientSection.FAVORITES)) {
                inspect(id,section.title,marker="Mon compte",state="ouverture-hors-ligne") { PatientFilePage(it,section,{}) }
            }
            for((id,section) in mapOf("009" to GovernanceSection.ALERTS,"010" to GovernanceSection.SETTINGS,
                "026" to GovernanceSection.AGREEMENTS,"032" to GovernanceSection.PARTNERS,"033" to GovernanceSection.RECALLS,
                "074" to GovernanceSection.CUMUL)) {
                val local=section==GovernanceSection.SETTINGS
                val marker=if(local) "Préférences sur cet appareil" else "Lecture impossible"
                inspect(id,section.title,"admin",marker,if(local) "local" else "hors-ligne") { GovernancePage(it,{},section.name) }
            }
            for((id,section) in mapOf("098" to OfficeSection.TILLS,"108" to OfficeSection.REPORTS,
                "110" to OfficeSection.REFERENCES,"127" to OfficeSection.MERCHANT,"135" to OfficeSection.RIGHTS)) {
                inspect(id,section.title,section.roles.first(),"Accès ou données indisponibles","hors-ligne") { OfficePage(it,{},section.name) }
            }
            for((id,tool) in mapOf("125" to PharmacyTool.INBOX,"142" to PharmacyTool.SETTINGS,
                "145" to PharmacyTool.SECURITY,"146" to PharmacyTool.SERVICES,"150" to PharmacyTool.REVIEW)) {
                val role=if(id in setOf("125","150")) "pharmacien" else "promoteur"
                inspect(id,tool.title,role,"Données indisponibles","hors-ligne") { PharmacyToolsPage(it,{},tool.name) }
            }
            fun register(id:String,role:String,title:String,source:Register) {
                inspect(id,title,role,"Chargement impossible","registre-hors-ligne") { RegisterPage(it,source,title) }
            }
            for((id,title) in mapOf("012" to "Gardes","013" to "Géolocalisation","015" to "Livraisons",
                "027" to "Interventions","028" to "Offres de soins","029" to "Produits","036" to "Univers"))
                register(id,"admin",title,administrationPages.getValue(title))
            for((id,title) in mapOf("101" to "Clôtures","102" to "Créances et bordereaux","103" to "Documents",
                "104" to "Journal d’audit","111" to "Rejets et relances"))
                register(id,"comptable",title,accountingPages.getValue(title))
            for((id,role,title) in listOf(Triple("099","pharmacie","Commandes"),Triple("105","comptable","Recettes"),
                Triple("109","comptable","Rapprochements"),Triple("114","gestionnaire_stock","Réceptions"),
                Triple("116","gestionnaire_stock","Inventaires"),Triple("117","gestionnaire_stock","Péremptions"),
                Triple("129","pharmacien","Dispensation")))
                register(id,role,title,requireNotNull(professionalRegister("pharmacy",role,title)))
            for((id,role,title) in listOf(Triple("092","caisse","Dossiers d’assurance"),
                Triple("113","gestionnaire_stock","Commandes fournisseurs"),Triple("138","promoteur","Crédits"),
                Triple("139","promoteur","Livraisons"),Triple("147","promoteur","Rappels de lots")))
                register(id,role,title,additionalRegisters("pharmacy",role).getValue(title))
        }
        check(targets.isEmpty() || seen==targets) { "Cibles absentes : ${targets-seen}" }
        check(errors.isEmpty()) { errors.joinToString() }
    }
}
