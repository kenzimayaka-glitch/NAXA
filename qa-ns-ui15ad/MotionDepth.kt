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
    @Test fun alias(){
        var exits=0
        var submitted=false
        show {
            androidx.activity.compose.BackHandler { exits++ }
            LoginScreen(false,null,lang,{_,_,_->submitted=true},{submitted=true},{},!night,{},
                activate={_,_,_,_->submitted=true})
        }
        fun write(tag:String,s:String){
            node(tag).performSemanticsAction(SemanticsActions.SetText){check(it(androidx.compose.ui.text.AnnotatedString(s)))}
        }
        fun verify(tag:String,s:String){
            check(node(tag).fetchSemanticsNode().config[SemanticsProperties.EditableText].text==s)
        }
        val key="NS-000000000000"
        write("login-identifier",key)
        val open=node("activation-open")
        open.performScrollTo().assertIsDisplayed()
        val a=snap("start")
        val header=node("access-header").getUnclippedBoundsInRoot()
        ui.mainClock.autoAdvance=false
        try{
            open.performSemanticsAction(SemanticsActions.OnClick)
            ui.mainClock.advanceTimeBy(112)
            node("access-wave").assertIsDisplayed()
            val b=snap("during")
            check(!a.sameAs(b))
            ui.runOnUiThread{ui.activity.onBackPressedDispatcher.onBackPressed()}
            ui.mainClock.advanceTimeBy(448)
            check(exits==0)
            node("login-submit").assertExists()
            verify("login-identifier",key)
            check(header==node("access-header").getUnclippedBoundsInRoot())
            android.util.Log.i("NsDepth","PROOF activation interrupted, identifier retained")
        }finally{ui.mainClock.autoAdvance=true}
        open.performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        ui.waitForIdle()
        val n=node("personal-login")
        n.performScrollTo().assertIsDisplayed()
        write("personal-login","atelier.pro")
        verify("personal-login","atelier.pro")
        val view=ui.activity.window.decorView
        val frames=java.util.concurrent.CountDownLatch(1)
        val heights=mutableListOf<Int>()
        val watch=object:Runnable{
            override fun run(){
                val height=view.rootWindowInsets?.getInsets(android.view.WindowInsets.Type.ime())?.bottom ?: -1
                if(heights.lastOrNull()!=height)heights.add(height)
                if(height>0 && now==height && view.height==previous)stable++ else stable=0
                now=height
                previous=view.height
                if(stable>=6)frames.countDown() else if(view.isAttachedToWindow)view.postOnAnimation(this)
            }
            var now=-1
            var previous=-1
            var stable=0
        }
        ui.runOnUiThread { view.postOnAnimation(watch) }
        n.performSemanticsAction(SemanticsActions.RequestFocus)
        n.assertIsFocused()
        write("personal-login","atelier.test")
        n.performScrollTo().assertIsDisplayed().assertIsFocused()
        verify("personal-login","atelier.test")
        verify("login-identifier",key)
        val done=frames.await(6,java.util.concurrent.TimeUnit.SECONDS)
        ui.runOnUiThread {
            view.removeCallbacks(watch)
            android.util.Log.i("NsDepth","PROOF IME first="+heights.firstOrNull()+" last="+heights.lastOrNull()+" distinct-steps="+heights.size+" stable="+done)
        }
        check(done)
        n.assertIsFocused().assertIsDisplayed()
        val c=snap("finish")
        check(!a.sameAs(c))
        val submit=node("activation-submit")
        val before=submit.getUnclippedBoundsInRoot()
        submit.performScrollTo()
        val after=submit.getUnclippedBoundsInRoot()
        android.util.Log.i("NsDepth","PROOF scroll button top="+before.top.value+" to="+after.top.value+" bottom="+after.bottom.value)
        submit.assertIsDisplayed().assertIsNotEnabled()
        node("activation-back").performScrollTo().assertIsDisplayed().performSemanticsAction(SemanticsActions.OnClick)
        ui.waitForIdle()
        node("login-submit").assertExists()
        verify("login-identifier",key)
        check(exits==0 && !submitted)
        android.util.Log.i("NsDepth","PROOF alias corrected in focus, code absent, disabled, returned without submission")
    }
}
