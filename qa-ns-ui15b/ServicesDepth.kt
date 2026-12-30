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
    private fun show(lang:String,large:Boolean=false,body:@Composable ()->Unit){
        val config=android.content.res.Configuration(ui.activity.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(lang))
            screenWidthDp=if(large)320 else 360
            fontScale=if(large)2f else 1f
        }
        val local=workspaceContext(ui.activity,config)
        ui.setContent {
            CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides local,
                LocalDensity provides androidx.compose.ui.unit.Density(LocalDensity.current.density,config.fontScale),
                LocalLayoutDirection provides if(lang=="ar")LayoutDirection.Rtl else LayoutDirection.Ltr){
                NaxaServicesTheme(light=lang!="ar" && lang!="ff"){
                    Surface { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(8.dp)){body()} }
                }
            }
        }
    }
    private fun record(){
        val image=ui.onRoot().captureToImage().asAndroidBitmap()
        File(ui.activity.filesDir,"panel.png").outputStream().use { check(image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)) }
    }
    private fun point(day:String,x:Long)=PerformancePoint(day,x,0L,x,null)
    private fun transfer(lang:String,approved:String,received:String,night:Boolean) {
        fun item(i:Int)=LocalWorkflowEvent("e"+i,"company","from","inventory_transfer","t",
            if(i%2==0)"open" else "approved",if(i%2==0)"approved" else "received",
            "note-"+i,"actor-x",1767000000000L+i*60000)
        val foreign=listOf(item(40).copy(siteId="other"),item(41).copy(orgId="other"),
            item(42).copy(aggregateId="other"),item(43).copy(aggregateType="other"))
        fun rows(list:List<LocalWorkflowEvent>)=workflowSteps(list,"company","from","inventory_transfer","t")
        check(rows(foreign).isEmpty())
        val data=(0..6).map { item(it) }.reversed()+foreign
        var history by mutableStateOf(rows(data))
        check(history.size==7)
        show(lang,night){ ServiceHistory(history) {transferStage(it)} }
        fun note(i:Int)=ui.onNodeWithText("note-"+i,useUnmergedTree=true)
        val positions=(0..6).map { note(it).getUnclippedBoundsInRoot().top.value }
        check(positions.zipWithNext().all{ (a,b)->a<b })
        ui.onAllNodesWithText("approved",substring=true,ignoreCase=false,useUnmergedTree=true).assertCountEquals(0)
        ui.onAllNodesWithText("actor-x",substring=true,useUnmergedTree=true).assertCountEquals(0)
        ui.onAllNodesWithText(approved,substring=true,useUnmergedTree=true).assertCountEquals(7)
        ui.onAllNodesWithText(received,substring=true,useUnmergedTree=true).assertCountEquals(3)
        note(3).performScrollTo()
        val y=note(3).getUnclippedBoundsInRoot().top
        ui.runOnIdle{history=rows(listOf(item(7))+data)}
        check(y==note(3).getUnclippedBoundsInRoot().top)
        note(7).performScrollTo().assertIsDisplayed()
        record()
        ui.runOnIdle{history=rows(foreign)}
        ui.onNodeWithTag("service-history").assertDoesNotExist()
    }
    @Test fun historyFR()=transfer("fr","Approuvé","Réception confirmée",false)
    @Test fun historyEN()=transfer("en","Approved","Receipt confirmed",true)
    @Test fun historyAR()=transfer("ar","تمت الموافقة","تم الاستلام",true)
    @Test fun historyFF()=transfer("ff","Jaɓaama","Heɓaama",false)
    @Test fun tabsByContext(){
        val profiles=listOf(null,"pressing","coiffure","beaute","parfumerie","couture","reparation","menuiserie","garage","nettoyage","domicile","impression","photo_evenementiel")
        val roles=listOf("promoter","network_manager","site_manager","cashier","receptionist","hair_stylist","pressing_operator","stock_manager","accountant")
        val distinct=mutableSetOf<List<AppRoute>>()
        for(p in profiles) for(r in roles) for(local in listOf(true,false)) {
            val visible=AppRoute.values().filter { canAccessConfiguredRoute(it,r,p) &&
                if(local) it in offlineLocalRoutes else it!=AppRoute.LOCAL_ACCOUNT && it!=AppRoute.LOCAL_SITES }.toSet()
            val list=workspaceTabs(visible)
            check(list.distinct().size==5 && visible.containsAll(list))
            distinct.add(list)
        }
        var tabs by mutableStateOf(distinct.first())
        var active by mutableStateOf(AppRoute.DASHBOARD)
        show("ar",true) { WorkspaceBar(tabs,active,false){active=it} }
        for(group in distinct){
            ui.runOnIdle{tabs=group;active=AppRoute.DASHBOARD}
            for(t in group){
                val tag=if(t==AppRoute.MENU)"ns-nav-menu" else "ns-nav-"+t.name
                val n=ui.onNodeWithTag(tag)
                n.assertIsDisplayed().assertHasClickAction().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
                n.performClick().assertIsSelected()
                check(n.fetchSemanticsNode().config[SemanticsProperties.ContentDescription].first().any { it.code in 0x600..0x6ff })
            }
        }
        android.util.Log.i("NsDepth","234 configurations, "+distinct.size+" distinct bars")
        record()
    }
}
