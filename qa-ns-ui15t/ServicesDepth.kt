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
    @Test fun rail(){
        val tabs=listOf(AppRoute.DASHBOARD,AppRoute.AGENDA,AppRoute.CUSTOMERS,AppRoute.SERVICES,AppRoute.MENU)
        var active by mutableStateOf(tabs[0])
        show {
            Box(Modifier.fillMaxWidth().wrapContentHeight().testTag("pilot-bar")){
                WorkspaceBar(tabs,active,lang=="en"){active=it}
            }
        }
        val keys=tabs.map{ if(it==AppRoute.MENU)"ns-nav-menu" else "ns-nav-"+it.name}
        fun bounds()=keys.map{node(it).assertIsDisplayed().getUnclippedBoundsInRoot()}
        ui.waitForIdle()
        val base=bounds()
        if(lang=="ff-CM") {
            val ff=listOf("Jaɓɓorgo","Tummbere","Soottotooɓe","Doggol","Dosol")
            keys.forEachIndexed { i,k->node(k).assertContentDescriptionContains(ff[i]) }
        }
        check(base.all{it.right-it.left>=48.dp && it.bottom-it.top>=48.dp})
        check(base.zipWithNext().all{(a,b)->if(lang=="ar")a.left>=b.right else a.right<=b.left})
        fun choose(i:Int)=node(keys[i]).performSemanticsAction(SemanticsActions.OnClick)
        val a=snap("start",true)
        ui.mainClock.autoAdvance=false
        try {
            choose(1)
            ui.mainClock.advanceTimeBy(96)
            val b=snap("during",true)
            check(bounds()==base)
            choose(3)
            ui.mainClock.advanceTimeBy(416)
            check(bounds()==base)
            node(keys[3]).assertIsSelected()
            node(keys[1]).assertIsNotSelected()
            val c=snap("finish",true)
            check(!a.sameAs(b)&&!b.sameAs(c)&&!a.sameAs(c))
            android.util.Log.i("NsDepth","PASS fixed-five-positions interrupted frames")
        }finally{ui.mainClock.autoAdvance=true}
    }
    @Test fun sheet(){
        val account=AuthAccount(who,"Atelier","hair_stylist",org,"Salon","multi_site_network",lang,listOf(site),listOf(AuthSite(site,"A","Atelier A","","")),"coiffure")
        val session=AuthSession("","",3600,false,account,dev)
        val store=Room.inMemoryDatabaseBuilder(ui.activity,NsServicesDatabase::class.java).build()
        db=store
        val repo=NaxaServicesLocalRepository(store,LocalQueueOwner(org,who,dev))
        show { ServicesCatalogContent(Modifier.windowInsetsPadding(WindowInsets.safeDrawing),repo,session) }
        fun put(k:String,v:String){node("catalogue-"+k).performSemanticsAction(SemanticsActions.SetText){it(androidx.compose.ui.text.AnnotatedString(v))}}
        val list=node("catalogue-list")
        list.performScrollToNode(hasTestTag("catalogue-name"))
        node("catalogue-name").performScrollTo().assertIsDisplayed()
        val expected=when(lang){"ar"->"اسم الخدمة أو المنتج";"en"->"Service or product name";"ff-CM"->"Innde golle / jawdi";else->"Nom de la prestation ou du produit"}
        ui.onNodeWithText(expected,useUnmergedTree=true).assertIsDisplayed()
        snap("start")
        put("name","A17")
        put("price","500")
        put("duration","0")
        node("catalogue-submit").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        node("catalogue-error").performScrollTo().assertIsDisplayed()
        snap("during")
        put("duration","60")
        node("catalogue-error").assertDoesNotExist()
        node("catalogue-drop").performScrollTo().assertIsDisplayed()
        snap("finish")
        node("catalogue-drop").performSemanticsAction(SemanticsActions.OnClick)
        node("catalogue-submit").assertIsNotEnabled()
        check(runBlocking{repo.dao.observeServices(org,site).first()}.isEmpty())
        android.util.Log.i("NsDepth","PASS catalogue-no-write")
    }
}