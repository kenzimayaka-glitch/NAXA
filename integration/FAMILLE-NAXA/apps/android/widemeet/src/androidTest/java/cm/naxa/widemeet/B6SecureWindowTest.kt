package cm.naxa.widemeet
import android.view.WindowManager
import android.graphics.Color
import android.widget.FrameLayout
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class B6SecureWindowTest {
    @Test fun secureFlagIsPresentBeforeAndAfterRecreation() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertTrue(activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
            }
            scenario.recreate()
            scenario.onActivity { activity ->
                assertTrue(activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
            }
        }
    }
    @Test fun secureWindowHidesKnownPixelsFromSystemCapture() {
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        // Wake the emulator before measuring compositor output.
        for (cmd in listOf("input keyevent KEYCODE_WAKEUP", "wm dismiss-keyguard")) {
            android.os.ParcelFileDescriptor.AutoCloseInputStream(
                instrumentation.uiAutomation.executeShellCommand(cmd)
            ).use { it.readBytes() }
        }
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val presented = java.util.concurrent.CountDownLatch(1)
            // Only this synthetic test screen is deliberately made non-secure as a positive control.
            scenario.onActivity { activity ->
                val marker = FrameLayout(activity).apply {
                    setBackgroundColor(Color.MAGENTA)
                    keepScreenOn = true
                }
                activity.setContentView(marker)
                marker.post {
                    marker.viewTreeObserver.registerFrameCommitCallback { presented.countDown() }
                    marker.invalidate()
                }
            }
            fun matchingPixels(): Int {
                val bitmap=instrumentation.uiAutomation.takeScreenshot() ?: error("System screenshot unavailable")
                try {
                    // A grid across the interior is resilient to transient status/navigation overlays.
                    var hits=0
                    for(x in 2..8) for(y in 2..8) {
                        val pixel=bitmap.getPixel(bitmap.width*x/10,bitmap.height*y/10)
                        if(Color.red(pixel)>200 && Color.blue(pixel)>200 && Color.green(pixel)<60) hits++
                    }
                    return hits
                }
                finally { bitmap.recycle() }
            }
            try {
                assertTrue("Synthetic frame was not committed", presented.await(15, java.util.concurrent.TimeUnit.SECONDS))
                val end = android.os.SystemClock.elapsedRealtime() + 15_000L
                val automation = instrumentation.uiAutomation
                while (automation.rootInActiveWindow?.packageName != instrumentation.targetContext.packageName &&
                       android.os.SystemClock.elapsedRealtime() < end) Thread.sleep(120)
                assertTrue("Wrong active window: " + automation.rootInActiveWindow?.packageName,
                    automation.rootInActiveWindow?.packageName == instrumentation.targetContext.packageName)
                scenario.onActivity {
                    it.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    it.window.decorView.invalidate()
                }
                instrumentation.waitForIdleSync()
                var control=false
                repeat(60) { if(!control){Thread.sleep(200);control=matchingPixels()>=3} }
                assertTrue("Synthetic capture positive control must be visible",control)
            } finally { scenario.onActivity { it.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE); it.window.decorView.invalidate() } }
            instrumentation.waitForIdleSync();Thread.sleep(1000)
            repeat(5) {
                assertTrue("Secure content must not be visible to system screenshot",matchingPixels()==0)
                Thread.sleep(150)
            }
        }
    }
}
