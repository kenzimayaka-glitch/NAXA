package cm.naxa.app

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
                NaxaTheme {
                    Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
                        NativeReleaseSettingsButton()
                    }
                }
            } }
            requireNotNull(device.wait(Until.findObject(By.text("Mises à jour de l’application")),10000)).click()
            // Compose may expose the description on a virtual child of a merging
            // toggle. Require the name on the control or within its own subtree.
            val label = "Notifications de version"
            requireNotNull(device.wait(Until.findObject(By.text(label)), 10000)) { "Dialog label missing" }
            device.waitForIdle()
            val controls = device.findObjects(By.checkable(true).clickable(true))
            val toggle = requireNotNull(controls.singleOrNull { control ->
                control.contentDescription == label || control.hasObject(By.desc(label))
            }) {
                "Expected one named, clickable toggle. Controls=" + controls.map {
                    listOf(it.className, it.contentDescription, it.visibleBounds,
                        it.hasObject(By.text(label)), it.hasObject(By.desc(label)))
                } + " descriptions=" + device.findObjects(By.desc(label)).map {
                    listOf(it.className, it.isCheckable, it.isClickable, it.visibleBounds)
                }
            }
            assertTrue("Toggle must be enabled", toggle.isEnabled)
            val bounds=toggle.visibleBounds
            val density=instrumentation.targetContext.resources.displayMetrics.density
            assertTrue("Toggle must expose 48dp touch bounds: $bounds", bounds.width() >= (48*density).toInt()-1 && bounds.height() >= (48*density).toInt()-1)
            // No change to consent or external subscriber registration during qualification.
            requireNotNull(device.wait(Until.findObject(By.text("Fermer")),10000)).click()
        }
    }
}
