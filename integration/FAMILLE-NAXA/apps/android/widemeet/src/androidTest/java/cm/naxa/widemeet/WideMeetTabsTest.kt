package cm.naxa.widemeet

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test

class WideMeetTabsTest {
    @get:Rule val compose = createComposeRule()
    @Test fun lightFrench() = verify(false, listOf("Accueil","Agenda","Chat","Archives","Profil"),1f)
    @Test fun darkEnglishLargeType() = verify(true, listOf("Home","Calendar","Chat","Archives","Profile"),2f)

    private fun verify(dark: Boolean, labels: List<String>, scale: Float) {
        compose.setContent {
            var tab by remember { mutableIntStateOf(0) }
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density,scale)) {
                WideMeetTabs(labels,tab,dark) { tab = it }
            }
        }
        labels.forEachIndexed { i, label ->
            compose.onNodeWithTag("wm-tab-$i").assertIsDisplayed().assertTextEquals(label)
                .assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp).performClick().assertIsSelected()
            compose.onAllNodes(isSelected()).assertCountEquals(1)
        }
    }
}
