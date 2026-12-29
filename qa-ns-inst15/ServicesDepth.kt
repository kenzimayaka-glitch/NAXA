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

@RunWith(AndroidJUnit4::class)
class ServicesDepth {
    @get:Rule val ui=createAndroidComposeRule<ComponentActivity>()


    private val org=UUID.randomUUID().toString()
    private val site=UUID.randomUUID().toString()
    private val member=UUID.randomUUID().toString()
    private val user=AuthAccount(member,"Test","promoter",org,"Institution","multi_site_network","fr",
        listOf(site),listOf(AuthSite(site,"A","Test","","")))
    private val s=AuthSession("lab","",600,false,user,"terminal",android.os.SystemClock.elapsedRealtime()+600000L)
    private val receipt="a".repeat(64)
    private fun reply(state:String)=JSONObject().put("state",state).put("site",site).put("org",org)
        .put("member",member).put("receipt",receipt).put("stations",2).put("services",3).put("created",1760000000000L)
    private val calls=mutableListOf<String>()
    private var refuse=false
    private val current=mutableStateOf(s)
    private fun mount(lang:String){
        check(BuildConfig.AUTH_FUNCTION_URL.isBlank())
        val config=android.content.res.Configuration(ui.activity.resources.configuration).apply{
            setLocale(Locale.forLanguageTag(lang))
            fontScale=if(lang=="ar")2f else 1f
        }
        val local=workspaceContext(ui.activity,config)
        ui.setContent{
            CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides local,
             LocalDensity provides androidx.compose.ui.unit.Density(LocalDensity.current.density,config.fontScale),
             LocalLayoutDirection provides if(lang=="ar")LayoutDirection.Rtl else LayoutDirection.Ltr){
                NaxaServicesTheme(light=lang!="ar"){
                    Surface(Modifier.fillMaxSize()){
                        Column(Modifier.verticalScroll(rememberScrollState())){
                            InstitutionalBackupPanel(current.value){body->
                                check(body.getString("site")==site && body.getString("app")=="naxa-services")
                                val action=body.getString("action")
                                calls.add(action)
                                if(refuse)error("denied")
                                if(action=="restore"){
                                    check(body.getString("receipt")==receipt && body.getBoolean("confirm"))
                                }else check(!body.has("receipt")&&!body.has("confirm"))
                                reply(when(action){"access"->"authorized";"preview"->"preview";"restore"->"isolated";"create"->"verified";else->error("action")})
                            }
                        }
                    }
                }
            }
        }
    }
    private fun tag(name:String)=ui.onNodeWithTag("backup-"+name)
    private fun press(name:String){
        val node=tag(name)
        if(name!="confirm" && name!="cancel")node.performScrollTo()
        node.assertIsDisplayed().assertHasClickAction().assertHeightIsAtLeast(48.dp).performClick()
        ui.waitForIdle()
    }
    private fun scenario(lang:String){
        mount(lang)
        press("access")
        press("create");press("cancel")
        check(calls==listOf("access"))
        press("create");press("confirm")
        tag("verified").assertExists()
        press("preview");press("cancel")
        check("restore" !in calls)
        press("preview");press("confirm")
        tag("isolated").assertExists()
        check(calls==listOf("access","create","preview","preview","restore"))
        android.util.Log.i("NsDepth","PASS "+lang+" guarded steps, cancel both, preview then confirm isolated")
    }
    @Test fun french()=scenario("fr")
    @Test fun english()=scenario("en")
    @Test fun arabic()=scenario("ar")
    @Test fun revoked(){
        mount("fr")
        press("access");press("preview")
        ui.runOnIdle {current.value=s.copy(account=user.copy(memberId=UUID.randomUUID().toString()))}
        tag("confirm").assertDoesNotExist()
        refuse=true
        press("access")
        tag("failed").assertExists()
        tag("create").assertDoesNotExist()
        ui.runOnIdle {current.value=s.copy(account=user.copy(roleCode="cashier"))}
        ui.onNodeWithTag("institution-backup").assertDoesNotExist()
        check(calls==listOf("access","preview","access"))
        android.util.Log.i("NsDepth","PASS account switch drops receipt, network refusal, cashier hidden")
    }
    @Test fun denied() {
        runBlocking{
            var n=0
            val roles=listOf("network_manager","site_manager","workstation_manager","cashier","receptionist","hair_stylist","pressing_operator","stock_manager","accountant")
            val bad=roles.map{ s.copy(account=user.copy(roleCode=it)) }+listOf(s.copy(requirePasswordChange=true),s.copy(deadlineTick=0),s.copy(deviceId=""),s.copy(account=user.copy(activeSiteIds=emptyList())))
            for(item in bad) check(runCatching {InstitutionBackup(item,site){ n++;reply("authorized") }.execute("access")}.isFailure)
            check(n==0)
            for(field in listOf("org","site","member","receipt","state")){
                check(runCatching{InstitutionBackup(s,site){reply("isolated").put(field,"b".repeat(64))}.execute("restore",receipt)}.isFailure)
            }
            android.util.Log.i("NsDepth","PASS nine roles + four local denials and five mismatched confirmations")
        }
    }
}
