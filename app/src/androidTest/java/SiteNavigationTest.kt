package cm.naxa.btp

import androidx.compose.runtime.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SiteNavigationTest {
    @get:Rule val compose = createComposeRule()

    @Test fun terrainEtRetour() = exercise(false, 1f, listOf("Accueil","Chantiers","Terrain","Ressources","Espace"))
    @Test fun largeDark() = exercise(true, 2f, listOf("Home","Sites","Field","Resources","Account"))

    private fun exercise(dark: Boolean, scale: Float, labels: List<String>) {
        val visited = mutableListOf<Int>()
        compose.setContent {
            var current by remember { mutableIntStateOf(0) }
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale)) {
                MaterialTheme(colorScheme = siteColors(dark)) {
                    SiteNavigation(labels, current) {
                        visited.add(it)
                        current = it
                    }
                }
            }
        }
        val sequence = listOf(2,1,3,4,0)
        compose.onNodeWithText(labels[0]).assertIsSelected()
        sequence.forEach { index ->
            compose.onNodeWithText(labels[index]).assertIsDisplayed()
                .assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp).performClick()
            compose.onNodeWithText(labels[index]).assertIsSelected()
            compose.onAllNodes(isSelected()).assertCountEquals(1)
        }
        compose.runOnIdle { assertEquals(sequence, visited) }
    }
}
