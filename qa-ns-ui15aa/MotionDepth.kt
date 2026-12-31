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
    @Test fun liquid(){
        var recovering by mutableStateOf(false)
        var exits=0
        var returns=0
        show {
            androidx.activity.compose.BackHandler { exits++ }
            LoginScreen(false,null,lang,{_,_,_->error("no submission")},{ recovering=true },{},!night,{},
                recovering=recovering,onRecoveryBack={returns++;recovering=false})
        }
        val root=node("access-root")
        val tags=listOf("business-photo-backdrop","access-header","access-panel","access-language")
        fun bounds()=tags.map {node(it).getUnclippedBoundsInRoot()}
        fun back(){ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }}
        node("access-recover").performScrollTo().assertIsDisplayed()
        ui.waitForIdle()
        val b=bounds()
        val start=snap("start")
        val banner=node("access-header").captureToImage().asAndroidBitmap()
        ui.mainClock.autoAdvance=false
        try {
            node("access-recover").performSemanticsAction(SemanticsActions.OnClick)
            ui.mainClock.advanceTimeBy(112)
            check(recovering)
            node("access-wave").assertIsDisplayed()
            node("login-identifier").assertExists()
            val during=snap("during")
            check(b==bounds()&&!start.sameAs(during))
            check(banner.sameAs(node("access-header").captureToImage().asAndroidBitmap()))
            back()
            ui.mainClock.advanceTimeBy(416)
            android.util.Log.i("NsDepth","PROOF early exits="+exits+" callbacks="+returns+" recovery="+recovering)
            check(exits==0 && returns==1 && !recovering)
            node("access-wave").assertDoesNotExist()
            node("login-submit").assertExists()
            check(b==bounds())
            val end=snap("finish")
            check(!end.sameAs(during))
            node("access-recover").performSemanticsAction(SemanticsActions.OnClick)
            ui.mainClock.advanceTimeBy(448)
            node("recovery-back-to-login").assertIsDisplayed()
            back()
            ui.mainClock.advanceTimeBy(96)
            node("access-wave").assertIsDisplayed()
            back()
            ui.mainClock.advanceTimeBy(448)
            check(exits==1 && returns==2 && !recovering)
            check(b==bounds())
            node("login-submit").assertExists()
            check(banner.sameAs(node("access-header").captureToImage().asAndroidBitmap()))
            android.util.Log.i("NsDepth","PROOF reverse, fixed header, no double callback, root back")
        } finally {ui.mainClock.autoAdvance=true}
    }
    @Test fun pick(){
        val account=AuthAccount(who,"Atelier","hair_stylist",org,"Salon","multi_site_network",lang,listOf(site),listOf(AuthSite(site,"A","Atelier A","","")),"coiffure")
        val store=Room.inMemoryDatabaseBuilder(ui.activity,NsServicesDatabase::class.java).build()
        db=store
        val repo=NaxaServicesLocalRepository(store,LocalQueueOwner(org,who,dev))
        show { ServicesCatalogContent(Modifier.windowInsetsPadding(WindowInsets.safeDrawing),repo,AuthSession("","",3600,false,account,dev)) }
        node("catalogue-list").performScrollToNode(hasTestTag("catalogue-name"))
        val all=ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected),true)
        val first=all[0]
        val other=all[1]
        other.performScrollTo().assertIsDisplayed().assertIsNotSelected()
        first.assertIsSelected()
        val base=(0..2).map{all[it].getUnclippedBoundsInRoot()}
        val a=snap("start")
        ui.mainClock.autoAdvance=false
        try{
            other.performSemanticsAction(SemanticsActions.OnClick)
            ui.mainClock.advanceTimeBy(80)
            other.assertIsSelected()
            first.assertIsNotSelected()
            val b=snap("during")
            first.performSemanticsAction(SemanticsActions.OnClick)
            ui.mainClock.advanceTimeBy(400)
            first.assertIsSelected()
            other.assertIsNotSelected()
            val c=snap("finish")
            check(base==(0..2).map{all[it].getUnclippedBoundsInRoot()})
            check(!a.sameAs(b)&&!b.sameAs(c))
            check(runBlocking{repo.dao.observeServices(org,site).first()}.isEmpty())
            android.util.Log.i("NsDepth","PROOF selection reversed, stable bounds, no write")
        }finally{ui.mainClock.autoAdvance=true}
    }
}