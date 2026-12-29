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
    @Test fun profileToLoyaltyLargeArabicAndSystemBack(){
        val user=session("ar")
        val api=AuthApi(context)
        val prefs=NaxaServicesPreferences(context)
        lateinit var back:OnBackPressedDispatcher
        ui.setContent { Surface("ar",true,false){
            back=LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            androidx.compose.material3.Surface(Modifier.fillMaxSize()) {
                ProfileContent(Modifier.padding(top=48.dp,bottom=58.dp),user,api,"pressing",repo,prefs,{error("wrong route")},{error("logout")})
            }
        } }
        visible("التنظيف والكي").assertExists()
        waitFor("الصورة غير متاحة")
        visible("اختيار صورة").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        visible("Choisir une photo").assertDoesNotExist()
        draw("profile-ar")
        val link="برنامج الولاء"
        tag("ns-profile-list").performScrollToNode(hasText(link))
        visible(link).performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
        tag("loyalty-back").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        visible("لا نقاط للمسح وحده").assertIsDisplayed()
        val bounds=tag("loyalty-list").getUnclippedBoundsInRoot()
        assertTrue(bounds.top>=47.dp && bounds.bottom<=683.dp)
        draw("loyalty-ar")
        tag("loyalty-list").performScrollToNode(hasTestTag("program-visits"))
        tag("program-visits").performScrollTo().performClick().assertIsSelected()
        tag("program-points").assertIsNotSelected()
        draw("program-ar")
        ui.runOnIdle { back.onBackPressed() }
        tag("ns-profile-list").assertExists()
        tag("loyalty-list").assertDoesNotExist()
    }
    @Test fun localMetricsWithoutCommitEnglish(){
        val connected=session("en")
        val user=connected.copy(account=connected.account.copy(cardGrants=emptyMap()))
        runBlocking { repo.ensureDefaultLoyaltyPrograms("lab","pressing") }
        ui.setContent { Surface("en",true,true){
            androidx.compose.material3.Surface(Modifier.fillMaxSize()){
                LoyaltyProgramsContent(Modifier,repo,user,"pressing",{})
            }
        } }
        tag("loyalty-list").performScrollToNode(hasTestTag("metric-spend"))
        tag("metric-spend").performScrollTo().assertHeightIsAtLeast(48.dp).assertIsNotSelected().performClick().assertIsSelected()
        visible("Amount spent").assertIsDisplayed()
        tag("metric-visits").assertIsNotSelected()
        draw("metric-en")
        assertEquals("points",runBlocking {repo.dao.findLoyaltyProgram("lab","pressing","points")!!.metricCode})
    }
    @Test fun noSiteAndRestrictedRole(){
        var user by mutableStateOf(session("fr",sites=emptyList()))
        var count=0
        ui.setContent { Surface { androidx.compose.material3.Surface(Modifier.fillMaxSize()){
            LoyaltyProgramsContent(Modifier,repo,user,"pressing",{count++})
        } } }
        visible("Aucun site accessible").assertIsDisplayed()
        tag("loyalty-list").assertDoesNotExist()
        tag("loyalty-unavailable").assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion,LiveRegionMode.Polite))
        draw("no-site")
        ui.runOnIdle { user=session("fr","cashier") }
        visible("réservée au promoteur").assertIsDisplayed()
        tag("loyalty-list").assertDoesNotExist()
        visible("Retour").performClick()
        ui.runOnIdle { assertEquals(1,count) }
    }
    @Test fun emptyProfileHistoryAndNavigation(){
        val user=session("en","cashier")
        val api=AuthApi(context)
        val prefs=NaxaServicesPreferences(context)
        var route:AppRoute?=null
        ui.setContent { Surface("en"){ androidx.compose.material3.Surface(Modifier.fillMaxSize()) {
            ProfileContent(Modifier,user,api,"pressing",repo,prefs,{route=it},{error("logout")})
        } } }
        tag("ns-profile-list").performScrollToNode(hasTestTag("profile-history-empty"))
        tag("profile-history-empty").assertIsDisplayed()
        visible("Loyalty program").assertDoesNotExist()
        visible("FAQ and support").assertExists()
        draw("profile-empty")
        tag("ns-profile-list").performScrollToNode(hasText("Notification centre"))
        visible("Accounts, devices and access").assertDoesNotExist()
        visible("Subscription and payment").assertDoesNotExist()
        visible("Notification centre").performScrollTo().performClick()
        ui.runOnIdle { assertEquals(AppRoute.NOTIFICATIONS,route) }
    }
    @Test fun connectedCardDelayedRefusalRetryAndSourceChange(){
        val user=session("fr").copy(accessToken="test-only")
        val gate=CompletableDeferred<Unit>()
        val item=listOf("sale:"+program to "OP-TEST")
        var sources by mutableStateOf(item)
        var calls=0
        ui.setContent { Surface { Sheet {
            ConnectedCard(user,site,program,sources){body,_->
                check(body.getString("action")=="read")
                check(body.getString("card")==card)
                calls++
                if(calls==1){gate.await();error("synthetic refusal")}
                JSONObject().put("card",card).put("brand","Atelier").put("site","Centre").put("program","Club")
                    .put("available",0).put("used",0).put("target",100).put("cumulative",5)
                    .put("review",0).put("benefit","Remise").put("reminders",false)
            }
        } } }
        val refresh="Actualiser la carte"
        visible(refresh).assertIsNotEnabled()
        ui.onNode(hasSetTextAction()).performTextInput(card)
        visible(refresh).performScrollTo().performClick()
        visible(refresh).assertIsNotEnabled()
        ui.onNodeWithContentDescription("Vérification de la carte").assertExists()
        draw("card-wait")
        gate.complete(Unit)
        waitFor("Vérification impossible")
        visible("Vérification impossible").assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion,LiveRegionMode.Polite))
        draw("card-error")
        visible(refresh).performClick()
        waitFor("Vue actualisée")
        visible("Vérification impossible").assertDoesNotExist()
        visible("OP-TEST").performScrollTo().performClick()
        visible("Confirmer").assertIsDisplayed()
        ui.runOnIdle {sources=emptyList()}
        visible("Confirmer").assertDoesNotExist()
        visible("Aucune opération éligible").performScrollTo().assertIsDisplayed()
        draw("card-empty")
        ui.runOnIdle {sources=item}
        visible("Confirmer").assertDoesNotExist()
        visible("OP-TEST").assertExists()
        ui.onNode(hasSetTextAction()).performTextClearance()
        visible("Vue actualisée").assertDoesNotExist()
        visible("OP-TEST").assertDoesNotExist()
        visible(refresh).assertIsNotEnabled()
        ui.runOnIdle {assertEquals(2,calls)}
    }
    @Test fun consentAndWithdrawalLocalLedgerAndMotion(){
        val user=session("en")
        val p=runBlocking {
            repo.ensureDefaultLoyaltyPrograms("lab","pressing")
            repo.dao.findLoyaltyProgram("lab","pressing","points")!!
        }
        val holder=runBlocking {repo.enrollCard(user,site,p,true)}.id
        var balance by mutableLongStateOf(0L)
        ui.setContent { Surface("en",false,false){ Sheet {
            RetentionPanel(repo,user,site,p,holder,balance)
        } } }
        visible("Membership and returns").performClick()
        waitFor("Leave and stop")
        visible("Membership and returns").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription,"Expanded"))
        val progress=ui.onNodeWithContentDescription("Progress to next reward")
        progress.assertIsDisplayed()
        fun fraction()=progress.fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo].current
        assertEquals(0f,fraction(),0.001f)
        draw("ret-start")
        ui.mainClock.autoAdvance=false
        balance=70L
        var mid=0f
        var frames=0
        while(frames++<30 && mid==0f){
            ui.mainClock.advanceTimeByFrame()
            ui.waitForIdle()
            mid=fraction()
        }
        draw("ret-motion")
        ui.mainClock.autoAdvance=true
        ui.waitForIdle()
        draw("ret-end")
        assertTrue("intermediate value $mid",mid>0f && mid<0.7f)
        assertEquals(0.7f,fraction(),0.001f)
        visible("Card · Attest").performScrollTo().performClick()
        waitFor("Card · Withdraw")
        visible("Card · Withdraw").performScrollTo().performClick()
        waitFor("Card · Attest")
        visible("Leave and stop").performScrollTo().performClick()
        waitFor("Attest customer agreement")
        draw("ret-withdrawn")
        visible("Membership and returns").performScrollTo().performClick()
        visible("Membership and returns").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription,"Collapsed"))
        visible("Attest customer agreement").assertDoesNotExist()
        visible("Membership and returns").performClick()
        waitFor("Attest customer agreement")
        visible("Card · Withdraw").assertDoesNotExist()
        val journal=runBlocking {repo.dao.retentionJournal("lab",site,p.id,holder)}
        assertEquals(listOf("member:yes","reminder:verbal","reminder:no","member:no"),journal.map{it.kind+":"+it.value})
    }
    @Test fun imeActionAndBackWithoutResidualKeyboard(){
        var busy by mutableStateOf(false)
        var failed by mutableStateOf(false)
        var calls=0
        lateinit var back:OnBackPressedDispatcher
        ui.setContent { Surface {
            back=LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            LoginScreen(busy,if(failed)"Refus de test" else null,"fr",{_,_,_->busy=true;calls++},{},{},true,{})
        } }
        tag("login-identifier").performTextInput("TEST")
        tag("login-password").performScrollTo().performTextInput("a".repeat(48))
        tag("login-password").assertIsFocused().performImeAction()
        ui.waitForIdle()
        tag("login-password").assertIsNotFocused()
        tag("login-submit").assertIsNotEnabled()
        ui.runOnIdle {assertEquals(1,calls);busy=false;failed=true}
        visible("Refus de test").assertExists()
        tag("login-password").assertIsNotFocused()
        tag("activation-open").performScrollTo().performClick()
        ui.mainClock.advanceTimeBy(600)
        tag("activation-code").assertExists()
        ui.runOnIdle {back.onBackPressed()}
        ui.mainClock.advanceTimeBy(600)
        tag("activation-code").assertDoesNotExist()
        tag("login-identifier").assertTextContains("TEST")
        tag("login-submit").assertExists()
        tag("login-password").assertIsNotFocused()
    }

    @Test fun serviceWorkspaceNoSales(){
        val user=session("en")
        val api=AuthApi(context)
        val prefs=NaxaServicesPreferences(context)
        var route by mutableStateOf(AppRoute.DASHBOARD)
        lateinit var back:OnBackPressedDispatcher
        ui.setContent { Surface("en") {
            back=LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            ErpScreen(true,route,api,user,repo,"Atelier","promoter",true,{}, { route=it },
                {error("logout")},null,{},prefs,"en",{},{},"pressing",{},false,0,{},{})
        } }
        fun tab(name:String){
            tag("ns-nav-"+name).assertIsDisplayed().performClick()
            ui.mainClock.advanceTimeBy(600)
            ui.runOnIdle {assertEquals(name,route.name)}
        }
        tag("ns-active-organization").assertIsDisplayed()
        tag("ns-header-actions").assertHeightIsAtLeast(48.dp)
        draw("workspace")
        tab("AGENDA")
        tag("ns-new-booking").performScrollTo().assertIsEnabled()
        draw("agenda")
        tag("ns-new-booking").performClick()
        visible("New booking").assertIsDisplayed()
        ui.onNodeWithText("Close").performClick()
        ui.mainClock.advanceTimeBy(500)
        visible("New booking").assertDoesNotExist()
        tab("PRESSING")
        tag("ns-new-ticket").performScrollTo().assertIsEnabled()
        draw("pressing")
        tag("ns-new-ticket").performClick()
        visible("New laundry ticket").assertIsDisplayed()
        ui.onNodeWithText("Close").performClick()
        ui.mainClock.advanceTimeBy(500)
        visible("New laundry ticket").assertDoesNotExist()
        tab("CASH")
        visible("Main register").assertIsDisplayed()
        draw("register")
        ui.runOnIdle {back.onBackPressed()}
        ui.mainClock.advanceTimeBy(800)
        ui.runOnIdle {assertEquals(AppRoute.DASHBOARD,route)}
    }

    @Test fun customerSearchConsentAndFollowUpNoSend(){
        val user=session("en","receptionist")
        runBlocking {
            repo.createLocalCustomer("lab",site,"Delta Demo","","",false,"Quarter A")
            repo.createLocalCustomer("lab",site,"Beta Demo","","",false)
            repo.createLocalCustomer("lab","s2","Delta Other","","",false)
        }
        ui.setContent {Surface("en"){androidx.compose.material3.Surface(Modifier.fillMaxSize()){
            CustomersContent(Modifier,repo,user)
        }}}
        tag("customer-filter").performScrollTo().performTextInput(" zz-no-match ")
        tag("customer-filter").performImeAction()
        tag("customer-filter").assertIsNotFocused()
        tag("customer-count").assertIsFocused()
        visible("No matching customer").assertIsDisplayed()
        draw("customer-none")
        tag("customer-filter").performTextReplacement("deLTa")
        waitFor("Delta Demo")
        visible("Beta Demo").assertDoesNotExist()
        visible("Delta Other").assertDoesNotExist()
        tag("customer-count").assertTextContains("Customers (1)")
        visible("No contact consent").assertExists()
        visible("Select for follow-up").performScrollTo().assertHeightIsAtLeast(48.dp)
        draw("customer-result")
        visible("Select for follow-up").performClick()
        ui.mainClock.advanceTimeBy(480)
        visible("Selected customer · Delta Demo").assertIsDisplayed()
        ui.onNodeWithText("Customer follow-up").assertExists()
        draw("customer-followup")
        assertTrue(runBlocking {repo.dao.observeCustomerFollowUps("lab",site).first()}.isEmpty())
    }
    @Test fun periodReturnsToDayArabic(){
        ui.setContent {Surface("ar",false,false){androidx.compose.material3.Surface(Modifier.fillMaxSize()){
            ReportsContent(Modifier,repo,session("ar","accountant"))
        }}}
        fun choose(name:String){
            ui.waitUntil(10000){ui.onAllNodes(hasTestTag("report-"+name) and isEnabled()).fetchSemanticsNodes().isNotEmpty()}
            tag("report-"+name).performScrollTo().assertHeightIsAtLeast(48.dp).performClick().assertIsSelected()
        }
        tag("report-day").assertIsSelected()
        choose("month")
        tag("report-day").assertIsNotSelected()
        choose("year")
        choose("day")
        ui.waitUntil(10000){ui.onAllNodes(hasTestTag("report-month") and isEnabled()).fetchSemanticsNodes().isNotEmpty()}
        tag("report-year").assertIsNotSelected()
        ui.onNodeWithText("اليوم",substring=true).assertIsSelected()
        draw("reports-ar")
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
            ui.onNodeWithText(title).assertIsDisplayed()
            draw(name.lowercase(Locale.ROOT))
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
        tag("reader-status").assertIsDisplayed()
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
    @Test fun readerFromLoginAndReturnToForm(){
        ui.setContent{Surface("fr",true,true){LoginScreen(false,null,"fr",{_,_,_->},{},{},true,{})}}
        tag("login-identifier").performTextInput("TEST")
        readerPanel("fr")
        tag("login-identifier").assertTextContains("TEST")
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
        tag("ns-header-drawer").assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
        tag("ns-header-actions").assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp).performClick()
        ui.mainClock.advanceTimeBy(480)
        readerPanel("ar")
        ui.runOnIdle {assertEquals(AppRoute.AGENDA,route)}
    }
    @Test fun appearanceLocaleRoundTrip(){
        val prefs=NaxaServicesPreferences(context)
        var locale by mutableStateOf("fr")
        ui.setContent { Surface(locale) {
            androidx.compose.material3.Surface(Modifier.fillMaxSize()) {
                AppearanceSettingsContent(locale,prefs,{error("unsolicited theme change")},{locale=it})
            }
        } }
        ui.onNodeWithText("Français").assertIsSelected()
        for((name,code) in listOf("English" to "en","العربية" to "ar","Français" to "fr")){
            ui.onNodeWithText(name).performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
            ui.waitForIdle()
            ui.onNodeWithText(name).assertIsSelected()
            if(code!="fr")ui.onNodeWithText("Français").assertIsNotSelected()
            ui.runOnIdle {assertEquals(code,locale)}
            draw("appearance-"+code)
        }
    }
}
