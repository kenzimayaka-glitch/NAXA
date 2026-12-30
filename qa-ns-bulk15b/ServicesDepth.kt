package cm.naxa.naxaservices

import org.json.JSONObject
import org.json.JSONArray
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.unit.dp
import com.google.firebase.messaging.RemoteMessage
import cm.naxa.core.notifications.NotificationChannels
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.asAndroidBitmap
import kotlinx.coroutines.*
import androidx.compose.material3.MaterialTheme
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

import java.net.*
import java.io.*
import javax.net.ssl.HttpsURLConnection
import java.security.cert.Certificate

@RunWith(AndroidJUnit4::class)
class ServicesDepth {
    @get:Rule val ui=createAndroidComposeRule<ComponentActivity>()
    private fun id()=UUID.randomUUID().toString()
    private val org=id()
    private val member=id()
    private val site=id()
    private val other=id()
    private val owner=LocalQueueOwner(org,member,"terminal")
    private val db by lazy { Room.inMemoryDatabaseBuilder(ui.activity,NsServicesDatabase::class.java).build() }
    private val repo by lazy {NaxaServicesLocalRepository(db,owner)}
    private fun mount(lang:String,role:String){

        check(BuildConfig.AUTH_FUNCTION_URL=="https://services.invalid/naxa-services-auth")
        val config=android.content.res.Configuration(ui.activity.resources.configuration).apply{
            setLocale(Locale.forLanguageTag(lang))
            fontScale=if(lang=="ar")2f else 1f
        }
        val local=workspaceContext(ui.activity,config)


        val api=AuthApi(ui.activity)
        val prefs=NaxaServicesPreferences(ui.activity)
        val user=AuthAccount(member,"Pilot",role,org,"Atelier","multi_site_network",lang,
            listOf(site,other),listOf(AuthSite(site,"A","Nord","",""),AuthSite(other,"B","Sud","","")))
        val route=AppRoute.BILLING
        val session=AuthSession("lab","",600,false,user,"terminal",android.os.SystemClock.elapsedRealtime()+600000L)
        val ready=repo
        var next:AppRoute?=null
        ui.setContent{
            CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides local,
             LocalDensity provides androidx.compose.ui.unit.Density(LocalDensity.current.density,config.fontScale),
             LocalLayoutDirection provides if(lang=="ar")LayoutDirection.Rtl else LayoutDirection.Ltr){
                NaxaServicesTheme(light=lang!="ar"){

                    ErpScreen(false,route,api,session,repo,
                      "Fiction",role,lang!="ar",{},{next=it},{error("logout")},null,{},prefs,lang,{}, {},null,{},false,0,{},{})
                }
            }
        }
        ui.waitForIdle()

    }



    private fun pilot(lang:String,role:String){
        mount(lang,role)
        val list=ui.onNodeWithTag("bill-list")
        fun at(tag:String):SemanticsNodeInteraction{
            list.performScrollToNode(hasTestTag(tag))
            return ui.onNodeWithTag(tag).performScrollTo()
        }
        fun switch(from:String,to:String){
            list.performScrollToNode(hasText(from))
            ui.onNodeWithText(from).performScrollTo().performClick()
            ui.onNodeWithText(to).performClick()
            ui.waitForIdle()
        }
        at("billing-type-quote").performClick()
        at("bill-person").performTextReplacement("Pilot-A")
        at("bill-label").performTextReplacement("Ticket-A")
        at("bill-total").performTextReplacement("12000")
        switch("Nord","Sud")
        at("billing-type-invoice").assertIsSelected()
        for(tag in listOf("bill-person","bill-label","bill-total")){
            check(at(tag).fetchSemanticsNode().config[SemanticsProperties.EditableText].text.isEmpty())
        }
        at("bill-person").performTextReplacement("Pilot-B")
        switch("Sud","Nord")
        at("billing-type-quote").assertIsSelected()
        at("bill-person").assertTextContains("Pilot-A")
        at("bill-label").assertTextContains("Ticket-A")
        at("bill-total").assertTextContains("12000")
        val save=at("bill-save").fetchSemanticsNode().config[SemanticsActions.OnClick].action!!
        ui.runOnIdle{save();save()}
        ui.waitUntil(8000){runBlocking{repo.dao.observeManagementRecords(org,site).first().isNotEmpty()}}
        ui.waitForIdle()
        switch("Nord","Sud")
        at("bill-person").assertTextContains("Pilot-B")
        runBlocking{
            val quote=repo.dao.observeManagementRecords(org,site).first().single()
            check(quote.recordType=="quote" && quote.amountXaf==12000L && quote.paidXaf==0L && quote.counterparty=="Pilot-A")
            check(repo.dao.observeManagementRecords(org,other).first().isEmpty())
        }
        android.util.Log.i("NsDepth","PASS $lang $role A-B-A-B draft, double submit one quote, no posting B")
    }
    @Test fun promoter()=pilot("fr","promoter")
    @Test fun cashier()=pilot("en","cashier")
    @Test fun accountant()=pilot("ar","accountant")
    @Test fun siteManager()=pilot("ff-CM","site_manager")
    @Test fun atelier(){
      val name="pilot-"+id()
      fun open()=Room.databaseBuilder(ui.activity,NsServicesDatabase::class.java,name).build()
      var store=open()
      try{runBlocking{
        val r=NaxaServicesLocalRepository(store,owner)
        val now=System.currentTimeMillis()+3600000L
        val worker=id()
        val ref="AT-27"
        val quote=r.createManagementRecord(org,site,"quote","Q27",ref,"Pilot",15000,0,null,"open","{}",member)
        val visit=r.createAppointment(org,site,null,"Pilot",ref,worker,now,now+900000L,0,member)
        val alt=r.createAppointment(org,site,null,"Pilot-B","Second",id(),now,now+900000L,0,member)
        r.transitionAppointmentStatus(org,site,alt.id,"no_show","Absent",member,alt)
        check(runCatching{r.transitionAppointmentStatus(org,site,alt.id,"confirmed","Late",member,alt)}.isFailure)
        val confirmed=r.transitionAppointmentStatus(org,site,visit.id,"confirmed","Dépôt",member,visit)
        val order=r.createPressingOrder(org,site,null,"Pilot","",ref,15000,0,now+86400000L,member)
        val results=List(2){async(Dispatchers.IO){runCatching{r.advancePressingOrder(order,member,"Atelier")}.isSuccess}}.awaitAll()
        check(results.count{it}==1)
        store.close()
        store=open()
        val resumed=NaxaServicesLocalRepository(store,owner)
        val dao=resumed.dao
        check(dao.findPressingOrder(order.id,org,other)==null)
        check(dao.findManagementRecord(org,site,quote.id)==quote)
        check(dao.findAppointment(org,site,visit.id)==confirmed)
        for(status in listOf("in_progress","ready")){
            val current=dao.findPressingOrder(order.id,org,site)!!
            check(current.status==status)
            resumed.advancePressingOrder(current,member,"Atelier")
        }
        val out=dao.findPressingOrder(order.id,org,site)!!
        check(out.status=="picked_up" && out.depositXaf==0L)
        check(runCatching{resumed.advancePressingOrder(out,member,"Again")}.isFailure)
        check(dao.observePressingStatusEvents(order.id,org,site).first().size==3)
        resumed.transitionAppointmentStatus(org,site,visit.id,"completed","Terminé",member,confirmed)
        val invoice=resumed.createManagementRecord(org,site,"invoice","F27",ref,"Pilot",out.totalXaf,0,null,"open","{}",member)
        check(invoice.amountXaf==quote.amountXaf && invoice.paidXaf==0L)
        check(dao.observeManagementRecords(org,site).first().size==2)
        check(dao.observeManagementRecords(org,other).first().isEmpty())
        android.util.Log.i("NsDepth","PASS Atelier quote parallel appointment absence concurrent ticket reopen delivery open invoice")
      }}finally{store.close();ui.activity.deleteDatabase(name)}
    }

    @Test fun permissions(){
        val roles=listOf("promoter","network_manager","site_manager","cashier","accountant","receptionist","hair_stylist","pressing_operator","stock_manager","workstation_manager")
        val routes=listOf(AppRoute.BILLING,AppRoute.TEAM,AppRoute.AGENDA,AppRoute.PRESSING,AppRoute.WORK_ORDERS,AppRoute.CUSTOMER_PROMOTIONS)
        val masks=listOf("111111","111110","111110","100000","100000","001110","001000","000100","000000","000000")
        var cases=0
        for((i,role) in roles.withIndex()) for(profile in listOf("pressing","coiffure","parfumerie")) for((j,route) in routes.withIndex()){
            val visible=when(route){
                AppRoute.AGENDA->profile!="parfumerie"
                AppRoute.PRESSING->profile=="pressing"
                AppRoute.WORK_ORDERS->profile!="pressing"
                else->true
            }
            check(canAccessConfiguredRoute(route,role,profile)==(visible && masks[i][j]=='1')){"$profile $role $route"}
            cases++
        }
        android.util.Log.i("NsDepth","PASS $cases role-profile routing decisions")
    }
    @Test fun loyalty(){
        val r=repo
        runBlocking{
            r.ensureDefaultLoyaltyPrograms(org,"pressing")
            val prog=r.dao.findLoyaltyProgram(org,"pressing","points")!!
            val user=AuthAccount(member,"Pilot","promoter",org,"Atelier","multi_site_network","fr",
                listOf(site),listOf(AuthSite(site,"A","Nord","","")),activityProfile="pressing")
            val session=AuthSession("lab","",600,false,user,"terminal",android.os.SystemClock.elapsedRealtime()+600000L)
            val wrong=listOf(session.copy(deviceId=id()),session.copy(requirePasswordChange=true),
                session.copy(account=user.copy(activityProfile="coiffure")),session.copy(account=user.copy(memberId=id())),
                session.copy(account=user.copy(organizationId=id())),session.copy(account=user.copy(activeSiteIds=emptyList())))
            for(s in wrong)check(runCatching{r.enrollCard(s,site,prog,true)}.isFailure)
            check(runCatching{r.enrollCard(session,site,prog,false)}.isFailure)
            check(r.dao.observeCustomers(org,site).first().isEmpty())
            val holder=r.enrollCard(session,site,prog,true)
            val feed=suspend {r.dao.retentionJournal(org,site,prog.id,holder.id)}
            check(feed().size==1)
            for(s in wrong)check(runCatching{r.retention(s,site,prog,holder.id,"reminder","explicit")}.isFailure)
            repeat(2){r.retention(session,site,prog,holder.id,"reminder","explicit")}
            repeat(2){r.retention(session,site,prog,holder.id,"reminder","no")}
            repeat(2){r.retention(session,site,prog,holder.id,"member","no")}
            check(feed().map{it.value}==listOf("yes","explicit","no","no"))
            check(runCatching{r.retention(session,site,prog,holder.id,"reminder","explicit")}.isFailure)
            check(r.dao.observeLoyaltyEvents(org,site,prog.id).first().isEmpty())
            android.util.Log.i("NsDepth","PASS 6 mismatches denied twice, optional card, consent withdrawal x2, no credit")
        }
    }

    @Test fun ledger(){
        check(!BuildConfig.BILLING_SETTLEMENT_ENABLED)
        val r=repo
        runBlocking{
            for(type in listOf("invoice","customer_receivable","refund_due")){
                suspend fun create(amount:Long,state:String)=r.createManagementRecord(org,site,type,id(),"AT-28","Pilot",12500,amount,null,state,"{}",member)
                check(runCatching {create(1L,"partial")}.isFailure)
                check(runCatching {create(12500L,"paid")}.isFailure)
                val item=create(0L,"open")
                for((state,total) in listOf("partial" to 1L,"paid" to 12500L)){
                    check(runCatching{r.transitionManagementRecord(org,site,item.id,state,"Simulation",member,total)}.isFailure)
                    check(r.dao.findManagementRecord(org,site,item.id)==item)
                }
                check(runCatching{r.transitionManagementRecord(org,other,item.id,"cancelled","Erreur",member)}.isFailure)
                val closed=r.transitionManagementRecord(org,site,item.id,"cancelled","Erreur",member)
                check(closed.status=="cancelled" && closed.paidXaf==0L)
            }
            check(r.dao.observeManagementRecords(org,site).first().size==3)
            for(type in listOf("quote","credit_note")){
                for(outcome in listOf("approved","rejected","cancelled")){
                    val item=r.createManagementRecord(org,site,type,id(),"AT-28","Pilot",12500,0,null,"open","{}",member)
                    val changed=r.transitionManagementRecord(org,site,item.id,outcome,"Atelier",member)
                    check(changed.status==outcome)
                    check(runCatching{r.transitionManagementRecord(org,site,item.id,outcome,"Encore",member)}.isFailure)
                }
            }
            check(r.dao.observeManagementRecords(org,site).first().size==9)
            check(r.dao.observeManagementRecords(org,other).first().isEmpty())
            android.util.Log.i("NsDepth","PASS 12 V23 exclusions 3 wrong sites 3 cancellations 6 terminal outcomes 6 repeats")
        }
    }
}
