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
}
