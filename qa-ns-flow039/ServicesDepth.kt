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
    @Test fun catalog() {
        var count=0
        fun verify(fr:String,en:String=fr) {
            val ar=workflowText("ar",fr,en)
            check(workflowText("fr",fr,en)==fr && (ar.any{it.code in 0x600..0x6ff}||ar.matches(Regex("A[2-6]")))){"missing label "+fr}
            check(workflowText("en",fr,en).isNotBlank())
            count++
        }
        for (w in ActivityWorkflows.all){
            verify(w.titleFr,w.titleEn)
            verify(w.purposeFr,w.purposeEn)
            w.stages.forEach {verify(it.labelFr,it.labelEn)}
            w.fields.forEach{ f->
                verify(f.labelFr,f.labelEn)
                f.options.forEach{ verify(it.labelFr,it.labelEn) }
                f.helpFr?.let{ verify(it);check(workflowText("en",it)!=it) }
            }
            w.notesFr.forEach {verify(it);check(workflowText("en",it)!=it)}
        }
        check(ActivityWorkflows.all.size==13)
        note("catalog FR EN AR "+count+" label bindings PASS")
    }
    @Test fun arabicRecords(){
        val id=UUID.randomUUID().toString()
        runBlocking {repo.dao.insertManagementRecord(LocalManagementRecord(id,org,a,"repair_order","QA","جهاز",
            "اختبار",0,0,null,"received","""{"activity_profile":"reparation","fields":{"device":"ABC"}}""",member,1L))}
        profile(AppRoute.WORK_ORDERS,"ar","reparation")
        val list="ns-records"
        ui.onNodeWithText("مسار النشاط — الإصلاح والصيانة").assertExists()
        ui.onNodeWithText("• سجل حالة الجهاز والملحقات المسلّمة معه.").assertExists()
        snapshot("ar-record")
        val action="التشخيص"
        show(list,action).assertIsNotEnabled()
        ui.onNodeWithText("سبب تغيير الحالة مطلوب").performTextReplacement("فحص")
        show(list,action).assertIsEnabled().performClick()
        ui.waitUntil(10000L){runBlocking{repo.dao.findManagementRecord(org,a,id)?.status=="diagnostic"}}
        show(list,"إعداد عرض السعر").assertIsNotEnabled()
        show(list,"تم استلام الجهاز ← التشخيص · فحص")
        snapshot("ar-history")
        note("AR workflow received to diagnosis plus localized history PASS")
    }
    @Test fun frenchAgenda(){
        val id=UUID.randomUUID().toString()
        val time=System.currentTimeMillis()+3600000L
        runBlocking {repo.dao.insertAppointment(LocalAppointment(id,org,a,null,"QA","Visite",member,time,time+3600000L,0,actorMemberId=member,createdAtMillis=1))}
        profile(AppRoute.AGENDA,"fr","coiffure")
        val list="ns-agenda"
        val reason="Motif de modification obligatoire"
        show(list,"Confirmer").assertIsNotEnabled()
        ui.onNodeWithText(reason).performTextReplacement("x".repeat(501))
        show(list,"Confirmer").assertIsNotEnabled()
        show(list,"500 caractères maximum")
        snapshot("fr-limit")
        for((button,status) in listOf("Confirmer" to "confirmed","Terminer" to "completed")){
            show(list,reason).performTextReplacement("Visite")
            show(list,button).assertIsEnabled().performClick()
            ui.waitUntil(10000L){runBlocking {repo.dao.findAppointment(org,a,id)?.status==status}}
        }
        show(list,"Carte de fidélité").assertIsEnabled()
        ui.onNodeWithText("Confirmer").assertDoesNotExist()
        ui.onNodeWithText("Terminer").assertDoesNotExist()
        snapshot("fr-complete")
        note("FR appointment long reason, confirmation, completion and card entry PASS")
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
        record("Email · Attest agreement","reminder","verbal")
        record("Email · Prepare draft","draft")
        show(list,"Email · Simulate without sending")
        snapshot("en-draft")
        record("Email · Withdraw consent","reminder","no")
        ui.onNodeWithText("Email · Simulate without sending").assertDoesNotExist()
        record("Card · Attest agreement","reminder","verbal")
        record("Card · Prepare draft","draft")
        record("Card · Simulate without sending","simulation")
        ui.onNodeWithText("Card · Simulate without sending").assertDoesNotExist()
        record("Satisfied","feedback","high")
        check(journal().count{it.kind=="simulation"}==1)
        check(runBlocking{repo.dao.validVisits(org,a,program.id,holder)}.size==2)
        note("RET simulation only, no double credit PASS")
    }
}
