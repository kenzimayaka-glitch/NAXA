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
        if(Build.VERSION.SDK_INT==26) tag("terms-native-ar").assertIsDisplayed()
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
    @Config(shadows=[UnicodeBidiForOreo::class])
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) fun platformArabicControl(){
        val example="مرحبا بك في التطبيق"
        ui.setContent { Surface("ar") {
            androidx.compose.material3.Surface(Modifier.fillMaxSize()){
                Column {
                    Text(example,style=androidx.compose.material3.MaterialTheme.typography.headlineMedium)
                    Text(example,style=androidx.compose.ui.text.TextStyle(fontSize=24.sp,textDirection=androidx.compose.ui.text.style.TextDirection.Rtl,letterSpacing=0.sp,fontFamily=androidx.compose.ui.text.font.FontFamily.Default))
                    val ref=androidx.compose.ui.text.TextStyle(fontSize=20.sp,textDirection=androidx.compose.ui.text.style.TextDirection.Rtl,letterSpacing=0.sp,fontFamily=androidx.compose.ui.text.font.FontFamily.Default)
                    val styles=listOf(ref,ref.copy(fontWeight=androidx.compose.ui.text.font.FontWeight.Bold),
                        ref.copy(lineHeight=30.sp),ref.copy(fontSize=15.sp),ref.copy(fontSize=15.sp,fontWeight=androidx.compose.ui.text.font.FontWeight.Normal),
                        androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                        androidx.compose.material3.MaterialTheme.typography.labelLarge,
                        ref.copy(textDirection=androidx.compose.ui.text.style.TextDirection.ContentOrRtl))
                    styles.forEachIndexed { i,style->
                        Row(Modifier.fillMaxWidth()) {
                            Text(i.toString(),Modifier.width(30.dp))
                            Text(example,style=arabicStyle(style),modifier=Modifier.weight(1f),onTextLayout={ result ->
                                assertEquals(androidx.compose.ui.text.style.ResolvedTextDirection.Rtl,result.getParagraphDirection(0))
                            })
                        }
                    }
                    // Keep the untreated 30sp negative control alongside the eight real theme samples.
                    Text("30 "+example,style=ref.copy(lineHeight=30.sp),onTextLayout={ result ->
                        println("UNTREATED_30SP_API"+Build.VERSION.SDK_INT+"="+result.getParagraphDirection(0))
                    })
                    androidx.compose.ui.viewinterop.AndroidView(factory={ctx->
                        android.widget.TextView(ctx).apply{
                            textLocale=Locale.forLanguageTag("ar")
                            textDirection=android.view.View.TEXT_DIRECTION_RTL
                            textSize=26f
                            text=example
                            setTextColor(android.graphics.Color.BLACK)
                        }
                    },modifier=Modifier.fillMaxWidth())
                }
            }
        }}
        ui.onAllNodesWithText(example).assertCountEquals(10)
        draw("reference")
    }
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) fun checkedSemanticsAndSubmission(){
        var calls=0
        var expectation=false
        ui.setContent { Surface{ LoginScreen(false,null,"fr",{_,_,stay->calls++;expectation=stay},{},{},true,{}) } }
        val state=tag("access-stay")
        state.assertIsOff().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        state.assertIsOn()
        tag("login-identifier").performTextInput("SYNTHETIC")
        tag("login-password").performTextInput(java.util.UUID.randomUUID().toString())
        state.assertIsOn()
        tag("login-submit").assertIsEnabled().performScrollTo()
        ui.waitForIdle()
        tag("login-submit").performClick()
        ui.mainClock.advanceTimeBy(450)
        ui.runOnIdle { assertEquals(1,calls); assertTrue(expectation) }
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

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) fun motionAndFocusFrames() {
        ui.mainClock.autoAdvance=false
        try {
            ui.setContent{ Surface{ BrandEntrance(true){ LoginScreen(false,null,"fr",{_,_,_->},{},{},true,{}) } } }
            ui.mainClock.advanceTimeBy(64)
            draw("start")
            ui.mainClock.advanceTimeBy(190)
            draw("convergence")
            ui.mainClock.advanceTimeBy(500)
            val top=tag("access-header").fetchSemanticsNode().boundsInRoot
            val mark=tag("services-brand").fetchSemanticsNode().boundsInRoot
            tag("activation-open").assertIsDisplayed().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            // The nested BoxWithConstraints commits its subtree during Android
            // layout, not at the instant the semantics action is dispatched.
            var frames=0
            var waveFrames=0
            while(frames++ < 32 && waveFrames < 7) {
                ui.mainClock.advanceTimeByFrame()
                ui.waitForIdle()
                if(ui.onAllNodesWithTag("access-wave",useUnmergedTree=true).fetchSemanticsNodes().isNotEmpty())waveFrames++
            }
            draw("wave")
            ui.onNodeWithTag("access-wave",useUnmergedTree=true).assertExists()
            assertEquals(7,waveFrames)
            assertEquals(top,tag("access-header").fetchSemanticsNode().boundsInRoot)
            assertEquals(mark,tag("services-brand").fetchSemanticsNode().boundsInRoot)
            repeat(30){ui.mainClock.advanceTimeByFrame();ui.waitForIdle()}
            tag("activation-code").assertExists()
            tag("access-wave").assertDoesNotExist()
            assertEquals(top,tag("access-header").fetchSemanticsNode().boundsInRoot)
        } finally { ui.mainClock.autoAdvance=true }
    }
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) fun tabsAndPeriodsAtLargeScale() {
        val tabs=workspaceTabs(setOf(AppRoute.AGENDA,AppRoute.PRESSING,AppRoute.CASH))
        var selection by mutableStateOf(AppRoute.DASHBOARD)
        ui.setContent { Surface("fr",true,false){
            androidx.compose.material3.Surface(Modifier.fillMaxSize()){ Column(Modifier.fillMaxSize()){
                Column(Modifier.weight(1f)){
                    WorkspaceChoices(listOf("Jour","Mois"),"Jour",{it},{})
                    TargetRing(6200,10500)
                    TicketProgress("ready")
                }
                WorkspaceBar(tabs,selection,false){selection=it}
            }}
        } }
        ui.mainClock.advanceTimeBy(640)
        draw("navigation")
        tag("ns-nav-AGENDA").assertContentDescriptionEquals("Agenda")
        tag("ns-nav-DASHBOARD").assertIsSelected()
        tag("ns-nav-AGENDA").performClick()
        tag("ns-nav-AGENDA").assertIsSelected()
        tag("ns-nav-menu").performClick()
        ui.runOnIdle{ assertEquals(AppRoute.MENU,selection) }
    }
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) fun retryPreservesInputAndRights(){
        assertFalse(canAccessConfiguredRoute(AppRoute.SUBSCRIPTIONS,"cashier","pressing"))
        assertTrue(canAccessConfiguredRoute(AppRoute.CASH,"cashier","pressing"))
        assertFalse(canAccessConfiguredRoute(AppRoute.CHARGES,"network_manager","pressing"))
        assertFalse(canAccessConfiguredRoute(AppRoute.PRESSING,"promoter","garage"))
        val value=java.util.UUID.randomUUID().toString()
        var waiting by mutableStateOf(false)
        var rejected by mutableStateOf(false)
        var calls=0
        var kept=false
        ui.setContent { Surface("en") {
            LoginScreen(waiting,if(rejected)"Try again" else null,"en",{_,word,_->
                calls++
                kept=if(calls==1) word==value else word.length==value.length+1
                waiting=true
            },{},{},true,{})
        }}
        tag("login-identifier").performTextInput("SYNTHETIC")
        tag("login-password").performTextInput(value)
        tag("login-submit").assertIsEnabled().performScrollTo().performClick()
        ui.mainClock.advanceTimeBy(400)
        tag("login-submit").assertIsNotEnabled()
        ui.runOnIdle{assertTrue(kept);waiting=false;rejected=true}
        ui.onNodeWithText("Try again").assertExists()
        tag("login-password").performTextInput("a")
        tag("login-submit").performScrollTo().performClick()
        ui.mainClock.advanceTimeBy(400)
        ui.runOnIdle{assertEquals(2,calls);assertTrue(kept)}
    }
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) fun activationAliasAndTemporaryCode(){
        var calls=0
        val code=java.security.SecureRandom().nextInt(900000).plus(100000).toString()
        val word=java.util.UUID.randomUUID().toString()+"X9a"
        var verified=false
        ui.setContent{Surface{
            LoginScreen(false,null,"fr",{_,_,_->},{},{},true,{},activate={_,received,secret,alias->
                calls++
                verified=received==code && secret==word && alias.lowercase()=="alias.essai"
            })
        }}
        tag("activation-open").performScrollTo().performClick()
        ui.mainClock.advanceTimeBy(600)
        tag("login-identifier").performTextInput("SYNTHETIC")
        tag("personal-login").performTextInput("alias.essai")
        tag("activation-code").performTextInput(code)
        tag("activation-personal").performScrollTo().performTextInput(word)
        tag("activation-confirm").performScrollTo().performTextInput(word)
        tag("activation-submit").performScrollTo().performClick()
        ui.mainClock.advanceTimeBy(600)
        ui.runOnIdle{ assertEquals(1,calls);assertTrue(verified) }
        tag("login-submit").assertIsNotEnabled()
        tag("activation-code").assertDoesNotExist()
    }

    @Test fun businessDayMidnightAndDirection() {
        val rollover=java.time.Instant.parse("2028-02-29T23:03:00Z").toEpochMilli()
        assertEquals("01/03 00:03",businessTimestamp(rollover,false))
        assertEquals("\u206601/03/2028 00:03\u2069",businessTimestamp(rollover,true,true))
        assertEquals("29/02/2028 23:59",businessTimestamp(rollover-240000,false,true))
        assertEquals("2028-03-01 00:03",AppointmentTime.format(rollover))
    }
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) fun documentReturnKeepsInputAndNoConsent(){
        var calls=0
        ui.setContent { Surface("fr"){LoginScreen(false,null,"fr",{_,_,_->calls++},{},{},true,{})} }
        tag("login-identifier").performTextInput("SYNTHETIC")
        for(link in listOf("access-doc-0","access-doc-1")){
            tag(link).performScrollTo().performClick()
            ui.mainClock.advanceTimeBy(520)
            tag("access-document").assertIsDisplayed()
            tag("access-doc-close").assertIsDisplayed().performClick()
            ui.mainClock.advanceTimeBy(520)
            tag("login-identifier").assertTextContains("SYNTHETIC")
            tag("access-stay").assertIsOff()
        }
        ui.runOnIdle { assertEquals(0,calls) }
    }

    @Config(shadows=[UnicodeBidiForOreo::class])
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) fun mixedDirectionContract(){
        fun paragraph(value:String,heuristic:android.text.TextDirectionHeuristic=android.text.TextDirectionHeuristics.FIRSTSTRONG_LTR):android.text.Layout {
            val paint=android.text.TextPaint().apply{textSize=20f}
            return android.text.StaticLayout.Builder.obtain(value,0,value.length,paint,820).setTextDirection(heuristic).build()
        }
        val ar="مرحبا NS-0123456789AB"
        val mixed=paragraph(ar)
        assertEquals(-1,mixed.getParagraphDirection(0))
        assertTrue(mixed.isRtlCharAt(1))
        assertFalse(mixed.isRtlCharAt(ar.indexOf('N')))
        assertEquals(1,paragraph("Bonjour").getParagraphDirection(0))
        assertEquals(1,paragraph("NS-0123456789AB").getParagraphDirection(0))
        assertEquals(-1,paragraph("2028",android.text.TextDirectionHeuristics.FIRSTSTRONG_RTL).getParagraphDirection(0))
        assertEquals(1,paragraph("2028",android.text.TextDirectionHeuristics.FIRSTSTRONG_LTR).getParagraphDirection(0))
    }
}
