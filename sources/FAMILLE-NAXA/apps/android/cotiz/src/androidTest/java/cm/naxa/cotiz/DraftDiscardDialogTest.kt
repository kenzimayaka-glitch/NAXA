package cm.naxa.cotiz

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DraftDiscardDialogTest {
    @get:Rule val compose=createAndroidComposeRule<ComponentActivity>()

    @Test fun keepNeverDiscards() {
        var kept=0
        var discarded=0
        compose.setContent { MaterialTheme { DraftDiscardDialog(false,{kept++},{discarded++}) } }
        compose.onNodeWithText("Abandonner ce brouillon ?").assertIsDisplayed()
        compose.onNodeWithTag("draft-discard-keep").performClick()
        compose.runOnIdle { assertEquals(1,kept); assertEquals(0,discarded) }
    }

    @Test fun explicitEnglishConfirmationDiscards() {
        var kept=0
        var discarded=0
        compose.setContent { MaterialTheme { DraftDiscardDialog(true,{kept++},{discarded++}) } }
        compose.onNodeWithText("Discard this draft?").assertIsDisplayed()
        compose.onNodeWithTag("draft-discard-confirm").performClick()
        compose.runOnIdle { assertEquals(0,kept); assertEquals(1,discarded) }
    }
    @Test fun localQueueResultIsAPoliteAnnouncement() {
        compose.setContent { MaterialTheme { DraftQueueNotice("Brouillon local abandonné.") } }
        compose.onNodeWithTag("cotiz-draft-status")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }
}
