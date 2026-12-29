package cm.naxa.naxaservices

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.asAndroidBitmap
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
    private val member=UUID.randomUUID().toString()
    private val a=UUID.randomUUID().toString()
    private val b=UUID.randomUUID().toString()
    private val sites=mutableStateOf(listOf(a,b))
    private val role=mutableStateOf("promoter")
    private lateinit var db:NsServicesDatabase
    private lateinit var repo:NaxaServicesLocalRepository
    private fun note(value:String) { android.util.Log.i("NsDepth",value) }
    @Before fun start(){
        db=Room.inMemoryDatabaseBuilder(ui.activity.applicationContext,NsServicesDatabase::class.java).allowMainThreadQueries().build()
        repo=NaxaServicesLocalRepository(db,LocalQueueOwner(org,member,"synthetic"))
    }
    @After fun close(){db.close()}
    private fun field(t:String)=ui.onNodeWithTag(t)
    private fun back()=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
    private fun fill(t:String,v:String){field(t).performScrollTo().performTextReplacement(v)}
    private fun shell(content:@Composable ()->Unit){
        check(BuildConfig.AUTH_FUNCTION_URL.isBlank())
        ui.setContent {NaxaServicesTheme(light=true) { Surface(Modifier.fillMaxSize()){ content() }}}
        ui.waitForIdle()
    }
    private fun ime():Boolean = ui.runOnUiThread {
        val v=ui.activity.window.decorView
        androidx.core.view.ViewCompat.getRootWindowInsets(v)?.isVisible(androidx.core.view.WindowInsetsCompat.Type.ime())==true
    }
    private fun backIfIme(){ if(ime()){back();ui.waitUntil(5000){!ime()}} }
    private fun fingerprint(tag:String):Int {
        val bitmap=field(tag).captureToImage().asAndroidBitmap()
        val data=IntArray(bitmap.width*bitmap.height)
        bitmap.getPixels(data,0,bitmap.width,0,0,bitmap.width,bitmap.height)
        return data.contentHashCode()
    }
    @Test fun motionAcrossThresholds(){
        val end=mutableStateOf(false)
        val noGoal=mutableStateOf(false)
        val rtl=android.os.Build.VERSION.SDK_INT>=35
        shell {
            CompositionLocalProvider(LocalLayoutDirection provides if(rtl)LayoutDirection.Rtl else LayoutDirection.Ltr) {
                Column(Modifier.fillMaxSize()){
                    Box(Modifier.testTag("goal")){TargetRing(if(end.value)130L else 15L,if(noGoal.value)0L else 100L)}
                    Box(Modifier.testTag("stage")){TicketProgress(if(end.value)"picked_up" else "received")}
                    Column(Modifier.testTag("cost")){SiteComparison(100,if(end.value)90L else 15L,true)}
                    Box(Modifier.testTag("counter")){CountValue(if(end.value)120 else 0)}
                }
            }
        }
        ui.onNodeWithText("15 / 100 FCFA").assertIsDisplayed()
        ui.mainClock.autoAdvance=false
        val tags=listOf("goal","stage","cost","counter")
        val values=tags.associateWith {mutableListOf(fingerprint(it))}
        ui.runOnIdle{end.value=true}
        for(t in listOf(32L,64L,64L,112L,128L,160L,96L)){
            ui.mainClock.advanceTimeBy(t)
            ui.onNodeWithContentDescription("120").assertExists()
            for(k in tags)values.getValue(k).add(fingerprint(k))
        }
        for((tag,samples) in values){
            note("TRACE "+tag+" "+samples.joinToString(","))
            check(samples.distinct().size>=3 && samples.last()==samples[samples.lastIndex-1]){tag}
        }
        ui.mainClock.autoAdvance=true
        ui.onNodeWithText("130 / 100 FCFA").assertIsDisplayed()
        check(goalFraction(130,100)==1f)
        ui.runOnIdle {noGoal.value=true}
        ui.onNodeWithText("130 / 100 FCFA").assertDoesNotExist()
        check(goalFraction(10,0)==null)
        note("PASS progress goal threshold ticket costs count")
    }
    @Test fun declaredSharesAndTruncatedMonth(){
        val phase=mutableIntStateOf(0)
        val ar=android.os.Build.VERSION.SDK_INT>=35
        val config=android.content.res.Configuration(ui.activity.resources.configuration).apply{
            setLocale(Locale.forLanguageTag(if(ar)"ar" else "en"));fontScale=if(ar)2f else 1f
        }
        val points=listOf(0L,0L,450L).mapIndexed{i,v->PerformancePoint("2026-12-0"+(i+1),v,0,0,null)}
        shell {
          CompositionLocalProvider(LocalConfiguration provides config,
            LocalLayoutDirection provides if(ar)LayoutDirection.Rtl else LayoutDirection.Ltr,
            LocalDensity provides androidx.compose.ui.unit.Density(LocalDensity.current.density,config.fontScale)) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())){
              when(phase.intValue){
                0->PaymentShares(listOf(200L,300L,500L),true)
                1->PaymentShares(listOf(0L,-5L,20L),true)
                else->DailySales(points,2,true)
              }
            }
          }
        }
        val labels=if(ar)listOf("نقدًا","دفعات الهاتف المصرّح بها","أخرى") else listOf("Cash","Mobile Money declared","Other")
        for(i in labels.indices){
            val node=ui.onNodeWithText(labels[i]+" · ",substring=true)
            node.performScrollTo().assertIsDisplayed().performClick().assertIsSelected()
            for(j in labels.indices)if(j!=i)ui.onNodeWithText(labels[j]+" · ",substring=true).assertIsNotSelected()
        }
        ui.onNodeWithText(labels.last()+" · ",substring=true).performClick().assertIsNotSelected()
        ui.runOnIdle {phase.intValue=1}
        ui.onNodeWithText(if(ar)"لا يمكن عرض التوزيع لهذه القيم" else "Distribution unavailable for these values").assertIsDisplayed()
        ui.runOnIdle {phase.intValue=2}
        ui.onNodeWithText(if(ar)"عرض التقويم" else "Show calendar").performScrollTo().performClick()
        val amounts=listOf(if(ar)"لا توجد بيانات" else "No data","0 FCFA","450 FCFA")
        for(i in points.indices){
            val label=chronologicalLabel(points[i].label,ar)+" · "+amounts[i]
            ui.onNodeWithContentDescription(label).performScrollTo().performClick().assertIsSelected()
            ui.onNodeWithText(label).performScrollTo().assertIsDisplayed()
        }
        note("PASS declared shares distinct unknown zero positive")
    }
    @Test fun reversibleStayWithoutLayoutJump() {
        shell {LoginScreen(false,null,"fr",{_,_,_->error("unexpected")},{},{},true,{})}
        val control=field("access-stay")
        control.performScrollTo().assertIsDisplayed().assertIsOff()
        val origin=control.fetchSemanticsNode().boundsInRoot
        val initial=fingerprint("access-stay")
        ui.mainClock.autoAdvance=false
        control.performClick()
        val trace=mutableListOf<Int>()
        repeat(8){
            ui.mainClock.advanceTimeBy(48)
            control.assertIsOn()
            check(control.fetchSemanticsNode().boundsInRoot==origin)
            trace.add(fingerprint("access-stay"))
        }
        note("TRACE stay "+trace.joinToString(","))
        check(trace.distinct().size>=3 && trace.last()==trace[6] && trace.last()!=initial)
        ui.mainClock.autoAdvance=true
        control.performClick().assertIsOff()
        check(control.fetchSemanticsNode().boundsInRoot==origin)
        note("PASS toggle stay reversible anchored")
    }
}
