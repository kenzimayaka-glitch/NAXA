package cm.naxa.grillad

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GrilladPageHostNavigationTest {
 @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

 @Test fun systemDispatcherCommitsOnlyOneHistoryEntryAndRendersPreviousRoute() {
  val policy = GrilladNavigationPolicy("owner")
  val history = mutableStateOf(listOf("Accueil", "Paramètres", "Sauvegarde"))
  var commits = 0
  compose.setContent {
   MaterialTheme {
    GrilladPageHost(history.value, history.value.size > 1, {
     commits++
     history.value = grilladBack(history.value, policy)
    }) { destination -> Text("ACTIVE::"+destination) }
   }
  }
  compose.onNodeWithText("ACTIVE::Sauvegarde").assertIsDisplayed()
  compose.onNodeWithText("ACTIVE::Paramètres").assertDoesNotExist()
  compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
  compose.onNodeWithText("ACTIVE::Paramètres").assertIsDisplayed()
  compose.onNodeWithText("ACTIVE::Sauvegarde").assertDoesNotExist()
  compose.runOnIdle {
   assertEquals(1, commits)
   assertEquals(listOf("Accueil", "Paramètres"), history.value)
  }
 }
}
