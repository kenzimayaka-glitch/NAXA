package cm.naxa.bootik

import android.app.UiAutomation
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.concurrent.atomic.AtomicBoolean
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BootikPredictiveBackInstrumentedTest {
 @get:Rule val screen=createAndroidComposeRule<MainActivity>()

 @Test fun heldSystemGesturePreviewsCancelsAndPopsExactlyOnce() = exerciseSystemGesture("catalog", "purchases")

 @Test fun heldSystemGestureOnFinanceReturnsToCashExactlyOnce() = exerciseSystemGesture("cash", "finance", "manager")

 private fun exerciseSystemGesture(previousRoute: String, currentRoute: String, role: String = "promoteur"){
  val instrumentation=InstrumentationRegistry.getInstrumentation()
  org.junit.Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("bootikPredictiveGesture")=="true")
  val automation=instrumentation.uiAutomation
  val activity=screen.activity
  val history=BootikHistory(role,null)
  val expectedBase=if(previousRoute in history.tabs) listOf(previousRoute) else listOf("overview",previousRoute)
  val expectedOpen=expectedBase+currentRoute
  assertTrue("Fixture top route must be secondary in this role",currentRoute !in history.tabs)
  val visits=mutableListOf<String>()
  val incoming=AtomicBoolean(false)
  screen.runOnUiThread{
   activity.setContent{
    BootikTheme{
     val route=history.stack.last()
     val last=remember { arrayOf("") }
     SideEffect{ if(route!=last[0]) { visits.add(route); last[0]=route } }
     BootikStage(history,Modifier.fillMaxSize()){ id->
      if(id==previousRoute) DisposableEffect(Unit){
       incoming.set(true)
       onDispose{ incoming.set(false) }
      }
      val palette=when(id){previousRoute->Color(0xFF142747);currentRoute->Color(0xFFF6EDDF);else->Color.White}
      Box(Modifier.fillMaxSize().background(palette).testTag("bootik-gesture-fixture-"+id),contentAlignment=Alignment.Center){
       Column{
        Text(id,color=if(id==previousRoute) Color.White else Color.Black)
        if(id=="overview") Button(onClick={history.select(previousRoute)},modifier=Modifier.testTag("bootik-fixture-open-catalog")){Text(previousRoute)}
        if(id==previousRoute) Button(onClick={history.select(currentRoute)},modifier=Modifier.testTag("bootik-fixture-open-purchases")){Text(currentRoute)}
       }
      }
     }
    }
   }
  }
  screen.onNodeWithTag("bootik-fixture-open-catalog").assertIsDisplayed().performClick()
  screen.onNodeWithTag("bootik-fixture-open-purchases").assertIsDisplayed().performClick()
  screen.onNodeWithTag("bootik-gesture-fixture-"+currentRoute).assertIsDisplayed()
  screen.waitForIdle()
  assertEquals(expectedOpen,screen.runOnIdle{history.stack})
  val baseline=waitForPaintedTopRoute(automation)
  val gesture=EdgeGesture(automation,baseline.width,baseline.height)
  val before=screen.runOnIdle{visits.toList()}
  try {
   save("baseline",baseline)
   gesture.drag()
   var stable=false
   try {
    var previous:Bitmap?=null
    var previousDifference=0
    try {
     for(attempt in 1..8){
      SystemClock.sleep(170)
      screen.mainClock.advanceTimeByFrame()
      screen.mainClock.advanceTimeByFrame()
      instrumentation.waitForIdleSync()
      assertEquals("A held gesture must not pop",expectedOpen,history.stack)
      val frame=requireNotNull(automation.takeScreenshot())
      val diff=changed(baseline,frame)
      println("BOOTIK_BACK_FRAME="+attempt+" central="+diff+" incoming="+incoming.get())
      val prior=previous
      if(incoming.get()&&prior!=null&&previousDifference>=6&&diff>=6&&changed(prior,frame)<6){
       save("held-first",prior)
       save("held",frame)
       frame.recycle()
       stable=true
       break
      }
      previous?.recycle()
      previous=frame
      previousDifference=diff
     }
     if(!stable) previous?.let{save("held-diagnostic",it)}
    } finally { previous?.recycle() }
   } finally { gesture.cancel() }
   screen.waitForIdle()
   assertEquals(expectedOpen,screen.runOnIdle{history.stack})
   assertEquals(before,screen.runOnIdle{visits.toList()})
   gesture.drag()
   gesture.commit()
   // The framework dispatches the back callback after the system animation.
   screen.waitUntil(5_000) { screen.runOnIdle { history.stack == expectedBase } }
   screen.waitForIdle()
   assertEquals(expectedBase,screen.runOnIdle{history.stack})
   assertEquals(before+previousRoute,screen.runOnIdle{visits.toList()})
   screen.onNodeWithTag("bootik-gesture-fixture-"+previousRoute).assertIsDisplayed()
   requireNotNull(automation.takeScreenshot()).let { returned ->
    try { save("returned", returned) } finally { returned.recycle() }
   }
   assertTrue("Expected previous destination and two visible stable frames before lift",stable)
   activity.openFileOutput("bootik-predictive-proof.txt",0).bufferedWriter().use {
    it.write("bootik_os_predictive_preview_cancel_commit_verified\n")
   }
  } finally { baseline.recycle() }
 }

 private fun waitForPaintedTopRoute(automation:UiAutomation):Bitmap{
  for(attempt in 1..20){
   InstrumentationRegistry.getInstrumentation().waitForIdleSync()
   val frame=requireNotNull(automation.takeScreenshot())
   val p=frame.getPixel(frame.width/4,frame.height/2)
   if(listOf(0 to 0xDF,8 to 0xED,16 to 0xF6).all{(shift,expected)->kotlin.math.abs(((p shr shift) and 255)-expected)<=4}){
    return frame
   }
   if(attempt==20)save("baseline-diagnostic",frame)
   frame.recycle()
   SystemClock.sleep(150)
  }
  error("Top route semantics were present but the real Android window did not paint the expected fixture")
 }

 private fun save(name:String,bitmap:Bitmap){
  screen.activity.openFileOutput("bootik-back-"+name+".png",0).use{
   assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,it))
  }
 }

 private fun changed(a:Bitmap,b:Bitmap):Int = (3..21).sumOf{row->
  (4..18).count{col->
   val p=a.getPixel(col*a.width/24,row*a.height/24)
   val q=b.getPixel(col*b.width/24,row*b.height/24)
   listOf(0,8,16).any{shift->kotlin.math.abs(((p shr shift) and 255)-((q shr shift) and 255))>16}
  }
 }

 private class EdgeGesture(val auto:UiAutomation,val width:Int,val height:Int){
  private var down=0L
  private var x=1f
  fun drag(){
   down=SystemClock.uptimeMillis()
   x=1f
   send(MotionEvent.ACTION_DOWN)
   for(step in 1..16){SystemClock.sleep(18);x=1f+(width*.48f-1f)*step/16f;send(MotionEvent.ACTION_MOVE)}
  }
  fun cancel(){
   // Return the finger to the edge before releasing, like a cancelled user swipe.
   val held=x
   for(step in 1..16){SystemClock.sleep(20);x=held+(1f-held)*step/16f;send(MotionEvent.ACTION_MOVE)}
   SystemClock.sleep(120)
   send(MotionEvent.ACTION_UP)
   SystemClock.sleep(650)
  }
  fun commit()=send(MotionEvent.ACTION_UP)
  private fun send(action:Int){
   val event=MotionEvent.obtain(down,SystemClock.uptimeMillis(),action,x,height*.54f,0)
   try{
    event.source=InputDevice.SOURCE_TOUCHSCREEN
    assertTrue(auto.injectInputEvent(event,true))
   } finally { event.recycle() }
  }
 }
}
