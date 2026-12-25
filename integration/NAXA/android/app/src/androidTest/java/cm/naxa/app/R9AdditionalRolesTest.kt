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

@RunWith(AndroidJUnit4::class)
class R9AdditionalRolesTest {
    @Test fun nativeJourneys(){
        val inst=InstrumentationRegistry.getInstrumentation()
        val root="http://127.0.0.1:3000"
        check(BuildConfig.DEBUG && BuildConfig.NAXA_BASE_URL==root && BuildConfig.SUPABASE_URL==root)
        val ctx=inst.targetContext
        check(ctx.packageName=="cm.naxa.app.alpha4")
        val d=UiDevice.getInstance(inst)
        val ledger=File(ctx.filesDir,"roles.tsv").apply {writeText("")}
        val failures=mutableListOf<String>()
        val uid="30000000-0000-4000-8000-000000000001"
        val site="10000000-0000-4000-8000-000000000001"
        val targets=InstrumentationRegistry.getArguments().getString("ids")!!.split(",")
        ActivityScenario.launch(MainActivity::class.java).use { a ->
            val u=mutableStateOf<Pair<String,@Composable ()->Unit>?>(null)
            a.onActivity { activity -> activity.setContent {
                NaxaTheme { Surface(Modifier.fillMaxSize().safeDrawingPadding()) {
                    u.value?.let{(id,body)->key(id){body()}}
                }}
            }}
            fun node(s:String):UiObject2 {
                repeat(26){
                    val seen=runCatching{d.findObject(By.textContains(s))?.takeUnless{it.visibleBounds.isEmpty}}.getOrNull()
                    if(seen!=null)return seen
                    Thread.sleep(250)
                }
                error("absent "+s)
            }
            fun tap(s:String){node(s).click(); Thread.sleep(550)}
            fun fill(index:Int,value:String){
                val selector=By.clazz("android.widget.EditText")
                check(d.wait(Until.hasObject(selector),4000))
                val field=d.findObjects(selector).sortedBy{it.visibleBounds.top}[index]
                field.text=value
                Thread.sleep(600)
            }
            fun runView(id:String,role:String,body:@Composable (NativeOperations)->Unit,assertions:()->Unit){
                if (id !in targets)return
                val result=runCatching {
                    a.onActivity { act ->
                        val store=SecureTokenStore(act)
                        store.save(role+"-test","refresh-test")
                        val p=NaxaProfile(uid,role,true,activePharmacyId=if(role=="pharmacien")site else null)
                        val ops=NativeOperations(AuthRepository(store),p)
                        val content:@Composable ()->Unit={body(ops)}
                        u.value=Pair(id,content)
                    }
                    Thread.sleep(1000)
                    assertions()
                    d.waitForIdle(1500)
                    check(d.currentPackageName==ctx.packageName)
                    check(d.takeScreenshot(File(ctx.filesDir,"roles-"+id+".png")))
                }
                val msg=result.exceptionOrNull()?.javaClass?.simpleName.orEmpty()+" "+result.exceptionOrNull()?.message.orEmpty()
                ledger.appendText(id+"\t"+role+"\t"+(if(result.isSuccess)"OK" else "FAIL "+msg)+"\n")
                if(result.isFailure){
                    failures.add(id)
                    d.dumpWindowHierarchy(File(ctx.filesDir,"roles-"+id+".xml"))
                }
            }
            runView("new-rx","pharmacien",{ NativePharmacistSections(it,{}) }){
                node("Émettre une prescription")
                node("Nom du patient")
                node("Quantité entière")
            }
            runView("new-prep","pharmacien",{ NativePharmacistSections(it,{}) }){
                node("Émettre une prescription")
                tap("Préparations")
                node("abcd0001")
                node("Notes de préparation")
                node("Enregistrer la préparation")
            }
            runView("new-history","pharmacien",{ NativePharmacistSections(it,{}) }){
                node("Émettre une prescription")
                tap("Historique")
                node("Opérations visibles")
                node("abcd0001")
                node("abcd0002")
            }
            runView("new-report","pharmacien",{ NativePharmacistSections(it,{}) }){
                node("Émettre une prescription")
                tap("Rapports")
                node("Indicateurs sur les dossiers chargés")
                node("En attente · 1")
                node("Exporter le journal CSV")
            }
            runView("new-reject","admin",{ NativePharmacistSections(it,{}) }){
                node("Poste Pharmacien requis")
                check(!d.hasObject(By.textContains("Émettre une prescription")))
            }
            runView("004","client",{ NativeAccountFlow(false,it.auth,{}) }){
                node("Retrouver mon compte")
                fill(0,"synthetic@example.invalid")
                tap("Recevoir mon code")
                node("Vérifier mon adresse")
                fill(0,"135792")
                tap("Vérifier mon code")
                node("Code vérifié")
                node("Confirmation")
                node("Modifier mon mot de passe")
            }
            runView("016","admin",{StaffSupportPage(it,{})}){
                node("Confirmez votre mot de passe")
                fill(0,"Synthetic1!")
                tap("Se connecter")
                tap("Messagerie")
                node("Accueil officine fictive")
                d.waitForIdle(1400)
                node("Messagerie")
            }
            runView("018","admin",{ ops->
                var network by remember {mutableStateOf(true)}
                val dashboard=remember{AdminDashboardRepository(SecureTokenStore(ctx))}
                if(network) GovernancePage(ops,{network=false})
                else NativeAdminWorkspaceScreen(dashboard,ops,null,{},onLogout={})
            }){
                tap("Pharmaciens · Tableau de bord")
                node("Mon réseau")
            }
            runView("019","admin",{RegisterPage(it,Register.OFFICE,"Gestion des pharmacies")}){
                tap("Officine Mont")
                node("Détail")
                node("Officine Mont")
                node("Douala")
            }
            runView("067","support_agent",{StaffAgentLogin({})}){
                node("Nom d’utilisateur Agent")
                fill(0,"agentqa")
                fill(1,"Synthetic1!")
                tap("Se connecter")
                node("Mes dossiers")
                tap("Accueil officine fictive")
                node("Rappel de prise en charge")
                node("Envoyer la réponse")
                check(!d.hasObject(By.textContains("Note à masquer")))
            }
            runView("091","pharmacien",{NativeProfessionalWorkspaceScreen(it.profile,"pharmacy",it.auth,{},{},onLogout={})}){
                node("Accueil")
                node("Nouvelle consultation")
            }
            runView("165","client",{FollowUpPage(it,{})}){
                tap("Disponibilités et convention")
                node("Convention indépendante")
                node("Aucun Partenaire indépendant actif")
            }
            runView("167","client",{FollowUpPage(it,{})}){
                node("Patients suivis")
                node("Patient FFFA0001")
                node("1 dossiers partagés")
            }
        }
        check(failures.isEmpty()){failures.toString()}
    }
}
