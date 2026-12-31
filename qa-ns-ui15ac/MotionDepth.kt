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
    @Test fun scope(){
        val second=UUID.randomUUID().toString()
        fun scopeFor(id:String,label:String)=AuthSession("","",3600,false,AuthAccount(who,"Atelier","accountant",org,"Atelier","multi_site_network",lang,listOf(id),listOf(AuthSite(id,"A",label,"","")),"pressing"),dev)
        var session by mutableStateOf(scopeFor(site,"Atelier Alpha"))
        val gate=java.util.concurrent.CountDownLatch(1)
        val armed=java.util.concurrent.atomic.AtomicBoolean()
        val seen=java.util.concurrent.atomic.AtomicBoolean()
        val expired=java.util.concurrent.atomic.AtomicBoolean()
        val previous=java.util.concurrent.atomic.AtomicInteger()
        val current=java.util.concurrent.atomic.AtomicInteger()
        val database=Room.inMemoryDatabaseBuilder(ui.activity,NsServicesDatabase::class.java)
            .setQueryCallback(androidx.room.RoomDatabase.QueryCallback { sql, values ->
                if(sql.trimStart().startsWith("SELECT",true)) {
                    if(site in values && armed.get()){
                        previous.incrementAndGet()
                        if(seen.compareAndSet(false,true)){
                            if(!gate.await(22,java.util.concurrent.TimeUnit.SECONDS))expired.set(true)
                        }
                    }
                    if(second in values)current.incrementAndGet()
                }
            },java.util.concurrent.Executor { it.run() }).build()
        db=database
        val repo=NaxaServicesLocalRepository(database,LocalQueueOwner(org,who,dev))
        val enabled=SemanticsMatcher.keyNotDefined(SemanticsProperties.Disabled)
        val list=node("report-list")
        fun loaded(){
            ui.waitUntil(18000){ui.onAllNodes(hasText("PDF") and enabled).fetchSemanticsNodes().isNotEmpty()}
            ui.onNodeWithText("PDF").assertIsEnabled()
            ui.onNodeWithText("XLSX").assertIsEnabled()
        }
        fun siteShown(label:String){
            list.performScrollToNode(hasText(label))
            ui.onNodeWithText(label).assertIsDisplayed()
        }
        try{
            show { ReportsContent(Modifier.windowInsetsPadding(WindowInsets.safeDrawing),repo,session) }
            loaded()
            siteShown("Atelier Alpha")
            val a=snap("start")
            list.performScrollToNode(hasTestTag("report-year"))
            armed.set(true)
            node("report-year").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
            ui.waitUntil(12000){seen.get()}
            node("report-year").assertIsSelected().assertIsNotEnabled()
            ui.onNodeWithText("PDF").assertIsNotEnabled()
            ui.onNodeWithText("XLSX").assertIsNotEnabled()
            val b=snap("during")
            check(!a.sameAs(b))
            ui.runOnUiThread{session=scopeFor(second,"Atelier Bravo")}
            node("report-day").assertIsSelected()
            node("report-year").assertIsNotSelected()
            ui.onNodeWithText("Atelier Alpha").assertDoesNotExist()
            android.util.Log.i("NsDepth","PROOF year blocked, scope switched, initial day, previous view removed")
            gate.countDown()
            loaded()
            ui.waitUntil(18000){previous.get()>=8&&current.get()>=8}
            siteShown("Atelier Bravo")
            ui.onNodeWithText("Atelier Alpha").assertDoesNotExist()
            val c=snap("finish")
            check(!a.sameAs(c)&&!b.sameAs(c)&&!expired.get())
            list.performScrollToNode(hasTestTag("report-day"))
            node("report-day").assertIsSelected().assertIsEnabled()
            ui.onNodeWithText("PDF").assertIsEnabled()
            android.util.Log.i("NsDepth","PROOF queries old="+previous.get()+" new="+current.get()+" only second visible, exports ready")
        }finally{gate.countDown()}
    }
}
