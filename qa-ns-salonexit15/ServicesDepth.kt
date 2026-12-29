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
    private val dbName = "salon-"+UUID.randomUUID()+".db"
    @Before fun start(){
        db=Room.databaseBuilder(ui.activity.applicationContext,NsServicesDatabase::class.java,dbName).allowMainThreadQueries().build()
        repo=NaxaServicesLocalRepository(db,LocalQueueOwner(org,member,"synthetic"))
    }
    @After fun close(){db.close();ui.activity.deleteDatabase(dbName)}
    private val target=mutableStateOf(AppRoute.MENU)
    private val offline=mutableStateOf(false)
    private val opened=mutableStateOf<AppRoute?>(null)
    private val loggedOut=mutableStateOf(false)

    private fun account(lang:String)=AuthAccount(member,"QA","promoter",org,"Salon QA","multi_site_network",lang,listOf(a),listOf(AuthSite(a,"","Nord","","")),"coiffure")
    private fun tag(key:String)=ui.onNodeWithTag(key)
    private fun waitTag(key:String)=ui.waitUntil(12000){ui.onAllNodesWithTag(key).fetchSemanticsNodes().isNotEmpty()}
    private fun field(key:String,v:String){ tag(key).performScrollTo().performTextReplacement(v) }
    private fun enter(key:String){tag(key).performScrollTo().performClick()}
    @Test fun salonOnDisk()=runBlocking<Unit>{
        check(BuildConfig.VERSION_CODE==15 && BuildConfig.AUTH_FUNCTION_URL.isBlank())
        val session=AuthSession("","",3600L,false,account("fr"),"synthetic")
        val start=System.currentTimeMillis()+86400000L
        val apt=repo.createAppointment(org,a,null,"QA","Coupe",member,start,start+1800000L,0L,member)
        check(runCatching {repo.createAppointment(org,a,null,"QB","Autre",member,start+5000,start+1800000L,0L,member)}.isFailure)
        val ok=repo.transitionAppointmentStatus(org,a,apt.id,"confirmed","Accord QA",member,apt)
        val order=repo.createManagementRecord(org,a,"service_order",apt.id,"Coupe","QA",5000,0,null,"received","{\"activity_profile\":\"coiffure\"}",member)
        check(runCatching {repo.transitionManagementRecord(org,a,order.id,"closed","Trop tôt",member)}.isFailure)
        for (state in listOf("approved","in_progress","quality_check","ready","delivered","closed"))
            check(repo.transitionManagementRecord(org,a,order.id,state,"Suivi QA",member).status==state)
        repo.transitionAppointmentStatus(org,a,apt.id,"completed","Clôture QA",member,ok)
        note("PASS agenda conflict and order lifecycle")
        val item=repo.createInventoryItem(org,a,"QA1","Consommable","unit",0.0)
        repo.recordInventoryMovement(org,a,item.id,"in",3.0,"Stock initial",member)
        val cash=repo.openCashSession(org,a,"QA","Salon",1000L,member)
        val sale=repo.recordSale(org,a,cash.id,order.reference,5000L,"cash",member,item.id,1.0).first
        check(runCatching{repo.recordSale(org,a,cash.id,"test",5000L,"cash",member,item.id,3.0)}.isFailure)
        check(repo.dao.confirmedCashSalesTotal(org,a,cash.id)==5000L)
        val bill=repo.createManagementRecord(org,a,"invoice",sale.saleNumber,"Coupe","QA",sale.totalXaf,0,null,"open","{}",member)
        check(!BuildConfig.BILLING_SETTLEMENT_ENABLED)
        repo.closeCashSession(org,a,cash.id,6000L,"",member)
        note("PASS stock stockout cash invoice no V23")
        repo.ensureDefaultLoyaltyPrograms(org,"coiffure")
        val p=requireNotNull(repo.dao.findLoyaltyProgram(org,"coiffure","points"))
        check(runCatching{repo.enrollCard(session,a,p,false)}.isFailure)
        val card=repo.enrollCard(session,a,p,true)
        check(ServiceCard.read("NSC1:"+card.id)==card.id)
        check(repo.dao.sumLoyaltyMetric(org,p.id,card.id,0L)==0L)
        val ref="sale:"+sale.id
        val credit=repo.recordLoyaltyActivity(p,a,card.id,ref,session,true)
        check(credit.single().metricDelta==5L)
        check(runCatching{repo.recordLoyaltyActivity(p,a,card.id,ref,session,true)}.isFailure)
        check(runCatching{repo.recordLoyaltyActivity(p,b,card.id,ref,session,true)}.isFailure)
        repo.retention(session,a,p,card.id,"reminder","explicit","sms")
        repo.retention(session,a,p,card.id,"reminder","no","sms")
        repo.retention(session,a,p,card.id,"member","no")
        val count=repo.dao.observePendingOutboxCount(org).first()
        check(count>0)
        db.close()
        this@ServicesDepth.start()
        check(repo.dao.findAppointment(org,a,apt.id)?.status=="completed")
        check(repo.dao.findManagementRecord(org,a,order.id)?.status=="closed")
        check(repo.dao.findManagementRecord(org,a,bill.id)?.reference==sale.saleNumber)
        check(repo.dao.findInventoryItem(item.id,org,a)?.quantity==2.0)
        check(repo.dao.findCashSession(cash.id,org,a)?.varianceXaf==0L)
        check(repo.dao.findSale(org,b,sale.id)==null)
        check(repo.dao.sumLoyaltyMetric(org,p.id,card.id,0L)==5L)
        check(repo.dao.retentionJournal(org,a,p.id,card.id).last().value=="no")
        check(repo.dao.observePendingOutboxCount(org).first()==count)
        note("PASS loyalty once withdrawal disk reopen outbox scope")
    }
    @Test fun activateArabicAndReturn(){
        check(BuildConfig.AUTH_FUNCTION_URL.isBlank())
        val ctx=ui.activity
        val config=android.content.res.Configuration(ctx.resources.configuration).apply{setLocale(Locale.forLanguageTag("ar"))}
        val local=workspaceContext(ctx,config)
        val api=AuthApi(local)
        val prefs=NaxaServicesPreferences(local)
        val s=AuthSession("","",3600L,false,account("ar"),"synthetic")
        val detached=mutableStateOf(false)
        val registered=mutableStateOf(false)
        val signed=mutableStateOf(false)
        val light=mutableStateOf(true)
        val initial="NS-"+System.nanoTime().toString().takeLast(6)
        val alias="salon"+UUID.randomUUID().toString().take(6)
        val pass="Aa8"+UUID.randomUUID().toString()
        val digits=(100000+java.security.SecureRandom().nextInt(900000)).toString()
        ui.setContent {
            CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides local,
                LocalLayoutDirection provides LayoutDirection.Rtl,
                androidx.activity.compose.LocalActivityResultRegistryOwner provides ctx) {
                NaxaServicesTheme(light=light.value){Surface(Modifier.fillMaxSize()){
                    if(detached.value)Spacer(Modifier.fillMaxSize()) else if(!signed.value)LoginScreen(false,null,"ar",{id,p,stay->
                        signed.value=registered.value && id==alias && p==pass && !stay
                    },{},{},light.value,{light.value=!light.value},activate={id,code,p,name->
                        check(!registered.value && name==alias && id==initial && digits==code && p==pass)
                        registered.value=true
                    }) else ErpScreen(false,AppRoute.DASHBOARD,api,s,repo,"QA","promoter",true,{}, {},{},null,{},prefs,"ar",{},{}, "coiffure",{},false,0,{},{})
                }}
            }
        }
        tag("login-theme-toggle").performClick()
        ui.runOnIdle{check(!light.value)}
        enter("activation-open")
        waitTag("activation-code")
        field("login-identifier",initial)
        field("personal-login",alias)
        field("activation-code",digits.map{('٠'.code+it.digitToInt()).toChar()}.joinToString(""))
        field("activation-personal",pass)
        field("activation-confirm",pass)
        enter("activation-submit")
        waitTag("login-password")
        check(registered.value)
        note("PASS synthetic activation Arabic digits alias")
        val password=tag("login-password")
        password.performScrollTo().performClick()
        val window=ctx.window.decorView
        fun ime()=androidx.core.view.ViewCompat.getRootWindowInsets(window)?.isVisible(androidx.core.view.WindowInsetsCompat.Type.ime())==true
        ui.waitUntil(8000){ime()}
        password.performTextReplacement(pass)
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        ui.waitUntil(8000){!ime()}
        password.performScrollTo().assertIsDisplayed()
        tag("login-submit").assertIsEnabled()
        check(!ctx.isFinishing)
        enter("login-submit")
        waitTag("ns-header-actions")
        tag("ns-header-actions").assertIsDisplayed()
        check(signed.value)
        note("PASS IME back login secret retained RTL dashboard")
        ui.runOnIdle { detached.value=true }
        ui.waitForIdle()
        tag("ns-header-actions").assertDoesNotExist()
        note("PASS dashboard disposed before database close")
    }
    @Test fun historicalNotificationRevocation(){
        val ctx=ui.activity.applicationContext
        val p=PushTokenRegistry
        p.disable(ctx)
        try{
            p.enable(ctx,UUID.randomUUID().toString().repeat(3))
            val old=p.state.value.retryNonce
            check(!p.mayDisplay())
            p.markRegistered(member,"synthetic",old,deadlineTick=android.os.SystemClock.elapsedRealtime()+60000)
            check(p.mayDisplay())
            p.disable(ctx)
            p.markRegistered(member,"synthetic",old,deadlineTick=android.os.SystemClock.elapsedRealtime()+60000)
            check(!p.mayDisplay())
            note("PASS historical notification consent late revocation")
        }finally{p.disable(ctx)}
    }
}
