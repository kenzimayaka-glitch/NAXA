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

    private fun mount(d:AppRoute, lang:String="fr",activity:String="coiffure") {
        check(BuildConfig.AUTH_FUNCTION_URL.isBlank())
        val ctx=ui.activity
        val config=android.content.res.Configuration(ctx.resources.configuration).apply{setLocale(Locale.forLanguageTag(lang))}
        val local=workspaceContext(ctx,config)
        val api=AuthApi(local)
        val prefs=NaxaServicesPreferences(local)
        val user=AuthAccount(member,"QA",role.value,org,"Atelier","multi_site_network",lang,listOf(a),
            listOf(AuthSite(a,"","Nord","","")),activity)
        val s=AuthSession("","",3600L,false,user,"synthetic")
        target.value=d
        ui.setContent {
            CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides local,
                LocalDensity provides androidx.compose.ui.unit.Density(LocalDensity.current.density,if(lang=="ar")2f else 1f),
                LocalLayoutDirection provides if(lang=="ar") LayoutDirection.Rtl else LayoutDirection.Ltr,
                androidx.activity.compose.LocalActivityResultRegistryOwner provides ctx){
                NaxaServicesTheme(light=lang!="ar"){
                    Surface(Modifier.fillMaxSize()){
                        ErpScreen(false,target.value,api,s,repo,"QA",role.value,true,{}, {opened.value=it;target.value=it},{loggedOut.value=true},null,{},prefs,lang,{},{},activity,{},false,0,{},{})
                    }
                }
            }
        }
        ui.waitForIdle()
    }

    private fun tag(name:String)=ui.onNodeWithTag(name)
    private fun go(list:String,id:String):SemanticsNodeInteraction {
        tag(list).performScrollToNode(hasTestTag(id))
        return tag(id).performScrollTo().assertIsDisplayed()
    }
    private fun value(id:String)=tag(id).fetchSemanticsNode().config[SemanticsProperties.EditableText].text
    private fun quiet(){runBlocking{check(repo.dao.observePendingOutboxCount(org).first()==0)}}
    private fun waitTag(id:String){ui.waitUntil(12000){ui.onAllNodesWithTag(id).fetchSemanticsNodes().isNotEmpty()}}
    private fun pressClose(){
        ui.onNodeWithText("Fermer").performClick()
        ui.waitForIdle()
    }
    @Test fun bookingAndWaitlistAreDistinct(){
        mount(AppRoute.AGENDA)
        go("ns-agenda","ns-new-booking").performClick()
        waitTag("booking-customer")
        tag("booking-customer").performScrollTo().performTextReplacement("DRAFT-A")
        pressClose()
        tag("booking-customer").assertDoesNotExist()
        ui.onNodeWithText("Liste d’attente").performScrollTo().performClick()
        waitTag("waiting-customer")
        check(value("waiting-customer").isEmpty())
        tag("waiting-customer").performScrollTo().performTextReplacement("DRAFT-W")
        pressClose()
        go("ns-agenda","ns-new-booking").performClick()
        waitTag("booking-customer")
        check(value("booking-customer")=="DRAFT-A")
        pressClose()
        runBlocking {
            check(repo.dao.observeAppointments(org,a).first().isEmpty())
            check(repo.dao.observeManagementRecordsByType(org,a,"appointment_waitlist").first().isEmpty())
        }
        quiet()
        note("PASS independent drafts no booking no queue")
    }
    @Test fun ticketCloseWithoutWrite(){
        mount(AppRoute.PRESSING,activity="pressing")
        go("ns-ticket-list","ns-new-ticket").performClick()
        waitTag("ticket-customer")
        tag("ticket-customer").performScrollTo().performTextReplacement("DRAFT-T")
        pressClose()
        tag("ticket-customer").assertDoesNotExist()
        go("ns-ticket-list","ns-new-ticket").performClick()
        waitTag("ticket-customer")
        check(value("ticket-customer")=="DRAFT-T")
        pressClose()
        runBlocking{check(repo.dao.observePressingOrders(org,a).first().isEmpty())}
        quiet()
        note("PASS ticket closed draft only")
    }
    @Test fun cancelServiceChange(){
        val service=LocalService(b,org,a,"TEST","hair","LocalQA",30,2000L,true,1L)
        runBlocking {repo.dao.insertService(service)}
        mount(AppRoute.SERVICES)
        tag("catalogue-list").performScrollToNode(hasText("LocalQA"))
        ui.onNodeWithText("LocalQA").performScrollTo().performClick()
        go("catalogue-list","catalogue-name").performTextReplacement("Unsaved")
        go("catalogue-list","catalogue-drop").performClick()
        go("catalogue-list","catalogue-name")
        check(value("catalogue-name").isEmpty())
        runBlocking{check(repo.dao.observeServices(org,a).first().single()==service)}
        quiet()
        note("PASS catalogue unchanged")
    }
    @Test fun customerFilterThenDiscard(){
        val c=LocalCustomer(b,org,a,"AtelierQA","","",false,1)
        runBlocking{repo.dao.insertCustomer(c)}
        mount(AppRoute.CUSTOMERS)
        val list="customer-list"
        val filter=go(list,"customer-filter")
        val width=filter.fetchSemanticsNode().boundsInRoot.width
        filter.performTextReplacement("notfound")
        tag("customer-count").assertTextContains("Clients (0)")
        tag("ns-customer-name").assertDoesNotExist()
        filter.performTextReplacement("atelier")
        ui.waitUntil(6000){ui.onAllNodesWithText("Clients (1)").fetchSemanticsNodes().isNotEmpty()}
        check(filter.fetchSemanticsNode().boundsInRoot.width==width)
        go(list,"customer-edit-"+b).performClick()
        go(list,"ns-customer-name").performTextReplacement("Unsaved")
        go(list,"customer-drop").performClick()
        go(list,"ns-customer-name")
        check(value("ns-customer-name").isEmpty())
        ui.onNodeWithText("Modification de la fiche AtelierQA").assertDoesNotExist()
        runBlocking {check(repo.dao.findCustomer(b,org,a)==c)}
        quiet()
        note("PASS fixed search edit discard customer unchanged")
    }
    @Test fun discardNonDefaultCharge(){
        val t=System.currentTimeMillis()
        val charge=LocalRecurringCharge(b,org,a,"Atelier","QA",900,"annual",t+100L*86400000,14,true,member,t,t)
        runBlocking{repo.dao.insertRecurringCharge(charge)}
        mount(AppRoute.CHARGES)
        val list="ns-charges-list"
        go(list,"charge-edit-"+b).performClick()
        go(list,"charge-reminder")
        check(value("charge-reminder")=="14" && value("charge-offset")=="100")
        go(list,"charge-name").performTextReplacement("Unsaved")
        go(list,"charge-drop").performClick()
        go(list,"charge-name")
        check(value("charge-name").isEmpty() && value("charge-offset")=="7" && value("charge-reminder")=="3")
        ui.onNodeWithText("✓ Mensuelle").assertExists()
        runBlocking{check(repo.dao.observeChargeCycles(org,a).first().single().charge==charge)}
        quiet()
        note("PASS cancellation resets dates frequency amount")
    }
    @Test fun abandonSupport(){
        mount(AppRoute.HELP)
        val list="support-list"
        go(list,"support-subject").performTextReplacement("Test")
        go(list,"support-detail").performTextReplacement("Synthetic request")
        go(list,"priority-low").performClick().assertIsSelected()
        go(list,"support-submit").assertIsEnabled()
        go(list,"support-discard").performClick()
        go(list,"support-submit").assertIsNotEnabled()
        tag("priority-normal").assertIsSelected()
        check(value("support-subject").isEmpty() && value("support-detail").isEmpty())
        runBlocking{check(repo.dao.observeOwnedSupportRequests(org,member,"synthetic",null).first().isEmpty())}
        quiet()
        note("PASS support cancelled no outbox")
    }
    @Test fun reportRestore(){
        val owner=AuthAccount(member,"QA","promoter",org,"QA","multi_site_network","fr",listOf(a),listOf(AuthSite(a,"","Nord","","")),"coiffure")
        val restore=androidx.compose.ui.test.junit4.StateRestorationTester(ui)
        restore.setContent { NaxaServicesTheme(light=true){
            ReportsContent(Modifier,repo,AuthSession("","",3000,false,owner.copy(activeSiteIds=sites.value),"synthetic"))
        } }
        val list="report-list"
        fun ready(){
            ui.waitUntil(10000){ui.onAllNodes(hasTestTag("report-month") and isEnabled()).fetchSemanticsNodes().isNotEmpty()}
        }
        ready()
        go(list,"report-month").performClick()
        ready()
        tag("report-month").assertIsSelected()
        restore.emulateSavedInstanceStateRestore()
        ready()
        tag("report-month").assertIsSelected()
        ui.runOnIdle { sites.value=listOf(a) }
        ready()
        tag("report-day").assertIsSelected()
        tag("report-month").assertIsNotSelected()
        quiet()
        note("PASS period recreation and scope reset")
    }
    @Test fun headerPressCancelAndReturnFocus(){
        mount(AppRoute.MENU)
        val header=tag("ns-header-actions")
        val origin=header.fetchSemanticsNode().boundsInRoot
        header.performTouchInput{ down(center);advanceEventTime(160);cancel() }
        tag("ns-header-theme").assertDoesNotExist()
        check(origin==header.fetchSemanticsNode().boundsInRoot)
        header.performClick()
        tag("ns-header-theme").assertExists()
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        ui.waitForIdle()
        tag("ns-header-theme").assertDoesNotExist()
        ui.waitUntil(3500) {
            ui.onAllNodes(hasTestTag("ns-header-actions") and isFocused()).fetchSemanticsNodes().size==1
        }
        header.assertIsFocused()
        check(origin==header.fetchSemanticsNode().boundsInRoot && opened.value==null)
        note("PASS cancelled pressure and focus restoration")
    }
}
