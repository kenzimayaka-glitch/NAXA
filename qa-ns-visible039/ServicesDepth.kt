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
                LocalDensity provides androidx.compose.ui.unit.Density(LocalDensity.current.density,if(lang=="ar")2f else 1f),
                LocalLayoutDirection provides if(lang=="ar") LayoutDirection.Rtl else LayoutDirection.Ltr,
                androidx.activity.compose.LocalActivityResultRegistryOwner provides ctx){
                NaxaServicesTheme(light=lang!="ar"){
                    Surface(Modifier.fillMaxSize()){
                        ErpScreen(false,target.value,api,s,repo,"QA",user.roleCode,true,{}, {opened.value=it;target.value=it},{loggedOut.value=true},null,{},prefs,lang,{},{},"coiffure",{},false,0,{},{})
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
        val lists=ui.onAllNodes(hasScrollToIndexAction())
        val list=(0 until lists.fetchSemanticsNodes().size).map{lists[it]}.first{it.isDisplayed()}
        list.performScrollToNode(m)
        return ui.onNode(m).performScrollTo()
    }
    private fun inside(m:SemanticsMatcher,id:String){
        find(m).assertIsDisplayed()
        ui.waitForIdle()
        val target=ui.onNode(m).fetchSemanticsNode()
        val box=target.boundsInRoot
        val bottom=ui.onNodeWithTag("ns-nav-DASHBOARD").fetchSemanticsNode().boundsInRoot
        val header=ui.onNodeWithTag("ns-header-actions").fetchSemanticsNode().boundsInRoot
        note("VIEW "+id+" top="+box.top+" height="+box.height+" real="+target.size.height+" bottom="+box.bottom+" header="+header.bottom+" nav="+bottom.top)
        check(box.height>=target.size.height-1f && box.height>0)
        check(box.top>=header.bottom-1f && box.bottom<=bottom.top+1f)
        shot(id)
        note("PASS "+id)
    }
    private fun chat(lang:String,id:String){
        mount(AppRoute.LIVECHAT,lang)
        find(hasTestTag("support-save")).assertIsEnabled().performClick()
        inside(hasTestTag("support-error"),id)
    }
    @Test fun chatDark()=chat("ar","CHATAR")
    @Test fun chatLight()=chat("en","CHATEN")
    @Test fun serviceAction(){
        mount(AppRoute.SERVICES)
        inside(hasText("Ajouter au catalogue"),"ADD")
        ui.onNodeWithText("Ajouter au catalogue").assertIsNotEnabled()
    }
    @Test fun priorityAction(){
        mount(AppRoute.HELP)
        inside(hasTestTag("priority-high"),"LEVEL")
        ui.onNodeWithTag("priority-high").assertIsEnabled().assertHeightIsAtLeast(androidx.compose.ui.unit.Dp(48f))
    }
}
