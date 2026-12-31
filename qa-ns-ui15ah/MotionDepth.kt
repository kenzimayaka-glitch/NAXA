package cm.naxa.naxaservices

import org.json.JSONObject
import org.json.JSONArray
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.AnnotatedString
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
class MotionDepth {
    @get:Rule val ui=createAndroidComposeRule<ComponentActivity>()
    private val args get()=androidx.test.platform.app.InstrumentationRegistry.getArguments()
    private val lang get()=args.getString("lang")!!
    private val site=UUID.randomUUID().toString()
    private val who=UUID.randomUUID().toString()
    private val org=UUID.randomUUID().toString()
    private val dev=UUID.randomUUID().toString()
    private var db:NsServicesDatabase?=null
    @After fun clean(){db?.close()}
    private val night get()=args.getString("theme")=="dark"
    private val large get()=args.getString("scale")=="2"
    private fun node(k:String)=ui.onNodeWithTag(k,true)
    private fun show(body:@Composable ()->Unit){
        val config=android.content.res.Configuration(ui.activity.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(lang))
            screenWidthDp=320
            fontScale=if(large)2f else 1f
        }
        val local=workspaceContext(ui.activity,config)
        ui.setContent {
            CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides local,
                LocalDensity provides androidx.compose.ui.unit.Density(LocalDensity.current.density,config.fontScale),
                LocalLayoutDirection provides if(lang=="ar")LayoutDirection.Rtl else LayoutDirection.Ltr){
                NaxaServicesTheme(light=!night){Surface(Modifier.fillMaxSize()){body()}}
            }
        }
    }
    private fun snap(stage:String,bar:Boolean=false):android.graphics.Bitmap {
        val image=(if(bar)node("pilot-bar") else ui.onRoot()).captureToImage().asAndroidBitmap()
        File(ui.activity.filesDir,stage+".png").outputStream().use { check(image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)) }
        return image
    }
    private val bSite=UUID.randomUUID().toString()
    private fun actor(role:String,sites:List<String> = listOf(site))=AuthSession("","",3600,false,
        AuthAccount(who,"Atelier",role,org,"Salon","multi_site_network",lang,sites,
        sites.map{AuthSite(it,"A",if(it==site)"Salon A" else "Salon B","","")},"coiffure"),dev)
    private fun lab():NaxaServicesLocalRepository {
        val d=Room.inMemoryDatabaseBuilder(ui.activity,NsServicesDatabase::class.java).build()
        db=d
        return NaxaServicesLocalRepository(d,LocalQueueOwner(org,who,dev))
    }
    private fun note(s:String){android.util.Log.i("NsDepth","PROOF "+s)}
    private fun waitTag(k:String){ui.waitUntil(14000){ui.onAllNodesWithTag(k,true).fetchSemanticsNodes().isNotEmpty()}}
    private fun firstNode(k:String)=ui.onAllNodesWithTag(k,true)[0]
    private fun edit(k:String,s:String){
        firstNode(k).performSemanticsAction(SemanticsActions.SetText){check(it(AnnotatedString(s)))}
    }
    private fun tap(k:String){
        firstNode(k).performScrollTo().assertIsDisplayed().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
    }
    private fun field(k:String)=firstNode(k).fetchSemanticsNode().config[SemanticsProperties.EditableText].text
    private fun at(list:String,k:String){
        node(list).performScrollToNode(hasTestTag(k))
        firstNode(k).performScrollTo().assertIsDisplayed()
    }
    private fun translated(fr:String,en:String,ar:String)=when(lang){"ar"->ar;"en"->en;else->fr}
    @Test fun collision(){
        check(BuildConfig.AUTH_FUNCTION_URL.startsWith("https://services.invalid/"))
        check(LocalIdentity.prefs.edit().putString("org",org).putString("site",site).putString("device",dev).putString("member",who).commit())
        URL.setURLStreamHandlerFactory { scheme->if(scheme!="https") null else object:URLStreamHandler(){
            override fun openConnection(u:URL):URLConnection=Isolated(u)
        }}
        val api=AuthApi(ui.activity)
        val start=runBlocking{api.login("atelier",UUID.randomUUID().toString(),true)}
        var accepted by mutableStateOf(false)
        var msg by mutableStateOf<String?>(null)
        var busy by mutableStateOf(false)
        show {
            val work=rememberCoroutineScope()
            if(accepted)Text("Salon A") else ChangePasswordScreen(busy,msg){old,new,id->
                busy=true
                work.launch{
                    runCatching{api.changePassword(start,old,new,id)}
                        .onFailure{msg=passwordUpdateFailure(it,lang,id.isNotBlank())}
                        .onSuccess{check(it.account.memberId==who && it.deviceId==start.deviceId);accepted=true}
                    busy=false
                }
            }
        }
        edit("personal-login","atelier.un")
        node("personal-login").performScrollTo().assertIsDisplayed()
        snap("start")
        val fresh=UUID.randomUUID().toString()+"Ab4"
        edit("ns-password-current",UUID.randomUUID().toString())
        edit("ns-password-new",fresh)
        edit("ns-password-confirm",fresh)
        tap("ns-password-submit")
        ui.waitUntil(15000){!busy && msg!=null}
        val expected=translated("Cet identifiant n’a pas pu être enregistré. Vérifiez-le ou choisissez-en un autre.","Could not save this login. Check it or choose another one.","تعذر حفظ هذا المعرّف. تحقّق منه أو اختر معرّفًا آخر.")
        check(msg==expected && !accepted && LocalIdentity.writes==1)
        ui.onNodeWithText(expected).performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("LAB_REJECT",substring=true).assertDoesNotExist()
        val prev=node("personal-login").getUnclippedBoundsInRoot().bottom
        val next=ui.onNodeWithText("كلمة المرور المؤقتة أو الحالية",substring=false,useUnmergedTree=true).getUnclippedBoundsInRoot().top
        note("current password label separation dp="+(next-prev).value)
        check(next>prev)
        snap("during")
        check(field("personal-login")=="atelier.un")
        note("HTTP409, translated, retained, no internal text")
        edit("personal-login","atelier.deux")
        node("personal-login").performScrollTo().assertIsDisplayed()
        check(field("personal-login")=="atelier.deux")
        snap("finish")
        tap("ns-password-submit")
        ui.waitUntil(15000){accepted}
        check(LocalIdentity.writes==2)
        node("personal-login").assertDoesNotExist()
        note("accepted after correction, same member and device, two requests")
    }
    @Test fun agenda(){
        val repo=lab()
        val base=AppointmentTime.parse(AppointmentTime.format(System.currentTimeMillis()+86400000L))!!
        fun add(name:String,t:Long)=runBlocking{repo.createAppointment(org,site,null,name,"Service",who,t,t+1800000L,0L,who)}
        val original=add("Alpha",base)
        val block=add("Bravo",base+7200000L)
        show{AgendaLocalContent(Modifier.windowInsetsPadding(WindowInsets.safeDrawing),repo,actor("receptionist"))}
        seek("ns-agenda",hasTestTag("move-time"))
        check(field("move-time")==AppointmentTime.format(base))
        edit("move-reason","Agenda")
        edit("move-time",AppointmentTime.format(block.startsAtMillis))
        firstNode("move-time").performScrollTo().assertIsDisplayed()
        snap("start")
        tap("move-submit")
        waitTag("move-error")
        node("move-error").performScrollTo().assertIsDisplayed().assertTextContains(translated("Le prestataire ou le poste est déjà réservé. Choisissez un autre créneau.","The provider or workstation is already booked. Choose another time.","الموعد محجوز لهذا الموظف أو المحطة. اختر وقتًا آخر."))
        check(field("move-reason")=="Agenda")
        val top=ui.onAllNodesWithText("التاريخ والوقت الجديدان",substring=true,useUnmergedTree=true)[0].getUnclippedBoundsInRoot().top
        val last=ui.onAllNodesWithText("لم يحضر",useUnmergedTree=false)[0].getUnclippedBoundsInRoot().bottom
        note("new date label separation dp="+(top-last).value)
        check(top>last)
        check(runBlocking{repo.dao.findAppointment(org,site,original.id)}==original)
        snap("during")
        note("conflict refused, localized and reason retained, row unchanged")
        edit("move-time",AppointmentTime.format(base+3600000L))
        node("move-error").assertDoesNotExist()
        tap("move-submit")
        waitTag("move-saved")
        node("move-saved").performScrollTo().assertIsDisplayed().assertTextContains(translated("Rendez-vous déplacé.","Appointment rescheduled.","تم تغيير موعد الحجز."))
        node("move-error").assertDoesNotExist()
        check(runBlocking{repo.dao.findAppointment(org,site,original.id)}!!.startsAtMillis==base+3600000L)
        check(runBlocking{repo.dao.findAppointment(org,site,block.id)}==block)
        snap("finish")
        note("new time committed, conflict cleared, other row unchanged")
    }
    private fun seek(list:String,matcher:SemanticsMatcher){
        ui.waitUntil(16000){runCatching{node(list).performScrollToNode(matcher)}.isSuccess}
    }
    @Test fun catalogue(){
        val repo=lab()
        val row=runBlocking{repo.createLocalService(org,bSite,"hair","Alpha",45,5000L)}
        var current by mutableStateOf(actor("site_manager",listOf(bSite,site)))
        show{ ServicesCatalogContent(Modifier.windowInsetsPadding(WindowInsets.safeDrawing),repo,current) }
        seek("catalogue-list",hasTestTag("catalogue-edit"))
        node("catalogue-edit").performScrollTo().assertIsDisplayed()
        snap("start")
        tap("catalogue-edit")
        at("catalogue-list","catalogue-name")
        check(field("catalogue-name")=="Alpha")
        edit("catalogue-name","Bravo")
        check(field("catalogue-name")=="Bravo")
        snap("during")
        note("site B edited with no save")
        ui.runOnUiThread{current=actor("cashier",listOf(site))}
        node("catalogue-restricted").assertIsDisplayed().assertTextContains(translated("Ce compte n’a plus accès au catalogue.","This account no longer has access to the catalogue.","لم يعد الكتالوج متاحًا لهذا الحساب."))
        node("catalogue-list").assertDoesNotExist()
        node("catalogue-submit").assertDoesNotExist()
        ui.onNodeWithText("Bravo").assertDoesNotExist()
        snap("finish")
        check(runBlocking{repo.dao.findService(org,bSite,row.id)}==row)
        check(runBlocking{repo.dao.observeServices(org,site).first()}.isEmpty())
        note("restricted, draft hidden, original unchanged, no cross-site write")
    }
    @Test fun stock(){
        val repo=lab()
        val sku=UUID.randomUUID().toString()
        val item=LocalInventoryItem(sku,org,site,"ABC","Coton","u",8.0,1.0,createdAtMillis=1L)
        val request=runBlocking{
            repo.dao.insertSite(LocalSite(site,org,"A","Salon A","","",createdAtMillis=1L))
            repo.dao.insertSite(LocalSite(bSite,org,"B","Salon B","","",createdAtMillis=1L))
            repo.dao.insertInventoryItem(item)
            repo.createInventoryTransfer(org,site,bSite,sku,2.0,who,"promoter")
        }
        show{StockContent(Modifier.windowInsetsPadding(WindowInsets.safeDrawing),repo,actor("promoter",listOf(site,bSite)))}
        seek("stock-list",hasTestTag("transfer-create"))
        node("transfer-create").performScrollTo().assertIsDisplayed().assertTextContains(translated("Créer une demande de transfert","Create transfer request","إنشاء طلب تحويل"))
        snap("start")
        seek("stock-list",hasTestTag("transfer-reason"))
        at("stock-list","transfer-rejected")
        node("transfer-rejected").assertIsNotEnabled()
        edit("transfer-reason","Erreur")
        node("transfer-rejected").assertIsEnabled()
        snap("during")
        tap("transfer-rejected")
        seek("stock-list",hasTestTag("transfer-refused"))
        node("transfer-refused").performScrollTo().assertIsDisplayed().assertTextContains(translated("Transfert refusé. Stock inchangé.","Transfer rejected. Stock unchanged.","تم رفض التحويل دون تغيير المخزون."))
        node("transfer-from").assertTextContains(translated("Site de départ · Salon A","Source location · Salon A","من الموقع Salon A"))
        node("transfer-to").assertTextContains(translated("Site d’arrivée · Salon B","Destination location · Salon B","إلى الموقع Salon B"))
        note("request label localized, source A and destination B explicitly labeled")
        node("transfer-rejected").assertDoesNotExist()
        node("transfer-approved").assertDoesNotExist()
        snap("finish")
        runBlocking{
            check(repo.dao.findManagementRecord(org,site,request.id)?.status=="rejected")
            check(repo.dao.findInventoryItem(sku,org,site)==item)
            check(repo.dao.observeInventoryItems(org,bSite).first().isEmpty())
            check(repo.dao.observeInventoryMovements(org,site).first().isEmpty() && repo.dao.observeInventoryMovements(org,bSite).first().isEmpty())
        }
        note("rejected, source eight, destination empty, no movements")
    }
    @Test fun benefit(){
        val repo=lab()
        val client=UUID.randomUUID().toString()
        val t=System.currentTimeMillis()
        val reward=runBlocking{
            repo.ensureDefaultLoyaltyPrograms(org,"coiffure")
            val p=repo.dao.findLoyaltyProgram(org,"coiffure","points")!!
            repo.dao.insertCustomer(LocalCustomer(client,org,site,"Alpha","","",false,t))
            val granted=LocalLoyaltyEvent(UUID.randomUUID().toString(),org,site,p.id,client,"reward_earned",0L,0L,1,null,"available","",who,t)
            repo.dao.insertLoyaltyEvent(granted)
            granted
        }
        var current by mutableStateOf(actor("promoter"))
        var exits=0
        show { LoyaltyProgramsContent(Modifier.windowInsetsPadding(WindowInsets.safeDrawing),repo,current,"coiffure",{exits++}) }
        seek("loyalty-list",hasText("Alpha"))
        ui.onNodeWithText("Alpha").performScrollTo().assertIsDisplayed()
        snap("start")
        ui.onNodeWithText("Alpha").performClick()
        val button=translated("Marquer comme utilisée","Mark as used","تحديد كمستخدمة")
        seek("loyalty-list",hasText(button))
        ui.onNodeWithText(button).performScrollTo().assertIsDisplayed().assertIsEnabled()
        snap("during")
        note("available reward, no redemption")
        ui.runOnUiThread{current=actor("site_manager")}
        node("loyalty-unavailable").assertIsDisplayed().assertTextContains(translated("La gestion de la fidélité est réservée au promoteur","Only promoters can manage loyalty","إدارة الولاء مخصصة للمروّج"))
        node("loyalty-list").assertDoesNotExist()
        ui.onNodeWithText(button).assertDoesNotExist()
        snap("finish")
        ui.onNodeWithText(translated("Retour","Back","رجوع")).performClick()
        check(exits==1)
        check(runBlocking{repo.dao.findLoyaltyEventById(org,reward.id)}==reward)
        note("restriction, controls removed, reward unchanged, return")
    }
}
