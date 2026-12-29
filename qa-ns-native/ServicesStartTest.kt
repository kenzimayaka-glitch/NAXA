package cm.naxa.naxaservices

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.*
import org.junit.runner.RunWith
import java.io.File
import java.util.Locale

private fun note(v:String){android.util.Log.i("NsStart",v)}

@RunWith(AndroidJUnit4::class)
class ActualStart {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    @Test fun immediateAndWarm(){
        check(BuildConfig.AUTH_FUNCTION_URL.isBlank())
        ui.onNodeWithTag("login-identifier").assertIsDisplayed()
        check(ui.activity.coldEntrance)
        check(ui.activity.launchTicket?.active==false)
        ui.onNodeWithTag("start01-family").assertDoesNotExist()
        note("destination ready, overlay absent")
        val activity=ui.activityRule.scenario
        activity.moveToState(Lifecycle.State.CREATED)
        activity.moveToState(Lifecycle.State.RESUMED)
        ui.onNodeWithTag("login-identifier").assertIsDisplayed()
        ui.onNodeWithTag("start01-family").assertDoesNotExist()
        note("resumed no overlay")
        activity.recreate()
        check(!ui.activity.coldEntrance && ui.activity.launchTicket==null)
        ui.onNodeWithTag("login-identifier").assertIsDisplayed()
        ui.onNodeWithTag("start01-family").assertDoesNotExist()
        check(StartTicket.claim(false)==null)
        note("recreated and successive claim suppressed")
    }
}

@RunWith(AndroidJUnit4::class)
class DemoStart {
    @get:Rule val ui=createAndroidComposeRule<ComponentActivity>()
    private val ctx get()=InstrumentationRegistry.getInstrumentation().targetContext
    private val mode get()=InstrumentationRegistry.getArguments().getString("mode")!!
    private val locale get()=mode.substringBefore('-')
    private val night get()=mode.endsWith("night")
    private fun orbit()=ui.onNodeWithTag("start01-family")
    private fun frame(which:String):Bitmap {
        check(ui.activity.javaClass==ComponentActivity::class.java)
        check(ui.activity.window.attributes.flags and android.view.WindowManager.LayoutParams.FLAG_SECURE==0)
        val b=ui.onRoot().captureToImage().asAndroidBitmap()
        val file=File(ctx.filesDir,"$mode-$which.png")
        file.outputStream().use {check(b.compress(Bitmap.CompressFormat.PNG,100,it))}
        note("demo $mode $which clock="+ui.mainClock.currentTime)
        return b
    }
    private fun content(ticket:StartTicket) {
        val config=android.content.res.Configuration(ctx.resources.configuration).apply{setLocale(Locale.forLanguageTag(this@DemoStart.locale))}
        val lc=workspaceContext(ui.activity,config)
        ui.runOnUiThread { ui.activity.lifecycle.addObserver(ticket) }
        ui.mainClock.autoAdvance=false
        ui.setContent {
            CompositionLocalProvider(LocalServicesStart provides ticket,LocalConfiguration provides config, LocalContext provides lc,
                LocalLayoutDirection provides (if(locale=="ar")LayoutDirection.Rtl else LayoutDirection.Ltr)){
                NaxaServicesTheme(light=!night){
                    LoginScreen(false,null,locale,{_,_,_->error("no login")},{},{},!night,{})
                }
            }
        }
        ui.mainClock.advanceTimeBy(48)
    }
    @Test fun frames(){
        val t=StartTicket()
        t.prepare(ctx)
        val reduced=mode.endsWith("reduced")
        check((t.peek()==null)==reduced)
        content(t)
        try{
            ui.onNodeWithTag("login-identifier").assertIsDisplayed()
            if(reduced){
                orbit().assertDoesNotExist()
                note("reduced immediate")
                return
            }
            orbit().assertIsDisplayed()
            val anchor=checkNotNull(t.landing)
            check(anchor.width>0 && anchor.height>0)
            note("anchor="+anchor.toString())
            val a=frame("00-parent")
            ui.mainClock.advanceTimeBy(496)
            val b=frame("01-family")
            check(!a.sameAs(b))
            ui.mainClock.advanceTimeBy(288)
            frame("02-rise")
            ui.mainClock.advanceTimeBy(192)
            frame("03-focus")
            ui.mainClock.advanceTimeBy(224)
            frame("04-land")
            check(t.active)
            ui.mainClock.advanceTimeBy(208)
            frame("04b-anchor")
            ui.mainClock.advanceTimeBy(96)
            ui.mainClock.advanceTimeByFrame()
            ui.mainClock.advanceTimeByFrame()
            orbit().assertDoesNotExist()
            check(!t.active && t.peek()==null)
            frame("05-live")
            check(anchor==t.landing)
            note("bounded 1500ms, stable anchor")
        } finally {ui.mainClock.autoAdvance=true}
    }
    @Test fun interrupted(){
        val ticket=StartTicket()
        ticket.prepare(ctx)
        content(ticket)
        try{
            orbit().assertIsDisplayed()
            ui.runOnUiThread {ticket.onPause(ui.activity)}
            ui.mainClock.advanceTimeBy(48)
            orbit().assertDoesNotExist()
            ui.onNodeWithTag("login-identifier").assertIsDisplayed()
            check(ticket.peek()==null)
            note("interrupt before deadline")
        } finally {ui.mainClock.autoAdvance=true}
    }
}
