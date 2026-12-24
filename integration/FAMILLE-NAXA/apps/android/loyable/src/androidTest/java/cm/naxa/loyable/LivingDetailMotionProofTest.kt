package cm.naxa.loyable

import android.animation.ValueAnimator
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LivingDetailMotionProofTest {
    @get:Rule val compose = createComposeRule()

    @Test fun detailActionsAreSingleSeparatedAndReachableInSystemMotionMode() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val reduced = InstrumentationRegistry.getArguments().getString("loyable_reduce") == "true"
        compose.runOnIdle { assertEquals(!reduced, ValueAnimator.areAnimatorsEnabled()) }
        val calls = mutableIntStateOf(0)
        compose.setContent {
            MaterialTheme {
                Column(Modifier.testTag("detail-motion-root")) {
                    LivingDetailReveal {
                        Button({ calls.intValue++ }, Modifier.testTag("detail-motion-first")) { Text("Voir le dossier") }
                        Button({}, Modifier.testTag("detail-motion-second")) { Text("Ouvrir la quittance") }
                    }
                    Text("Ouvertures : ${calls.intValue}")
                }
            }
        }
        compose.onAllNodesWithTag("detail-motion-first").assertCountEquals(1)
        compose.onAllNodesWithTag("detail-motion-second").assertCountEquals(1)
        val first = compose.onNodeWithTag("detail-motion-first").assertIsDisplayed()
        val second = compose.onNodeWithTag("detail-motion-second").assertIsDisplayed()
        assertTrue("Sibling actions overlap", first.fetchSemanticsNode().boundsInRoot.bottom <= second.fetchSemanticsNode().boundsInRoot.top)
        first.performClick()
        compose.onNodeWithText("Ouvertures : 1").assertIsDisplayed()
        val bitmap = compose.onNodeWithTag("detail-motion-root").captureToImage().asAndroidBitmap()
        val image = File(instrumentation.targetContext.filesDir, "loyable-detail-motion.png")
        image.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
    }
}
