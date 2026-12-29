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
    @Test fun restrictedHeightPasswordRotation(){
        var compact by mutableStateOf(false)
        var busy by mutableStateOf(false)
        var refused by mutableStateOf(false)
        var submitted=0
        val previous=java.util.UUID.randomUUID().toString()+java.util.UUID.randomUUID().toString().take(12)
        val fresh=java.util.UUID.randomUUID().toString().take(14)+"A7z"
        ui.setContent { Surface("fr",true) {
            androidx.compose.material3.Surface(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize(),contentAlignment=androidx.compose.ui.Alignment.TopCenter) {
                    Box(Modifier.height(if(compact)330.dp else 700.dp).fillMaxWidth()) {
                        ChangePasswordScreen(busy,if(refused)"Refus simulé" else null){old:String,current:String,alias:String->
                            check(alias=="demo.atelier" && previous==old && fresh==current)
                            submitted++
                            busy=true
                        }
                    }
                }
            }
        }}
        draw("rotation-empty")
        tag("personal-login").performScrollTo().performTextInput("demo.atelier")
        ui.runOnIdle{compact=true}
        tag("ns-password-current").performScrollTo().performTextInput(previous)
        tag("ns-password-new").performScrollTo().performTextInput(fresh)
        tag("ns-password-submit").performScrollTo().assertIsNotEnabled()
        tag("ns-password-confirm").performScrollTo().performTextInput(fresh)
        tag("ns-password-submit").performScrollTo().assertHeightIsAtLeast(52.dp).assertIsDisplayed().performClick()
        tag("ns-password-submit").assertIsNotEnabled()
        tag("ns-password-confirm").assertIsNotFocused()
        ui.runOnIdle {assertEquals(1,submitted);compact=false;busy=false;refused=true}
        visible("Refus simulé").performScrollTo().assertIsDisplayed()
        tag("ns-password-current").performScrollTo().performTextClearance()
        tag("ns-password-submit").performScrollTo().assertIsNotEnabled()
        tag("personal-login").assertTextContains("demo.atelier")
    }
    @Test fun fromProfileToAnonymousCardAndWithdraw(){
        val u=session("en")
        val user=u.copy(account=u.account.copy(cardGrants=emptyMap()))
        val api=AuthApi(context)
        val prefs=NaxaServicesPreferences(context)
        val programRow=runBlocking{
            repo.ensureDefaultLoyaltyPrograms("lab","pressing")
            repo.dao.findLoyaltyProgram("lab","pressing","points")!!
        }
        ui.setContent { Surface("en",false,false) {
            androidx.compose.material3.Surface(Modifier.fillMaxSize()) {
                ProfileContent(Modifier.padding(top=52.dp,bottom=58.dp),user,api,"pressing",repo,prefs,{error("wrong route")},{error("logout")})
            }
        } }
        tag("ns-profile-list").performScrollToNode(hasText("Loyalty program"))
        visible("Loyalty program").performScrollTo().performClick()
        tag("loyalty-list").performScrollToNode(hasText("Card without contact details"))
        val issue=ui.onNodeWithText("Card without contact details")
        issue.performScrollTo().assertIsNotEnabled()
        val consent=ui.onNodeWithContentDescription("Customer agreed to loyalty only")
        consent.performScrollTo().assertIsOff()
        draw("optional-card")
        consent.performClick().assertIsOn()
        issue.performScrollTo().assertIsEnabled().performClick()
        ui.waitUntil(12000){ui.onAllNodes(hasText("Card without contact details")).fetchSemanticsNodes().isEmpty()}
        ui.waitForIdle()
        val person=runBlocking{repo.dao.observeCustomers("lab",site).first().single()}
        assertTrue(person.phoneContact.isEmpty() && !person.contactConsent && person.latitude==null && person.longitude==null)
        visible("Membership and returns").performScrollTo().performClick()
        waitFor("Leave and stop reminders")
        visible("Leave and stop reminders").performScrollTo().performClick()
        waitFor("Attest customer agreement")
        assertEquals(listOf("member:yes","member:no"),runBlocking{repo.dao.retentionJournal("lab",site,programRow.id,person.id)}.map{it.kind+":"+it.value})
        assertEquals(0L,runBlocking{repo.dao.cardTotal("lab",site,programRow.id,person.id,0).first()})
        tag("loyalty-list").performScrollToIndex(0)
        tag("loyalty-back").performScrollTo().performClick()
        tag("ns-profile-list").assertExists()
    }
    @Test fun connectedCardArabicWrongResponseNoMutation(){
        val user=session("ar").copy(accessToken="test-only")
        var reads=0
        ui.setContent { Surface("ar",false,false){ Sheet {
            ConnectedCard(user,site,program,emptyList()){body,_->
                check(body.getString("action")=="read" && body.getString("card")==card)
                reads++
                JSONObject().put("card",program).put("brand","WRONG-CARD")
            }
        }} }
        ui.onNode(hasSetTextAction()).performTextInput("NSC1:"+card)
        visible("تحديث البطاقة").performScrollTo().assertIsEnabled().performClick()
        waitFor("تعذّر التحقق")
        visible("تعذّر التحقق").performScrollTo().assertIsDisplayed()
        visible("WRONG-CARD").assertDoesNotExist()
        visible("تم التحديث").assertDoesNotExist()
        draw("wrong-card-ar")
        ui.runOnIdle{assertEquals(1,reads)}
    }

    @Test fun retentionCycleCrossingWithNoSyntheticReward(){
        val user=session("fr")
        val p=runBlocking{
            repo.ensureDefaultLoyaltyPrograms("lab","pressing")
            repo.dao.findLoyaltyProgram("lab","pressing","points")!!
        }
        val holder=runBlocking {repo.enrollCard(user,site,p,true)}.id
        var balance by mutableLongStateOf(p.targetValue-1)
        ui.setContent {Surface("fr"){Sheet{RetentionPanel(repo,user,site,p,holder,balance)}}}
        visible("Adhésion et retours").performClick()
        waitFor("Retirer l’adhésion")
        val bar=ui.onNodeWithContentDescription("Progression vers la prochaine récompense")
        fun position()=bar.fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo].current
        val initial=position()
        assertTrue(initial>0.9f)
        draw("cycle-before")
        ui.mainClock.autoAdvance=false
        balance=p.targetValue
        var elapsed=0
        var observed=initial
        while(observed==initial && elapsed++<30){
            ui.mainClock.advanceTimeByFrame()
            ui.waitForIdle()
            observed=position()
        }
        assertTrue(observed>0f && observed<initial)
        draw("cycle-moving")
        ui.mainClock.autoAdvance=true
        ui.waitForIdle()
        assertEquals(0f,position(),0.001f)
        draw("cycle-after")
        assertTrue(runBlocking{repo.dao.observeLoyaltyEvents("lab",site,p.id).first()}.isEmpty())
        visible("Retirer l’adhésion").performScrollTo().performClick()
        waitFor("Attester l’accord du client")
        assertEquals(listOf("yes","no"),runBlocking{repo.dao.retentionJournal("lab",site,p.id,holder)}.map{it.value})
    }
}
