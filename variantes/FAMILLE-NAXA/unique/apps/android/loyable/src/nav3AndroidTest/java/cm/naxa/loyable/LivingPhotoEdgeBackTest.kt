package cm.naxa.loyable

import android.app.UiAutomation
import android.graphics.Bitmap
import android.os.SystemClock
import android.os.ParcelFileDescriptor
import android.view.InputDevice
import android.view.MotionEvent
import android.window.BackEvent
import android.window.OnBackAnimationCallback
import android.window.OnBackInvokedDispatcher
import androidx.activity.ComponentActivity
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LivingPhotoEdgeBackTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test fun cancelledSystemEdgeGestureKeepsNativeDetailAndCommitReturnsToPhotoContext() {
        val synthetic = Bitmap.createBitmap(36, 24, Bitmap.Config.ARGB_8888).apply { eraseColor(0xff28795b.toInt()) }
        val photo = synthetic.asImageBitmap()
        compose.setContent {
            MaterialTheme {
                Column {
                    Text("Contexte conservé")
                    LivingPhotoNavigator(photo, "qa-fixture-photo", "Photo synthétique", "fr", true)
                }
            }
        }
        val preview = compose.onNodeWithTag("living-photo-qa-fixture-photo")
        val detail = compose.onNodeWithTag("living-photo-detail")
        val window = compose.onNodeWithTag("living-photo-window", useUnmergedTree = true)
        preview.assertIsDisplayed()
        val automation = instrumentation.uiAutomation
        compose.waitUntil(5_000) { automation.rootInActiveWindow?.packageName?.toString() == "cm.naxa.loyable" }
        val image = requireNotNull(automation.takeScreenshot())
        val gesture = EdgeGesture(automation, image.width, image.height)
        val output = instrumentation.targetContext.filesDir
        val controlProgress = AtomicReference(0f)
        val controlCommitted = AtomicBoolean(false)
        val activityDispatcher = compose.activity.onBackInvokedDispatcher
        val control = object : OnBackAnimationCallback {
            override fun onBackProgressed(backEvent: BackEvent) { controlProgress.set(backEvent.progress) }
            override fun onBackInvoked() { controlCommitted.set(true) }
        }
        compose.runOnIdle {
            activityDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, control)
        }
        try {
            gesture.dragFromLeft()
            val observed = try {
                compose.waitUntil(1_500) { controlProgress.get() > .05f }
                controlProgress.get()
            } finally {
                gesture.commit()
            }
            compose.waitUntil(2_000) { controlCommitted.get() }
            android.util.Log.i("LoyablePhotoQA", "activity control progress=$observed committed=${controlCommitted.get()}")
        } finally {
            android.util.Log.i("LoyablePhotoQA", "activity control exit progress=${controlProgress.get()} committed=${controlCommitted.get()}")
            compose.runOnIdle { activityDispatcher.unregisterOnBackInvokedCallback(control) }
            windowDump(automation, File(output, "loyable-photo-window-control.txt"))
        }
        preview.assertIsDisplayed().performClick()
        detail.assertIsDisplayed()
        compose.waitUntil(5_000) { automation.rootInActiveWindow?.packageName?.toString() == "cm.naxa.loyable" }
        image.recycle()
        persist(requireNotNull(automation.takeScreenshot()), File(output, "loyable-photo-detail.png"))
        windowDump(automation, File(output, "loyable-photo-window-before.txt"))
        gesture.dragFromLeft()
        val held = try {
            repeat(2) { compose.mainClock.advanceTimeByFrame() }
            instrumentation.waitForIdleSync()
            val progress = window.fetchSemanticsNode().config.getOrNull(LivingPhotoBackProgress) ?: 0f
            persist(requireNotNull(automation.takeScreenshot()), File(output, "loyable-photo-held.png"))
            windowDump(automation, File(output, "loyable-photo-window-held.txt"))
            progress
        } finally {
            gesture.cancel()
        }
        compose.waitForIdle()
        detail.assertIsDisplayed()
        val afterCancel = window.fetchSemanticsNode().config.getOrNull(LivingPhotoBackProgress) ?: -1f
        assertTrue("Cancelled Back did not restore the photo window", afterCancel == 0f)
        android.util.Log.i("LoyablePhotoQA", "held=$held cancelled=$afterCancel")
        gesture.dragFromLeft()
        gesture.commit()
        compose.waitUntil(5_000) { compose.onAllNodes(androidx.compose.ui.test.hasTestTag("living-photo-detail")).fetchSemanticsNodes().isEmpty() }
        detail.assertDoesNotExist()
        preview.assertIsDisplayed()
        compose.onNodeWithText("Contexte conservé").assertIsDisplayed()
        persist(requireNotNull(automation.takeScreenshot()), File(output, "loyable-photo-return.png"))
        assertTrue("Android did not deliver progress to the photo window ($held)", held > .05f)
    }

    private fun windowDump(automation: UiAutomation, target: File) {
        val descriptor = automation.executeShellCommand("dumpsys -t 3 window")
        ParcelFileDescriptor.AutoCloseInputStream(descriptor).bufferedReader().use { reader ->
            target.writeText(reader.lineSequence().filter {
                it.contains("Focus", ignoreCase = true) || it.contains("Back", ignoreCase = true) ||
                    it.contains("cm.naxa.loyable", ignoreCase = true)
            }.take(160).joinToString("\n"))
        }
    }

    private fun persist(bitmap: Bitmap, destination: File) {
        try { destination.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) } }
        finally { bitmap.recycle() }
    }

    private class EdgeGesture(val automation: UiAutomation, width: Int, height: Int) {
        private val start = 1f
        private val finish = width * .48f
        private val y = height * .54f
        private var down = 0L
        private var x = start
        fun dragFromLeft() {
            check(down == 0L)
            down = SystemClock.uptimeMillis()
            x = start
            send(MotionEvent.ACTION_DOWN)
            for (step in 1..16) {
                SystemClock.sleep(18)
                x = start + (finish - start) * step / 16f
                send(MotionEvent.ACTION_MOVE)
            }
        }
        fun cancel() { send(MotionEvent.ACTION_CANCEL); down = 0L }
        fun commit() { send(MotionEvent.ACTION_UP); down = 0L }
        private fun send(action: Int) {
            val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x, y, 0)
            try {
                event.source = InputDevice.SOURCE_TOUCHSCREEN
                assertTrue("Android rejected input event $action", automation.injectInputEvent(event, true))
            } finally { event.recycle() }
        }
    }
}
