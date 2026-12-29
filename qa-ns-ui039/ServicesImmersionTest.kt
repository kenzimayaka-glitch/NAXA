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

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[26,35], application=android.app.Application::class, qualifiers="fr-rFR-w360dp-h740dp")
class ServicesImmersionTest {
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
    // Only the synthetic Compose test host with empty, never connected forms.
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
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) fun stablePhotoAndHeader() {
        var locale by mutableStateOf("fr")
        var day by mutableStateOf(true)
        ui.setContent {
            Surface(locale,day=day) {
                BrandEntrance(true){ LoginScreen(false,null,locale,{_,_,_->},{},{locale=it},day,{day=!day}) }
            }
        }
        ui.mainClock.advanceTimeBy(680)
        tag("services-brand").assertIsDisplayed()
        tag("access-stay").assertIsOff()
        tag("login-submit").assertIsNotEnabled()
        tag("services-accessibility").assertHasClickAction()
        tag("access-doc-0").assertHasClickAction()
        tag("access-doc-1").assertHasClickAction()
        val top=tag("access-header").fetchSemanticsNode().boundsInRoot
        draw("fr")
        tag("login-theme-toggle").performClick()
        draw("nuit")
        tag("activation-open").performScrollTo().performClick()
        ui.mainClock.advanceTimeBy(520)
        tag("personal-login").assertExists()
        tag("activation-code").assertExists()
        tag("activation-submit").assertIsNotEnabled()
        assertEquals(top,tag("access-header").fetchSemanticsNode().boundsInRoot)
        draw("activation")
        tag("activation-back").performScrollTo().performClick()
        ui.mainClock.advanceTimeBy(520)
        tag("access-language").performClick()
        tag("locale-ar").performClick()
        ui.waitForIdle()
        assertEquals("ar",locale)
        draw("ar")
    }
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) fun enlargedAccessAndRecovery(){
        var recover by mutableStateOf(false)
        ui.setContent { Surface("ar",true,false){
            LoginScreen(false,null,"ar",{_,_,_->},{recover=true},{},false,{},recovering=recover,onRecoveryBack={recover=false})
        }}
        tag("access-stay").assertIsOff().performScrollTo()
        ui.waitForIdle()
        tag("access-stay").performClick()
        ui.mainClock.advanceTimeBy(400)
        draw("large")
        tag("access-stay").assertIsOn()
        tag("access-account").performScrollTo().assertIsDisplayed()
        tag("access-recover").performScrollTo().performClick()
        ui.mainClock.advanceTimeBy(480)
        tag("login-password").assertDoesNotExist()
        tag("services-brand").assertIsDisplayed()
        ui.runOnIdle{ assertTrue(recover);recover=false }
        ui.mainClock.advanceTimeBy(480)
        tag("access-stay").assertIsOn()
        tag("login-password").performScrollTo().assertIsDisplayed()
    }
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) fun platformArabicControl(){
        val example="مرحبا بك في التطبيق"
        ui.setContent { Surface("ar") {
            androidx.compose.material3.Surface(Modifier.fillMaxSize()){
                Column {
                    Text(example)
                    androidx.compose.ui.viewinterop.AndroidView(factory={ctx->
                        android.widget.TextView(ctx).apply{
                            textLocale=Locale.forLanguageTag("ar")
                            textDirection=android.view.View.TEXT_DIRECTION_RTL
                            text=example
                            setTextColor(android.graphics.Color.BLACK)
                        }
                    },modifier=Modifier.fillMaxWidth())
                }
            }
        }}
        ui.onNodeWithText(example).assertExists()
        draw("reference")
    }
    @Test fun checkedSemanticsAndSubmission(){
        var expectation=false
        ui.setContent { Surface{ LoginScreen(false,null,"fr",{_,_,stay->expectation=stay},{},{},true,{}) } }
        val state=tag("access-stay")
        state.assertIsOff().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        state.assertIsOn()
        tag("login-identifier").performTextInput("SYNTHETIC")
        tag("login-password").performTextInput(java.util.UUID.randomUUID().toString())
        tag("login-submit").performScrollTo().performClick()
        ui.runOnIdle { assertTrue(expectation) }
    }
    @Test fun datesStayChronological(){
        val instant=AppointmentTime.parse("٢٠٢٨-٠٢-٢٩ ٠٨:٠٥")!!
        assertEquals("2028-02-29 08:05",AppointmentTime.format(instant))
        assertEquals(instant,AppointmentTime.parse("۲۰۲۸-۰۲-۲۹ ۰۸:۰۵"))
        assertNull(AppointmentTime.parse("٢٠٢٧-٠٢-٢٩ ٠٨:٠٥"))
        assertNull(AppointmentTime.parse("2028-02-29 24:05"))
        assertEquals("\u20662028-02-29\u2069",chronologicalLabel("2028-02-29",true))
    }
    @Test fun rtlRevenueSelectsRightmostFirst(){
        val points=listOf(-230L,0L,730L).mapIndexed{i,v->PerformancePoint("2028-02-2"+(i+1),v,0L,0L,null)}
        ui.setContent { Surface("ar",false,false){ Column {RevenueTrend(points,true,false);PaymentShares(listOf(0,123,47),false)} } }
        tag("revenue-chart").performTouchInput{ click(Offset(width*.92f,height*.5f)) }
        tag("revenue-period").assertTextContains("-230",substring=true)
        tag("revenue-chart").performTouchInput{ click(Offset(width*.12f,height*.5f)) }
        tag("revenue-period").assertTextContains("730",substring=true)
    }
    @Test fun completionRetryLastPage(){
        var attempts=0
        var left=0
        ui.setContent{ Surface{ DiscoveryExit("fr","A",{attempts++;if(attempts==1)error("offline")},{left++}) } }
        repeat(3){ ui.onNodeWithText("Suivant").performClick() }
        ui.onNodeWithText("Commencer").performClick()
        tag("discovery-error").assertIsDisplayed()
        assertEquals(0,left)
        ui.onNodeWithText("Passer").performClick()
        ui.waitForIdle()
        ui.onNodeWithText("Commencer").performClick()
        ui.runOnIdle{assertEquals(2,attempts);assertEquals(1,left)}
    }
    @Test fun staleCompletionCannotLeaveNewAccount(){
        var generation by mutableStateOf("A")
        val gate=CompletableDeferred<Unit>()
        var left=0
        ui.setContent{ Surface{ DiscoveryExit("fr",generation,{if(generation=="A")gate.await()},{left++}) } }
        ui.onNodeWithText("Passer").performClick()
        tag("discovery-saving").assertExists()
        ui.runOnIdle{ generation="B" }
        ui.runOnIdle{ gate.complete(Unit) }
        ui.runOnIdle{ assertEquals(0,left) }
        ui.onNodeWithText("Passer").performClick()
        ui.runOnIdle{ assertEquals(1,left) }
    }
}
