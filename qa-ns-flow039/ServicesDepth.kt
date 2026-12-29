package cm.naxa.naxaservices

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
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
    private fun profile(route:AppRoute, lang:String, activity:String){
        val ctx=ui.activity
        val config=android.content.res.Configuration(ctx.resources.configuration).apply {setLocale(Locale.forLanguageTag(lang))}
        val local=workspaceContext(ctx,config)
        val api=AuthApi(local)
        val prefs=NaxaServicesPreferences(local)
        ui.setContent {
            val user=AuthAccount(member,"QA",role.value,org,"QA","multi_site_network",lang,sites.value,
                sites.value.map{ AuthSite(it,"",if(it==a)"Nord" else "Sud","","") },activity)
            CompositionLocalProvider(LocalConfiguration provides config,LocalLayoutDirection provides if(lang=="ar")LayoutDirection.Rtl else LayoutDirection.Ltr,LocalContext provides local,
                androidx.activity.compose.LocalActivityResultRegistryOwner provides ctx){
                NaxaServicesTheme(light=lang!="ar"){Surface(Modifier.fillMaxSize()){
                    ErpScreen(route!=AppRoute.PROFILE,route,api,AuthSession("","",3600L,false,user,"synthetic"),repo,
                        "QA",user.roleCode,lang!="ar",{},{},{},null,{},prefs,lang,{},{},activity,{},false,0,{},{})
                }}
            }
        }
        ui.waitForIdle()
    }
    private fun scroll(tag:String,what:SemanticsMatcher) {
        ui.onNodeWithTag(tag).performScrollToNode(what)
        ui.waitForIdle()
    }
    private fun show(list:String,title:String):SemanticsNodeInteraction {
        scroll(list,hasText(title))
        return ui.onNodeWithText(title).performScrollTo().assertIsDisplayed()
    }
    private fun snapshot(name:String) {
        ui.waitForIdle()
        val image=ui.onRoot().captureToImage().asAndroidBitmap()
        check(image.width>0 && image.height>0)
        ui.activity.openFileOutput("qa-"+name+".png",0).use {
            check(image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))
        }
        note("synthetic image "+name)
    }
    @Test fun arabicChoice(){
        profile(AppRoute.WORK_ORDERS,"ar","coiffure")
        val list="ns-records"
        show(list,"الضفائر").assertIsNotSelected().performClick()
        show(list,"✓ الضفائر").assertIsSelected()
        snapshot("ar-choice")
        show(list,"قص الشعر").performClick()
        show(list,"✓ قص الشعر").assertIsSelected()
        show(list,"الضفائر").assertIsNotSelected()
        snapshot("ar-change")
        note("RTL option state changed exactly once per selection PASS")
    }
    @Test fun compactReason(){
        val id=UUID.randomUUID().toString()
        val t=System.currentTimeMillis()+3600000L
        runBlocking {repo.dao.insertAppointment(LocalAppointment(id,org,a,null,"QA","Visite",member,t,t+3600000L,0,actorMemberId=member,createdAtMillis=1))}
        profile(AppRoute.AGENDA,"fr","coiffure")
        val list="ns-agenda"
        val reason="Motif de modification obligatoire"
        val entered="x".repeat(499)+"AB"
        show(list,reason).performTextReplacement(entered)
        show(list,"Confirmer").assertIsNotEnabled()
        ui.onNodeWithText("500 caractères maximum").assertIsDisplayed()
        val field=ui.onNodeWithText(reason).assertIsDisplayed()
        val node=field.fetchSemanticsNode()
        check(node.config[androidx.compose.ui.semantics.SemanticsProperties.EditableText].text==entered)
        check(node.boundsInRoot.height<420f)
        snapshot("fr-limit")
        field.performTextReplacement(entered.take(500))
        ui.onNodeWithText("500 caractères maximum").assertDoesNotExist()
        show(list,"Annuler").assertIsEnabled().performClick()
        ui.waitUntil(10000L){runBlocking{repo.dao.findAppointment(org,a,id)?.status=="cancelled"}}
        ui.waitUntil(10000L){ui.onAllNodesWithText(reason).fetchSemanticsNodes().isEmpty()}
        ui.onNodeWithText("Carte de fidélité").assertDoesNotExist()
        note("FR 501 preserved and rejected, 500 cancellation, no card PASS")
    }
    @Test fun retentionCycle(){
        val holder=UUID.randomUUID().toString()
        val program=runBlocking{
            repo.ensureDefaultLoyaltyPrograms(org,"coiffure")
            val p=repo.dao.findLoyaltyProgram(org,"coiffure","points")!!
            repo.dao.insertCustomer(LocalCustomer(holder,org,a,"Local QA","","",false,1L))
            for(n in listOf(40L,30L)){
                val id=UUID.randomUUID().toString()
                val t=System.currentTimeMillis()-n*86400000L
                repo.dao.insertLoyaltyEvent(LocalLoyaltyEvent(id,org,a,p.id,holder,"activity",0,1,null,null,null,"",member,t))
                repo.dao.insertOutboxEvent(LocalOutboxEvent(UUID.randomUUID().toString(),orgId=org,aggregateType="loyalty",aggregateId=id,actionCode="loyalty_activity.recorded",payloadJson="{}",deviceSequence=t,createdAtEpochMs=t,state="synced"))
            }
            p
        }
        profile(AppRoute.PROFILE,"en","coiffure")
        show("ns-profile-list","Loyalty program").performClick()
        val list="loyalty-list"
        fun hit(text:String){show(list,text).assertIsEnabled().performClick();ui.waitForIdle()}
        hit("Local QA")
        hit("Membership and returns")
        fun journal()=runBlocking{repo.dao.retentionJournal(org,a,program.id,holder)}
        fun record(text:String,kind:String,value:String?=null){
            val previous=journal().size
            hit(text)
            ui.waitUntil(9000L){journal().size>previous}
            val entry=journal().last()
            check(entry.kind==kind && (value==null||entry.value==value))
            note("RET "+kind+" "+entry.channel+" PASS")
        }
        record("Attest customer agreement to join","member","yes")
        record("Card · Attest agreement","reminder","verbal")
        record("Card · Prepare draft","draft")
        show(list,"Card · Simulate without sending")
        record("Leave and stop reminders","member","no")
        show(list,"Attest customer agreement to join")
        ui.onNodeWithText("Card · Simulate without sending").assertDoesNotExist()
        snapshot("en-left")
        record("Attest customer agreement to join","member","yes")
        show(list,"Card · Attest agreement")
        ui.onNodeWithText("Card · Withdraw consent").assertDoesNotExist()
        ui.onNodeWithText("Card · Simulate without sending").assertDoesNotExist()
        check(journal().none{it.kind=="simulation"})
        snapshot("en-return")
        note("RET membership restart no prior permission and no draft replay PASS")
    }
}
