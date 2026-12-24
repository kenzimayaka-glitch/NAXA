package cm.naxa.kiosko

import android.os.ParcelFileDescriptor
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KioskoHostBackTest {
 @get:Rule val compose=createComposeRule()
 @Test fun committedSystemBackClosesChildBeforeBusinessAndSite(){
  val level=mutableStateOf(3)
  compose.setContent{
   KioskoHostSystemBack(false,level.value==3,level.value>0,level.value>=2,
    onCloseSupport={error("No support route")},onCloseBilling={level.value=2},
    onCloseBusiness={level.value=1},onCloseSite={level.value=0})
   Text("Fixture level ${level.value}")
  }
  compose.onNodeWithText("Fixture level 3").assertIsDisplayed()
  for(expected in 2 downTo 0){
   val automation=InstrumentationRegistry.getInstrumentation().uiAutomation
   ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand("input keyevent KEYCODE_BACK")).use{it.readBytes()}
   compose.waitForIdle()
   compose.onNodeWithText("Fixture level $expected").assertIsDisplayed()
  }
 }
}
