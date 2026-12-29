package cm.naxa.naxaservices

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import cm.naxa.naxaservices.auth.*
import cm.naxa.naxaservices.data.*
import java.util.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ServicesDepth {
    @get:Rule val ui=createAndroidComposeRule<ComponentActivity>()
    private val org=UUID.randomUUID().toString()
    private val member=UUID.randomUUID().toString()
    private val a=UUID.randomUUID().toString()
    private val b=UUID.randomUUID().toString()
    private val sites=mutableStateOf(listOf(a,b))
    private val role=mutableStateOf("promoter")
    private lateinit var db:NsServicesDatabase
    private lateinit var repo:NaxaServicesLocalRepository
    private fun note(value:String) { android.util.Log.i("NsDepth",value) }
    @Before fun start(){
        db=Room.inMemoryDatabaseBuilder(ui.activity.applicationContext,NsServicesDatabase::class.java).allowMainThreadQueries().build()
        repo=NaxaServicesLocalRepository(db,LocalQueueOwner(org,member,"synthetic"))
    }
    @After fun close(){db.close()}
    private val target=mutableStateOf(AppRoute.MENU)
    private val offline=mutableStateOf(false)
    private val opened=mutableStateOf<AppRoute?>(null)
    private val loggedOut=mutableStateOf(false)

    private fun mount(d:AppRoute, lang:String="fr") {
        check(BuildConfig.AUTH_FUNCTION_URL.isBlank())
        val ctx=ui.activity
        val config=android.content.res.Configuration(ctx.resources.configuration).apply{setLocale(Locale.forLanguageTag(lang))}
        val local=workspaceContext(ctx,config)
        val api=AuthApi(local)
        val prefs=NaxaServicesPreferences(local)
        val user=AuthAccount(member,"QA","promoter",org,"Atelier","multi_site_network",lang,listOf(a),
            listOf(AuthSite(a,"","Nord","","")),"coiffure")
        val s=AuthSession("","",3600L,false,user,"synthetic")
        target.value=d
        ui.setContent {
            CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides local,
                LocalLayoutDirection provides if(lang=="ar") LayoutDirection.Rtl else LayoutDirection.Ltr,
                androidx.activity.compose.LocalActivityResultRegistryOwner provides ctx){
                NaxaServicesTheme(light=lang!="ar"){
                    Surface(Modifier.fillMaxSize()){
                        val root=Modifier.testTag("page")
                        when(d){
                            AppRoute.HELP -> SupportContent(root,repo,s)
                            AppRoute.LIVECHAT -> LivechatContent(root,repo,s)
                            AppRoute.SERVICES -> ServicesCatalogContent(root,repo,s)
                            AppRoute.SETTINGS -> SettingsContent(root,repo,s,api,true,{})
                            else -> ErpScreen(false,target.value,api,s,repo,"QA",user.roleCode,true,{}, {opened.value=it;target.value=it},{loggedOut.value=true},null,{},prefs,lang,{},{},"coiffure",{},false,0,{},{})
                        }
                    }
                }
            }
        }
        ui.waitForIdle()
    }
    private fun shot(name:String) {
        val img=ui.onRoot().captureToImage().asAndroidBitmap()
        ui.activity.openFileOutput("qa-"+name+".png",0).use {check(img.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))}
        note("DISPLAY "+name)
    }
    private fun find(m:SemanticsMatcher):SemanticsNodeInteraction {
        ui.onNodeWithTag("page").performScrollToNode(m)
        return ui.onNode(m).performScrollTo()
    }
    private fun tag(t:String)=find(hasTestTag(t))
    private fun count()=runBlocking {repo.dao.observeOwnedSupportRequests(org,member,"synthetic",a).first().size}
    private fun refuse(lang:String,label:String,id:String){
        mount(AppRoute.LIVECHAT,lang)
        tag("support-subject").performTextReplacement("QA")
        tag("support-body").performTextReplacement("123456789")
        tag("support-save").performClick()
        tag("support-error").assertIsDisplayed().assertTextEquals(label)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion,LiveRegionMode.Assertive))
        check(count()==0)
        shot(id)
        ui.onNodeWithTag("support-body").assertTextContains("123456789")
        tag("support-body").performTextReplacement("1234567890")
        ui.onNodeWithTag("support-error").assertDoesNotExist()
        check(count()==0)
        if(lang=="en"){
            tag("support-save").performClick()
            ui.waitUntil(5000){count()==1}
            tag("support-success").assertTextEquals("Request saved, pending delivery.")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion,LiveRegionMode.Polite))
            val item=runBlocking {repo.dao.observeOwnedSupportRequests(org,member,"synthetic",a).first().single()}
            check(item.state=="local_draft" && item.priority=="normal")
            find(hasText("QA · Pending delivery")).assertIsDisplayed()
            check(count()==1)
            shot("PENDING")
        }
        note("PASS "+id)
    }
    @Test fun english()=refuse("en","Enter a subject and a message of at least 10 characters.","EN")
    @Test fun fulfulde()=refuse("ff-CM","Winndu ko ɗaɓɓitaa e ɓatakuru binndi 10 walla ɓuri.","FF")
    @Test fun arabic()=refuse("ar","أدخل موضوعًا ونصًا من عشرة أحرف على الأقل.","AR")
    @Test fun languages(){
        mount(AppRoute.SETTINGS)
        tag("settings-languages").assertTextContains("Français / English / Fulfulde / العربية",substring=true)
        shot("SETTINGS")
        note("PASS SETTINGS")
    }
    @Test fun recoveryFailureIsNotEmpty(){
        mount(AppRoute.SECURITY)
        ui.waitUntil(7000){ui.onAllNodesWithTag("recovery-list-error").fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithTag("recovery-list-error").assertIsDisplayed()
        ui.onNodeWithText("Aucune demande en attente dans ton périmètre.").assertDoesNotExist()
        ui.onNodeWithText("Actualiser la file").assertIsEnabled().performClick()
        ui.waitForIdle()
        ui.waitUntil(7000){ui.onAllNodesWithTag("recovery-list-error").fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithText("Aucune demande en attente dans ton périmètre.").assertDoesNotExist()
        shot("SECURITY")
        note("PASS SECURITY")
    }
    @Test fun priority(){
        mount(AppRoute.HELP)
        tag("priority-normal").assertIsSelected()
        tag("priority-high").assertIsNotSelected().performClick()
        tag("priority-high").assertIsSelected().assertTextContains("Haute",substring=true)
        tag("priority-normal").assertIsNotSelected()
        find(hasText("Enregistrer la demande")).assertIsNotEnabled()
        check(count()==0)
        shot("PRIORITY")
        note("PASS PRIORITY")
    }
    @Test fun missingPrice(){
        mount(AppRoute.SERVICES)
        find(hasText("Nom de la prestation / produit") and hasSetTextAction()).performTextReplacement("QA")
        find(hasText("Ajouter au catalogue")).assertIsNotEnabled()
        find(hasText("Prix unitaire (FCFA)") and hasSetTextAction()).performTextReplacement("0")
        find(hasText("Ajouter au catalogue")).assertIsEnabled()
        find(hasText("Prix unitaire (FCFA)") and hasSetTextAction()).performTextReplacement("")
        find(hasText("Ajouter au catalogue")).assertIsNotEnabled()
        shot("CATALOGUE")
        note("PASS CATALOGUE")
    }
}
