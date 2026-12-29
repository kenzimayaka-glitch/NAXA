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
    private fun terms(lang:String,id:String){
        ui.setContent{
            NaxaServicesTheme(light=lang!="ar"){
                CompositionLocalProvider(
                    LocalDensity provides androidx.compose.ui.unit.Density(LocalDensity.current.density,2f),
                    LocalLayoutDirection provides if(lang=="ar") LayoutDirection.Rtl else LayoutDirection.Ltr
                ){
                    Surface(Modifier.fillMaxSize()){Column { AccessTerms(lang) }}
                }
            }
        }
        val documents=mutableSetOf<String>()
        for(i in 0..1){
            val button=ui.onNodeWithTag("access-doc-"+i)
            button.assertHasClickAction().assertIsDisplayed().performClick()
            val content=ui.onNodeWithTag("access-document").assertIsDisplayed()
            val value=content.fetchSemanticsNode().config[SemanticsProperties.Text].joinToString(""){it.text}
            check(value.length>350)
            check(documents.add(value))
            if(lang=="ar")check(value.any{it.code in 0x0600..0x06FF})
            content.performTouchInput {swipeUp()}
            ui.onNodeWithTag("access-doc-close").assertIsDisplayed().performClick()
            ui.onNodeWithTag("access-document").assertDoesNotExist()
            button.assertIsDisplayed()
        }
        shot(id)
        note("PASS "+id)
    }
    @Test fun termsFr()=terms("fr","LAWFR")
    @Test fun termsAr()=terms("ar","LAWAR")
    @Test fun discovery(){
        val done=mutableStateOf(false)
        val slow=kotlinx.coroutines.CompletableDeferred<Unit>()
        var writes=0
        var leaves=0
        ui.setContent{NaxaServicesTheme(light=true){Surface(Modifier.fillMaxSize()){
            if(!done.value) DiscoveryExit("fr","synthetic",{
                writes++
                if(writes==1){
                    slow.await()
                    throw java.io.IOException()
                }
            },{leaves++;done.value=true}) else androidx.compose.material3.Text("Destination témoin")
        }}}
        repeat(3){ui.onNodeWithText("Suivant").assertIsDisplayed().performClick();ui.waitForIdle()}
        ui.onNodeWithText("Passer").assertIsDisplayed().performClick()
        ui.onNodeWithTag("discovery-saving").assertIsDisplayed()
        ui.onNodeWithText("Commencer").assertIsDisplayed().performClick()
        ui.runOnIdle {check(writes==1 && leaves==0); slow.complete(Unit)}
        ui.waitUntil(5000){ui.onAllNodesWithTag("discovery-error").fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithTag("discovery-error").assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion,LiveRegionMode.Assertive))
        shot("RETRY")
        ui.onNodeWithText("Commencer").assertIsDisplayed().performClick()
        ui.onNodeWithText("Destination témoin").assertIsDisplayed()
        ui.onNodeWithTag("discovery-error").assertDoesNotExist()
        check(writes==2 && leaves==1)
        note("PASS RETRY")
    }
}
