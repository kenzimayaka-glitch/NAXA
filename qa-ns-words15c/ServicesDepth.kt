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
import androidx.compose.material3.Text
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
    private fun mount(lang:String,mode:String){

        check(BuildConfig.AUTH_FUNCTION_URL=="https://services.invalid/naxa-services-auth")
        val config=android.content.res.Configuration(ui.activity.resources.configuration).apply{
            setLocale(Locale.forLanguageTag(lang))
            fontScale=if(lang=="ar")2f else 1f
        }
        val local=workspaceContext(ui.activity,config)


        val api=AuthApi(ui.activity)
        val prefs=NaxaServicesPreferences(ui.activity)
        val user=AuthAccount(member,"Pilot","promoter",org,"Atelier","multi_site_network",lang,
            listOf(site,other),listOf(AuthSite(site,"A","Nord","",""),AuthSite(other,"B","Sud","","")))
        val route=AppRoute.BILLING
        val session=AuthSession("lab","",600,false,user,"terminal",android.os.SystemClock.elapsedRealtime()+600000L)
        val ready=repo
        if(mode=="bill")runBlocking{
            val row=ready.createManagementRecord(org,site,"quote","D-28","Atelier","Atelier",15000,0,null,"open","{}",member)
            ready.transitionManagementRecord(org,site,row.id,"approved","Accord",member)
            ready.createManagementRecord(org,site,"invoice","F-28","Atelier","Atelier",15000,0,null,"open","{}",member)
        }
        ui.setContent {
            CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides local,
              LocalDensity provides androidx.compose.ui.unit.Density(LocalDensity.current.density,config.fontScale),
              LocalLayoutDirection provides if(lang=="ar")LayoutDirection.Rtl else LayoutDirection.Ltr){
                NaxaServicesTheme(light=lang!="ar"){
                    when(mode) {
                        "bill" -> ErpScreen(false,route,api,session,repo,"Fiction","promoter",lang!="ar",{},{},{error("logout")},null,{},prefs,lang,{}, {},null,{},false,0,{},{})
                        "alerts" -> NotificationInboxContent(Modifier,session,api,{})
                        "brief" -> Column(Modifier.verticalScroll(rememberScrollState())){ ReviewDemo(session) }
                        else -> Column(Modifier.verticalScroll(rememberScrollState())){
                            Text(workstationLabel("pressing_counter"))
                            Text(changeReviewTitle("appointment"))
                            Text(changeReviewTitle("INTERNAL_SENTINEL"))
                            Text(rewardTitle("discount_xaf"))
                            Text(workspaceRole("pressing_operator",lang=="en",lang=="ar"))
                            Text(visibleState("INTERNAL_SENTINEL"))
                            Text(androidx.compose.ui.res.stringResource(R.string.device_account_id_optional))
                            Text(notificationFallbackTitle("INTERNAL_SENTINEL",lang))
                            Text(alertSetupProblem(lang))
                        }
                    }
                }
            }
        }
        ui.waitForIdle()
        fun tr(fr:String,en:String,ar:String)=when(lang){"en"->en;"ar"->ar;else->fr}
        when(mode){
            "bill" -> {
                val list=ui.onNodeWithTag("bill-list")
                ui.waitForIdle()
                for(s in listOf(tr("Approuvé","Approved","معتمد"),tr("À régler","Outstanding","مستحق"))){
                    list.performScrollToNode(hasText(s))
                    ui.onNodeWithText(s).performScrollTo().assertIsDisplayed()
                }
            }
            "alerts" -> ui.onNodeWithText(tr("Les alertes sur téléphone","Phone alerts are unavailable","إشعارات الهاتف غير متاحة"),substring=true).assertIsDisplayed()
            "brief" -> {
                ui.onNodeWithTag("pilot-open").performScrollTo().performClick()
                ui.onNodeWithText(tr("cinq priorités fictives","five fictional priorities","الأولويات الخمس"),substring=true).assertExists()
                ui.onNodeWithTag("pilot-cancel").performClick()
                ui.onNodeWithText(tr("Ordre initial","Original order","الترتيب الأصلي")).assertExists()
            }
            else -> {
                for(s in listOf(tr("Comptoir du pressing","Laundry counter","منضدة المغسلة"),tr("Rendez-vous","Appointment","موعد"),
                    tr("Modification à vérifier","Change to review","تغيير للمراجعة"),tr("Remise FCFA","XAF discount","خصم بفرنك CFA"),
                    tr("État à vérifier","Check status","تحقّق من الحالة"),tr("Nouvelle notification","New notification","إشعار جديد"),
                    tr("Identifiant du compte","Account ID","معرّف الحساب"),tr("Impossible d’activer","Couldn’t turn","تعذّر تفعيل"))) ui.onNodeWithText(s,substring=true).assertExists()
                check(notificationFallbackTitle("stock.threshold",lang)==tr("Seuil de stock atteint","Stock threshold reached","بلغ المخزون حد التنبيه"))
            }
        }
        for(x in listOf("INTERNAL_SENTINEL","UUID","Firebase","FCM_","pending_approval","discount_xaf","pressing_counter","pressing_operator","endpoint","review_required")){
            ui.onAllNodesWithText(x,substring=true).assertCountEquals(0)
        }
        android.util.Log.i("NsDepth","PASS editorial $lang $mode")
    }
    @Test fun alertsfr()=mount("fr","alerts")
    @Test fun alertsen()=mount("en","alerts")
    @Test fun alertsar()=mount("ar","alerts")
    @Test fun labelsfr()=mount("fr","labels")
    @Test fun labelsen()=mount("en","labels")
    @Test fun labelsar()=mount("ar","labels")
    @Test fun brieffr()=mount("fr","brief")
    @Test fun briefen()=mount("en","brief")
    @Test fun briefar()=mount("ar","brief")
    @Test fun billfr()=mount("fr","bill")
    @Test fun billen()=mount("en","bill")
    @Test fun billar()=mount("ar","bill")
    private fun auth(role:String,profile:String="pressing",mode:String="multi_site_network",lang:String="fr")=AuthSession("lab","",600,false,
        AuthAccount(member,"Pilot",role,org,"Atelier",mode,lang,listOf(site),listOf(AuthSite(site,"A","Nord","","")),activityProfile=profile),
        "terminal",android.os.SystemClock.elapsedRealtime()+600000L)
    private fun doc(type:String,title:String="AT",at:Long=1L) =
        LocalManagementRecord(id(),org,site,type,id(),title,"Atelier",12500,0,null,"open","{}",member,at)
    @Test fun matrix() {
        val roles=listOf("promoter","network_manager","site_manager","cashier","accountant","receptionist","hair_stylist","pressing_operator","stock_manager","workstation_manager")
        val profiles=listOf("pressing","coiffure","beaute","parfumerie","couture","reparation","menuiserie","garage","nettoyage","domicile","impression","photo_evenementiel","autre")
        val groups=listOf(
            "1111100000" to "quote invoice credit_note refund_due customer_receivable",
            "1110000010" to "purchase supplier inventory_transfer",
            "1110100000" to "tax_estimate business_goal staff_break_start staff_break_end staff_clock_in staff_clock_out",
            "1110000000" to "staff_bonus staff_commission staff_advance",
            "1000000000" to "subscription_request",
            "1111000000" to "cash_receipt",
            "1110010000" to "work_order service_order repair_order",
            "1110011000" to "appointment_waitlist",
            "1111111111" to "support_chat",
            "0000000000" to "unknown")
        var total=0
        for((idx,role) in roles.withIndex())for(p in profiles)for(mode in listOf("solo","single_site_multi_workstation","multi_site_network")){
            val s=auth(role,p,mode)
            for((mask,types) in groups)for(type in types.split(" ")){
                val allowed=mask[idx]=='1' && !(p=="pressing"&&type.endsWith("_order")) && !(p=="parfumerie"&&type=="appointment_waitlist")
                val item=doc(type)
                check(profileRecordVisible(s,site,p,item)==allowed){"$role $p $type"}
                total++
            }
            val q=doc("invoice")
            check(!profileRecordVisible(s,site,p,q.copy(orgId=id())))
            check(!profileRecordVisible(s,other,p,q.copy(siteId=other)))
            check(!profileRecordVisible(s,site,p,q.copy(siteId=other)))
            check(!profileRecordVisible(s.copy(requirePasswordChange=true),site,p,q))
            check(!profileRecordVisible(s,site,p,doc("support_chat").copy(actorMemberId=id())))
        }
        android.util.Log.i("NsDepth","PASS profile decisions $total and 1950 scope exclusions")
    }
    private fun live(lang:String){
        check(BuildConfig.AUTH_FUNCTION_URL=="https://services.invalid/naxa-services-auth")
        val config=android.content.res.Configuration(ui.activity.resources.configuration).apply{
            setLocale(Locale.forLanguageTag(lang));fontScale=if(lang=="ar")2f else 1f
        }
        val local=workspaceContext(ui.activity,config)
        val api=AuthApi(ui.activity)
        val prefs=NaxaServicesPreferences(ui.activity)
        val ready=repo
        runBlocking{
            ready.dao.insertManagementRecord(doc("invoice","PIECE-NORD",1))
            ready.dao.insertManagementRecord(doc("supplier","FOURNITURES",2))
            ready.dao.insertManagementRecord(doc("invoice","SUD",3).copy(siteId=other))
            repeat(31){ready.dao.insertManagementRecord(doc("staff_bonus","PRIME-$it",100L+it))}
        }
        val role=mutableStateOf("promoter")
        ui.setContent {
            CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides local,
              LocalDensity provides androidx.compose.ui.unit.Density(LocalDensity.current.density,config.fontScale),
              LocalLayoutDirection provides if(lang=="ar")LayoutDirection.Rtl else LayoutDirection.Ltr){
                NaxaServicesTheme(light=lang!="ar"){
                    ProfileContent(Modifier,auth(role.value,lang=lang),api,"pressing",ready,prefs,{}, {})
                }
            }
        }
        val list=ui.onNodeWithTag("ns-profile-list")
        fun see(s:String){
            ui.waitForIdle()
            list.performScrollToNode(hasText(s))
            ui.onNodeWithText(s).performScrollTo().assertIsDisplayed()
        }
        list.performScrollToNode(hasTestTag("member-reference"))
        ui.onAllNodesWithText(member,substring=true).assertCountEquals(0)
        ui.onNodeWithTag("member-reference").performScrollTo().performClick()
        ui.onNodeWithText(member).assertExists()
        ui.onNodeWithTag("member-reference").performClick()
        ui.onAllNodesWithText(member,substring=true).assertCountEquals(0)
        see("PRIME-30")
        fun switch(next:String){ui.runOnIdle{role.value=next};ui.waitForIdle()}
        switch("cashier")
        see("PIECE-NORD")
        for(x in listOf("PRIME-","FOURNITURES","SUD"))ui.onAllNodesWithText(x,substring=true).assertCountEquals(0)
        switch("stock_manager")
        see("FOURNITURES")
        ui.onAllNodesWithText("PIECE-NORD").assertCountEquals(0)
        switch("pressing_operator")
        list.performScrollToNode(hasTestTag("profile-history-empty"))
        ui.onNodeWithTag("profile-history-empty").assertExists()
        switch("site_manager")
        see("PRIME-30")
        android.util.Log.i("NsDepth","PASS profile $lang five roles cutoff 30 and two locations")
    }
    @Test fun profilefr()=live("fr")
    @Test fun profileen()=live("en")
    @Test fun profilear()=live("ar")

    @Test fun messages(){
        val start=AppointmentTime.parse("2095-02-19 11:30")!!
        for(lang in listOf("fr","en","ar","ff-CM")){
            val text=serviceDraftText(start,lang)
            check("19/02/2095" in text && "11:30" in text)
            check(serviceDraftText(null,lang).none{it.isDigit()})
        }
        var stamp by mutableStateOf<Long?>(null)
        ui.setContent { NaxaServicesTheme(light=true){ServiceMessageDraft(stamp,"fr")} }
        for(slot in listOf(null,start)){
            ui.runOnIdle{stamp=slot}
            ui.onNodeWithTag("service-draft").performClick()
            ui.onNodeWithTag("service-preview").assertTextEquals(serviceDraftText(slot,"fr"))
            ui.onNodeWithTag("service-cancel").performClick()
            ui.onNodeWithTag("service-preview").assertDoesNotExist()
        }
        ui.runOnIdle{stamp=1L}
        ui.onNodeWithTag("service-draft").performClick()
        ui.onNodeWithTag("service-preview").assertDoesNotExist()
        android.util.Log.i("NsDepth","PASS four languages draft preview cancel and expired")
    }

    private fun protectedActions(lang:String,team:Boolean){
        val config=android.content.res.Configuration(ui.activity.resources.configuration).apply{
            setLocale(Locale.forLanguageTag(lang));fontScale=if(lang=="ar")2f else 1f
        }
        val local=workspaceContext(ui.activity,config)
        val api=AuthApi(ui.activity)
        val ready=repo
        val role=mutableStateOf("promoter")
        val controller=mutableStateOf(true)
        ui.setContent{
            CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides local,
              LocalDensity provides androidx.compose.ui.unit.Density(LocalDensity.current.density,config.fontScale),
              LocalLayoutDirection provides if(lang=="ar")LayoutDirection.Rtl else LayoutDirection.Ltr) {
                NaxaServicesTheme(light=lang!="ar"){
                    val active=auth(role.value,mode="multi_site_network",lang=lang)
                    key(role.value,controller.value){
                        if(team) TeamPerformanceContent(Modifier,ready,active)
                        else OrganizationWorkspaceContent(Modifier,if(controller.value)AppRoute.SITES else AppRoute.ORGANIZATION,ready,api,active,{})
                    }
                }
            }
        }
        val list=ui.onNodeWithTag(if(team)"ns-hours" else "workspace-org-list")
        fun verify(r:String,allowed:Boolean){
            ui.runOnIdle{role.value=r}
            ui.waitForIdle()
            val keyIndex=list.fetchSemanticsNode().config[SemanticsProperties.IndexForKey]
            val normal=if(team)"hours-history" else "site-list"
            check(keyIndex(normal)>=0)
            for(key in if(team) listOf("pay-entry","pay-history") else listOf("add-site")){
                check((keyIndex(key)>=0)==allowed){"entry $r $key"}
                if(allowed)list.performScrollToKey(key)
            }
            list.performScrollToKey(normal)
        }
        verify("promoter",true)
        if(team){
            verify("accountant",false)
            verify("site_manager",true)
            verify("network_manager",true)
        }else{
            verify("network_manager",false)
            ui.runOnIdle{controller.value=false}
            ui.waitForIdle()
            val note=when(lang){"ar"->"يمكن لصاحب المشروع فقط";"en"->"Only the owner can change";else->"Seul le promoteur peut modifier"}
            list.performScrollToNode(hasText(note,substring=true))
            ui.onNodeWithText(note,substring=true).assertExists()
            ui.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        }
        android.util.Log.i("NsDepth","PASS actions $lang team=$team")
    }
    @Test fun teamfr()=protectedActions("fr",true)
    @Test fun teamen()=protectedActions("en",true)
    @Test fun teamar()=protectedActions("ar",true)
    @Test fun networkfr()=protectedActions("fr",false)
    @Test fun networken()=protectedActions("en",false)
    @Test fun networkar()=protectedActions("ar",false)

    @Test fun preferencesScope(){
        val role=mutableStateOf("cashier")
        val ready=repo
        val api=AuthApi(ui.activity)
        ui.setContent{
            NaxaServicesTheme(light=true) {
                key(role.value) { SettingsContent(Modifier,ready,auth(role.value),api,true,{},{},{}) }
            }
        }
        val list=ui.onNodeWithTag("ns-preferences")
        for(r in listOf("cashier","stock_manager","network_manager","pressing_operator","accountant")){
            ui.runOnIdle{role.value=r}
            ui.waitForIdle()
            val ix=list.fetchSemanticsNode().config[SemanticsProperties.IndexForKey]
            check(ix("device-information")>=0)
            check((ix("supplier-updates")>=0)==(r in setOf("stock_manager","network_manager")))
            list.performScrollToKey("device-information")
            ui.onAllNodesWithText(org,substring=true).assertCountEquals(0)
            ui.onAllNodesWithText(member,substring=true).assertCountEquals(0)
            ui.onNodeWithText("Atelier",substring=true).assertExists()
        }
        android.util.Log.i("NsDepth","PASS settings roles and no raw account ids")
    }

    @Test fun stockPreview(){
        val config=android.content.res.Configuration(ui.activity.resources.configuration)
        val ready=repo
        val lang=mutableStateOf("fr")
        ui.setContent{
            val tag=lang.value
            val scoped=remember(tag){android.content.res.Configuration(config).apply{setLocale(Locale.forLanguageTag(tag))}}
            CompositionLocalProvider(LocalConfiguration provides scoped,LocalContext provides remember(scoped){workspaceContext(ui.activity,scoped)},
                LocalLayoutDirection provides if(tag=="ar")LayoutDirection.Rtl else LayoutDirection.Ltr){
                NaxaServicesTheme(light=tag!="ar"){ key(tag) { StockContent(Modifier,ready,auth("stock_manager",lang=tag)) } }
            }
        }
        for((tag,label) in listOf("fr" to "Télécharger le modèle","en" to "Download template","ar" to "تنزيل النموذج")){
            ui.runOnIdle{lang.value=tag}
            ui.waitForIdle()
            ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(label))
            ui.onNodeWithText(label).performScrollTo().assertIsDisplayed()
        }
        android.util.Log.i("NsDepth","PASS stock import controls FR EN AR, no import")
    }
}
