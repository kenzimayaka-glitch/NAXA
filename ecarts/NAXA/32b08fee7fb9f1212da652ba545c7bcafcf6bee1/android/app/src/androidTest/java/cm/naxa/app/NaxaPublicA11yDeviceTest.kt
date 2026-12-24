package cm.naxa.app

import androidx.activity.compose.setContent
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NaxaPublicA11yDeviceTest {
    @Test fun releasePreferenceHasAccessibleNameAndTouchTarget() {
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        val device=UiDevice.getInstance(instrumentation)
        device.wakeUp()
        device.executeShellCommand("wm dismiss-keyguard")
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity -> activity.setContent {
                NaxaTheme { NativeReleaseSettingsButton() }
            } }
            requireNotNull(device.wait(Until.findObject(By.text("Mises à jour de l’application")),10000)).click()
            val toggle=requireNotNull(device.wait(Until.findObject(By.desc("Notifications de version").checkable(true)),10000))
            val bounds=toggle.visibleBounds
            val density=instrumentation.targetContext.resources.displayMetrics.density
            assertTrue("Toggle must expose 48dp touch bounds: $bounds", bounds.width() >= (48*density).toInt()-1 && bounds.height() >= (48*density).toInt()-1)
            // No change to consent or external subscriber registration during qualification.
            requireNotNull(device.wait(Until.findObject(By.text("Fermer")),10000)).click()
        }
    }
}
