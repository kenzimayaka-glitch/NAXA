package cm.naxa.campus237

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class Bulk4JourneyTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private fun capture() {
        rule.waitForIdle()
        val automation=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().uiAutomation
        val image=checkNotNull(automation.takeScreenshot())
        try {
            val streams=automation.executeShellCommandRw("dd of=/data/local/tmp/bulk4.png")
            android.os.ParcelFileDescriptor.AutoCloseInputStream(streams[0]).use { input ->
                android.os.ParcelFileDescriptor.AutoCloseOutputStream(streams[1]).use { output ->
                    check(image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,output))
                }
                check(input.read()==-1)
            }
        } finally { image.recycle() }
    }
    @Test fun journey() {
        val open = rule.onNodeWithTag("edu-lab-toggle")
        rule.onNodeWithTag("edu-demo-add").assertDoesNotExist()
        capture()
        open.performScrollTo().performClick()
        rule.onNodeWithTag("edu-demo-add").performScrollTo().assertIsDisplayed()
        rule.activityRule.scenario.recreate()
        rule.onNodeWithTag("edu-demo-add").assertExists()
        open.performScrollTo().performClick()
        rule.onNodeWithTag("edu-demo-add").assertDoesNotExist()
    }
}
