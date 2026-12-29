package cm.naxa.naxaservices

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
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
    private fun field(t:String)=ui.onNodeWithTag(t)
    private fun back()=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
    private fun fill(t:String,v:String){field(t).performScrollTo().performTextReplacement(v)}
    private fun shell(content:@Composable ()->Unit){
        check(BuildConfig.AUTH_FUNCTION_URL.isBlank())
        ui.setContent {NaxaServicesTheme(light=true) { Surface(Modifier.fillMaxSize()){ content() }}}
        ui.waitForIdle()
    }
    @Test fun interruptedActivationAndAlias(){
        val alias="test.atelier"
        val key=UUID.randomUUID().toString()+"A3z"
        val otp=(100000..999999).random().toString()
        var calls=0
        var accepted=false
        shell { LoginScreen(false,null,"fr",{_,_,_->error("unexpected")},{},{},true,{},activate={_,c,p,a->
            calls++;accepted=(a==alias && c==otp && p==key)
            if(calls==1)error("synthetic denial")
        }) }
        fill("login-identifier","NS-TEST")
        backIfIme()
        field("activation-open").performScrollTo().performClick()
        field("personal-login").performScrollTo().assertIsDisplayed()
        fill("personal-login",alias)
        fill("activation-code",otp)
        fill("activation-personal",key)
        fill("activation-confirm",key+"x")
        field("activation-submit").performScrollTo().performClick()
        ui.waitForIdle()
        check(calls==0)
        fill("activation-confirm",key)
        field("activation-submit").performScrollTo().performClick()
        ui.waitForIdle()
        check(calls==1 && accepted)
        field("personal-login").assertTextContains(alias)
        field("activation-submit").performScrollTo().performClick()
        ui.waitForIdle()
        check(calls==2 && accepted)
        field("activation-code").assertDoesNotExist()
        field("login-identifier").assertTextContains(alias)
        note("PASS ACTIVATION mismatch denied retry alias")
    }
    private fun ime():Boolean = ui.runOnUiThread {
        val v=ui.activity.window.decorView
        androidx.core.view.ViewCompat.getRootWindowInsets(v)?.isVisible(androidx.core.view.WindowInsetsCompat.Type.ime())==true
    }
    private fun backIfIme(){ if(ime()){back();ui.waitUntil(5000){!ime()}} }
    @Test fun longTemporarySecretAndBack(){
        val old=UUID.randomUUID().toString().repeat(2)
        val next="A2z"+UUID.randomUUID().toString()
        var done=false
        ui.runOnUiThread {ui.activity.window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)}
        shell {ChangePasswordScreen(false,null){c,n,a-> done=c==old && n==next && a=="atelier"}}
        fill("personal-login","atelier")
        fill("ns-password-current",old)
        fill("ns-password-new",next)
        val last=field("ns-password-confirm")
        last.performScrollTo().performClick().performTextReplacement(next)
        ui.waitUntil(8000){ime()}
        last.performScrollTo().assertIsDisplayed().assertIsFocused()
        note("PASS ROTATION IME visible focus")
        back()
        ui.waitUntil(8000){!ime()}
        field("ns-password-submit").performScrollTo().assertIsDisplayed().assertIsEnabled().performClick()
        ui.waitForIdle()
        check(done && !ui.activity.isFinishing)
        note("PASS ROTATION retained mask submit")
    }
    @Test fun progressAndRevocation(){
        val p=LocalLoyaltyProgram("p",org,"coiffure","card","Card","","visit",1,10,"",30,true,1,1)
        val balance=mutableLongStateOf(2L)
        val base=AuthAccount(member,"QA","promoter",org,"Atelier","multi_site_network","fr",listOf(a),listOf(AuthSite(a,"","Nord","","")),"coiffure")
        shell { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())){
            RetentionPanel(repo,AuthSession("","",3600,false,base.copy(activeSiteIds=sites.value,roleCode=role.value),"synthetic"),a,p,b, balance.longValue)
        }}
        val fold=hasText("Adhésion et retours") or hasText("Membership and returns")
        val progress=hasContentDescription("Progression vers la prochaine récompense") or hasContentDescription("Progress to next reward")
        fun value()=ui.onNode(progress).fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo].current
        ui.onNode(fold).performClick()
        ui.waitUntil(10000){ui.onAllNodes(progress).fetchSemanticsNodes().isNotEmpty()}
        ui.onNode(progress).performScrollTo().assertIsDisplayed()
        check(kotlin.math.abs(value()-.2f)<.01f)
        ui.mainClock.autoAdvance=false
        ui.runOnIdle{balance.longValue=7L}
        val frames=mutableListOf<Float>()
        repeat(15){ui.mainClock.advanceTimeBy(64);frames.add(value())}
        ui.mainClock.autoAdvance=true
        note("FRAMES "+frames.joinToString(","))
        check(frames.any{it>.2f && it<.7f} && kotlin.math.abs(value()-.7f)<.01f)
        ui.runOnIdle {sites.value=listOf(b)}
        ui.onNode(fold).assertDoesNotExist()
        ui.runOnIdle {sites.value=listOf(a)}
        ui.onNode(fold).assertExists()
        ui.onNode(progress).assertDoesNotExist()
        ui.onNode(fold).performClick()
        ui.waitUntil(10000){ui.onAllNodes(progress).fetchSemanticsNodes().isNotEmpty()}
        ui.runOnIdle {role.value="hair_stylist"}
        ui.onNode(fold).assertDoesNotExist()
        note("PASS CARD motion site role")
    }
}
