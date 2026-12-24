package cm.naxa.grillad

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GrilladTimelineAccessibilityTest {
 @get:Rule val compose=createComposeRule()

 @Test fun timelineAnnouncesCurrentPreviousAndFutureAndDoesNotInventRefusedStages(){
  val state=mutableStateOf("preparing")
  compose.setContent{MaterialTheme{GrilladConnectTimeline(state.value){it}}}
  compose.onNodeWithTag("grillad.connect.step.submitted").assert(
   SemanticsMatcher.expectValue(SemanticsProperties.StateDescription,"Étape franchie"))
  compose.onNodeWithTag("grillad.connect.step.preparing").assert(
   SemanticsMatcher.expectValue(SemanticsProperties.StateDescription,"Étape actuelle"))
  compose.onNodeWithTag("grillad.connect.step.handed").assert(
   SemanticsMatcher.expectValue(SemanticsProperties.StateDescription,"Étape à venir"))
  compose.runOnIdle{state.value="refused"}
  compose.onNodeWithText("Refusée").assertExists()
  compose.onNodeWithTag("grillad.connect.step.preparing").assertDoesNotExist()
 }
}
