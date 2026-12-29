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
        val user=AuthAccount(member,"QA",role.value,org,"Atelier","multi_site_network",lang,listOf(a),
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
                        ErpScreen(false,target.value,api,s,repo,"QA",role.value,true,{}, {opened.value=it;target.value=it},{loggedOut.value=true},null,{},prefs,lang,{},{},"coiffure",{},false,0,{},{})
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
    @Test fun stockRemainsHidden(){
        role.value="hair_stylist"
        mount(AppRoute.MENU,"fr")
        ui.onNodeWithTag("ns-module-search").performScrollTo().performTextReplacement("stock")
        ui.onNodeWithTag("ns-module-search").performImeAction()
        ui.onNodeWithTag("ns-module-STOCK").assertDoesNotExist()
        check(opened.value!=AppRoute.STOCK)
        note("PASS RESTRICTED")
    }
    @Test fun popupFilterAndNavigation(){
        mount(AppRoute.MENU,"fr")
        val wide=android.os.Build.VERSION.SDK_INT>=35
        val root=ui.onRoot().fetchSemanticsNode().size
        note("GEOMETRY "+root.width+" x "+root.height)
        check(if(wide)root.width==1280 && root.height<=780 else root.width==780 && root.height>root.width)
        val bar=ui.onNodeWithTag("ns-nav-menu").assertIsSelected()
        val header=ui.onNodeWithTag("ns-header-actions").assertIsDisplayed()
        val initial=header.fetchSemanticsNode().boundsInRoot
        val input=ui.onNodeWithTag("ns-module-search")
        input.performScrollTo().performTextReplacement("ZZQA99999")
        input.performImeAction()
        ui.onNodeWithTag("ns-module-menu").performScrollToNode(hasText("Aucun résultat. Essayez un autre mot."))
        ui.onNodeWithText("Aucun résultat. Essayez un autre mot.").performScrollTo().assertIsDisplayed()
        ui.onNodeWithTag("ns-module-menu").performScrollToNode(hasTestTag("ns-module-search"))
        input.performScrollTo().assertTextContains("ZZQA99999")
        header.performClick()
        ui.onNodeWithTag("ns-header-theme").assertExists()
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        ui.waitForIdle()
        ui.onNodeWithTag("ns-header-theme").assertDoesNotExist()
        input.assertTextContains("ZZQA99999")
        check(initial==header.fetchSemanticsNode().boundsInRoot)
        bar.assertIsSelected()
        shot("CLOSED")
        ui.onNodeWithText("Effacer").performScrollTo().performClick()
        ui.onNodeWithText("Aucun résultat. Essayez un autre mot.").assertDoesNotExist()
        input.performTextReplacement("stock")
        input.performImeAction()
        input.assertTextContains("stock")
        shot("QUERY")
        ui.onNodeWithTag("ns-module-menu").performScrollToNode(hasTestTag("ns-module-STOCK"))
        ui.onNodeWithTag("ns-module-STOCK").assertIsDisplayed().performClick()
        ui.waitForIdle()
        check(opened.value==AppRoute.STOCK)
        ui.onNodeWithText("Stocks et consommables").assertIsDisplayed()
        shot("TARGET")
        note("PASS CONTEXT")
    }
}
