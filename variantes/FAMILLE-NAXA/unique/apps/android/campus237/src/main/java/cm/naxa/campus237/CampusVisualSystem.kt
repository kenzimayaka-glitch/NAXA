package cm.naxa.campus237

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private val CampusInk = Color(0xFF16345E)
private val CampusGold = Color(0xFFF5C841)
private val CampusSlate = Color(0xFF526171)
private val CampusLight = lightColorScheme(
    primary = CampusInk, onPrimary = Color.White, primaryContainer = Color(0xFFDCE8FB),
    onPrimaryContainer = Color(0xFF102644), secondary = Color(0xFF765800), onSecondary = Color.White,
    secondaryContainer = CampusGold, onSecondaryContainer = Color(0xFF302300),
    tertiary = Color(0xFF6845B5), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEDE4FF), onTertiaryContainer = Color(0xFF301861),
    background = Color.White, onBackground = Color(0xFF172432), surface = Color.White,
    onSurface = Color(0xFF172432), surfaceVariant = Color(0xFFEDF1F6), onSurfaceVariant = CampusSlate,
    outline = Color(0xFF738297), outlineVariant = Color(0xFFDCE3EC),
    error = Color(0xFFC62838), onError = Color.White,
    errorContainer = Color(0xFFFFE3E5), onErrorContainer = Color(0xFF790B20)
)
private val CampusDark = darkColorScheme(
    primary = Color(0xFFADC8F8), onPrimary = Color(0xFF0B254B),
    primaryContainer = Color(0xFF25466D), onPrimaryContainer = Color(0xFFE2EDFF),
    secondary = CampusGold, onSecondary = Color(0xFF392800),
    secondaryContainer = Color(0xFF604A00), onSecondaryContainer = Color(0xFFFFE68F),
    tertiary = Color(0xFFD1BAFF), onTertiary = Color(0xFF3B236D),
    tertiaryContainer = Color(0xFF4D3489), onTertiaryContainer = Color(0xFFEDE4FF),
    background = Color(0xFF101B2B), onBackground = Color(0xFFEAF0FA),
    surface = Color(0xFF101B2B), onSurface = Color(0xFFEAF0FA),
    surfaceVariant = Color(0xFF25364B), onSurfaceVariant = Color(0xFFB9C7D9),
    outline = Color(0xFF93A5BC), outlineVariant = Color(0xFF394A61),
    error = Color(0xFFFFADB6), onError = Color(0xFF690A1A),
    errorContainer = Color(0xFF762332), onErrorContainer = Color(0xFFFFE3E5)
)

@Composable
internal fun CampusTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    // Existing licensed family font, copied as an Android resource with its OFL notice.
    val type = remember {
        val font = FontFamily(Font(R.font.campus_manrope))
        val base = Typography()
        Typography(
            displayLarge = base.displayLarge.copy(fontFamily = font),
            displayMedium = base.displayMedium.copy(fontFamily = font),
            displaySmall = base.displaySmall.copy(fontFamily = font),
            headlineLarge = base.headlineLarge.copy(fontFamily = font, fontWeight = FontWeight.Bold),
            headlineMedium = base.headlineMedium.copy(fontFamily = font, fontWeight = FontWeight.Bold),
            headlineSmall = base.headlineSmall.copy(fontFamily = font, fontWeight = FontWeight.SemiBold),
            titleLarge = base.titleLarge.copy(fontFamily = font, fontWeight = FontWeight.SemiBold),
            titleMedium = base.titleMedium.copy(fontFamily = font),
            titleSmall = base.titleSmall.copy(fontFamily = font),
            bodyLarge = base.bodyLarge.copy(fontFamily = font),
            bodyMedium = base.bodyMedium.copy(fontFamily = font),
            bodySmall = base.bodySmall.copy(fontFamily = font),
            labelLarge = base.labelLarge.copy(fontFamily = font),
            labelMedium = base.labelMedium.copy(fontFamily = font),
            labelSmall = base.labelSmall.copy(fontFamily = font)
        )
    }
    MaterialTheme(
        colorScheme = if (dark) CampusDark else CampusLight,
        typography = type,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(4.dp), small = RoundedCornerShape(6.dp),
            medium = RoundedCornerShape(10.dp), large = RoundedCornerShape(14.dp),
            extraLarge = RoundedCornerShape(18.dp)
        ),
        content = content
    )
}

@Composable
internal fun CampusHeading(text: String, caption: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        if (!caption.isNullOrBlank()) Text(caption, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun CampusSection(title: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
    }
}

@Composable
internal fun CampusDestination(title: String, detail: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        contentPadding = PaddingValues(vertical = 12.dp)) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
internal fun CampusStatus(text: String, warning: Boolean = false) {
    Text(text, style = MaterialTheme.typography.bodyMedium,
        color = if (warning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
}
