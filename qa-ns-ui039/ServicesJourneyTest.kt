package cm.naxa.naxaservices

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.*
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.Locale
import org.json.JSONObject
import cm.naxa.naxaservices.auth.*
import cm.naxa.naxaservices.data.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.OnBackPressedDispatcher


// Test-only fallback for Robolectric 4.14.1's ShadowAndroidBidi (constant LTR through 27).
// Retain Android's signed direction requests and the per-character embedding levels.
@org.robolectric.annotation.Implements(className="android.text.AndroidBidi",isInAndroidSdk=false,maxSdk=27)
class UnicodeBidiForOreo {
    companion object {
        @JvmStatic @org.robolectric.annotation.Implementation(maxSdk=27)
        fun bidi(direction:Int, chars:CharArray, levels:ByteArray, count:Int, haveInfo:Boolean):Int {
            require(count in 0..chars.size && levels.size>=count)
            val flags=when(direction){
                -1->java.text.Bidi.DIRECTION_RIGHT_TO_LEFT
                -2->java.text.Bidi.DIRECTION_DEFAULT_RIGHT_TO_LEFT
                2->java.text.Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT
                else->java.text.Bidi.DIRECTION_LEFT_TO_RIGHT
            }
            val analysis=java.text.Bidi(String(chars,0,count),flags)
            repeat(count){levels[it]=analysis.getLevelAt(it).toByte()}
            return if(analysis.baseIsLeftToRight()) android.text.Layout.DIR_LEFT_TO_RIGHT else android.text.Layout.DIR_RIGHT_TO_LEFT
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(shadows=[UnicodeBidiForOreo::class],sdk=[26,35], application=android.app.Application::class, qualifiers="fr-rFR-w360dp-h740dp")
class ServicesJourneyTest {
    @get:Rule val ui=createComposeRule()
    private fun tag(id:String)=ui.onNodeWithTag(id)
    private lateinit var view:android.view.View
    @Composable private fun Surface(language:String="fr",large:Boolean=false,day:Boolean=true,body:@Composable ()->Unit){
        val base=LocalContext.current
        val config=remember(language,large){ android.content.res.Configuration(base.resources.configuration).apply{
            setLocale(Locale.forLanguageTag(language))
            fontScale=if(large)2f else 1f
        }}
        val host=remember(config){ workspaceContext(base,config) }
        val density=LocalDensity.current.density
        view=LocalView.current
        CompositionLocalProvider(LocalDensity provides Density(density,config.fontScale),LocalConfiguration provides config,
            LocalLayoutDirection provides if(language=="ar")LayoutDirection.Rtl else LayoutDirection.Ltr,LocalContext provides host){
            NaxaServicesTheme(light=day){ body() }
        }
    }
    // Only the synthetic Compose test host with local synthetic data only.
    private fun draw(name:String) {
        ui.runOnIdle {
            val bitmap=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            val colors=mutableSetOf<Int>()
            for(y in 0 until bitmap.height step 7) for(x in 0 until bitmap.width step 7)colors.add(bitmap.getPixel(x,y))
            assertTrue("empty frame",colors.size>24)
            val dir=File(System.getenv("RUNNER_TEMP"),"evidence")
            dir.mkdirs()
            File(dir,"api"+Build.VERSION.SDK_INT+"-"+name+".png").outputStream().use{check(bitmap.compress(Bitmap.CompressFormat.PNG,100,it))}
            bitmap.recycle()
        }
    }
    private val site="s1"
    private val program="11111111-2222-4444-8888-333333333333"
    private val card="22222222-2222-4444-8888-333333333333"
    private fun session(lang:String,role:String="promoter",sites:List<String> = listOf(site))=AuthSession(
        "", "",3600,false,AuthAccount("NS-DEMO","Atelier","$role","lab","Atelier","solo",lang,
        sites,sites.map{AuthSite(it,"S","Centre","","")},"pressing",cardGrants=mapOf("$site:points" to program)))
    private val context get()=org.robolectric.RuntimeEnvironment.getApplication()
    private val db by lazy {androidx.room.Room.inMemoryDatabaseBuilder(context,NsServicesDatabase::class.java).allowMainThreadQueries().build()}
    private val repo by lazy {NaxaServicesLocalRepository(db,LocalQueueOwner("lab","NS-DEMO","local"))}
    private fun visible(s:String)=ui.onNodeWithText(s,substring=true)
    private fun waitFor(s:String){
        ui.waitUntil(12000){ui.onAllNodes(hasText(s,substring=true)).fetchSemanticsNodes().isNotEmpty()}
    }
    @Composable private fun Sheet(content:@Composable ()->Unit){
        androidx.compose.material3.Surface(Modifier.fillMaxSize()){
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){content()}
        }
    }
    @Test fun searchMenuServiceAndInventory(){
        val user=session("en")
        val api=AuthApi(context)
        val prefs=NaxaServicesPreferences(context)
        var route by mutableStateOf(AppRoute.MENU)
        lateinit var back:OnBackPressedDispatcher
        ui.setContent { Surface("en",false,false) {
            back=LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            ErpScreen(true,route,api,user,repo,"Atelier","promoter",false,{}, {route=it},
                {error("logout")},null,{},prefs,"en",{},{},"pressing",{},false,0,{},{})
        } }
        tag("ns-module-search").performTextInput("zzzz-no-task")
        tag("ns-module-search").performImeAction()
        tag("ns-module-search").assertIsNotFocused()
        visible("No results").assertIsDisplayed()
        draw("menu-none")
        ui.onNodeWithText("Clear").performClick()
        for((name,title) in listOf("SERVICES" to "Activity service catalogue","STOCK" to "Inventory")){
            tag("ns-module-menu").performScrollToNode(hasTestTag("ns-module-"+name))
            tag("ns-module-"+name).performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
            ui.mainClock.advanceTimeBy(850)
            ui.runOnIdle{assertEquals(name,route.name)}
            // Wait for all post-navigation Room emissions and the target's first layout.
            for(frame in 1..8){ui.mainClock.advanceTimeByFrame();ui.waitForIdle()}
            draw(name.lowercase(Locale.ROOT))
            ui.onNodeWithText(title).assertIsDisplayed()
            if(name=="STOCK")tag("stock-heading").assertIsDisplayed()
            ui.runOnIdle {back.onBackPressed()}
            ui.mainClock.advanceTimeBy(800)
            tag("ns-module-menu").assertExists()
        }
    }

    private fun readerPanel(lang:String) {
        tag("services-accessibility").assertHeightIsAtLeast(48.dp).performClick()
        ui.mainClock.advanceTimeBy(500)
        tag("reader-status").assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion,LiveRegionMode.Polite))
        tag("reader-status").assertTextContains(if(lang=="ar") "لم يتم رصد TalkBack" else "TalkBack non détecté")
        tag("reader-settings").performScrollTo().assertHasClickAction().assertHeightIsAtLeast(48.dp)
        assertEquals(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS,talkBackSettings().action)
        val host=view
        try {
            ui.runOnIdle {view=requireNotNull(requireNotNull(org.robolectric.shadows.ShadowDialog.getLatestDialog()).window).decorView}
            draw("reader-"+lang)
        }finally{view=host}
        tag("reader-close").performScrollTo().assertIsDisplayed().performClick()
        ui.mainClock.advanceTimeBy(480)
        tag("reader-status").assertDoesNotExist()
    }
    @Test fun readerFromWorkspaceArabic(){
        val user=session("ar","receptionist")
        val api=AuthApi(context)
        val prefs=NaxaServicesPreferences(context)
        var route by mutableStateOf(AppRoute.AGENDA)
        ui.setContent { Surface("ar",false,false) {
            ErpScreen(true,route,api,user,repo,"Atelier","receptionist",false,{}, {route=it},
                {error("logout")},null,{},prefs,"ar",{},{},"pressing",{},false,0,{},{})
        } }
        tag("ns-nav-CASH").assertDoesNotExist()
        tag("ns-header-actions").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp).performClick()
        ui.mainClock.advanceTimeBy(480)
        tag("services-accessibility").assertHeightIsAtLeast(48.dp)
        readerPanel("ar")
        ui.runOnIdle {assertEquals(AppRoute.AGENDA,route)}
    }
}
