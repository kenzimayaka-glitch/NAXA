package cm.naxa.naxaservices

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.ExperimentalTextApi

internal object ServiceInk {
    val black = Color(0xFF111111)
    val cobalt = Color(0xFF2458D3)
    val forest = Color(0xFF1F7A4D)
    val amber = Color(0xFFB56B00)
    val signal = Color(0xFFC62838)
    val iris = Color(0xFF6845B5)
    val slate = Color(0xFF526171)
}

@OptIn(ExperimentalTextApi::class)
private val manrope = FontFamily(*listOf(400,500,600,700,800).map {
    Font(R.font.manrope, weight = FontWeight(it),
        variationSettings = FontVariation.Settings(FontVariation.weight(it)))
}.toTypedArray())

private val editorial = Typography().let { t ->
    t.copy(
        displayLarge = t.displayLarge.copy(fontFamily = manrope),
        displayMedium = t.displayMedium.copy(fontFamily = manrope),
        displaySmall = t.displaySmall.copy(fontFamily = manrope),
        headlineLarge = t.headlineLarge.copy(fontFamily = manrope),
        headlineMedium = t.headlineMedium.copy(fontFamily = manrope),
        headlineSmall = t.headlineSmall.copy(fontFamily = manrope),
        titleLarge = t.titleLarge.copy(fontFamily = manrope),
        titleMedium = t.titleMedium.copy(fontFamily = manrope),
        titleSmall = t.titleSmall.copy(fontFamily = manrope),
        bodyLarge = t.bodyLarge.copy(fontFamily = manrope),
        bodyMedium = t.bodyMedium.copy(fontFamily = manrope),
        bodySmall = t.bodySmall.copy(fontFamily = manrope),
        labelLarge = t.labelLarge.copy(fontFamily = manrope),
        labelMedium = t.labelMedium.copy(fontFamily = manrope),
        labelSmall = t.labelSmall.copy(fontFamily = manrope)
    )
}

@Composable
fun NaxaServicesTheme(light: Boolean = false, content: @Composable () -> Unit) {
    val paper = if (light) Color.White else ServiceInk.black
    val ink = if (light) ServiceInk.black else Color.White
    val surface = if (light) Color.White else Color(0xFF191919)
    val wash = if (light) Color(0xFFF3F4F6) else Color(0xFF292B2F)
    val muted = if (light) ServiceInk.slate else Color(0xFFC2CBD6)
    val blue = if (light) ServiceInk.cobalt else Color(0xFFACC6FF)
    val base = if (light) lightColorScheme() else darkColorScheme()
    val scheme = base.copy(
        background = paper, onBackground = ink, surface = surface, onSurface = ink,
        surfaceVariant = wash, onSurfaceVariant = muted, surfaceTint = Color.Transparent,
        surfaceContainer = surface, surfaceContainerLow = surface,
        surfaceContainerHigh = wash, surfaceContainerHighest = wash,
        primary = ink, onPrimary = paper, primaryContainer = wash, onPrimaryContainer = ink,
        secondary = blue, onSecondary = paper, secondaryContainer = wash, onSecondaryContainer = blue,
        tertiary = if (light) ServiceInk.iris else Color(0xFFCEBDFF), onTertiary = paper,
        outline = muted, outlineVariant = if (light) Color(0xFFDADDE2) else Color(0xFF42464C),
        error = if (light) ServiceInk.signal else Color(0xFFFFABB4), onError = paper
    )
    MaterialTheme(colorScheme = scheme, typography = editorial, content = content)
}

// Keep the activity in the context chain for permission and document launchers.
internal fun workspaceContext(base:android.content.Context,config:android.content.res.Configuration):android.content.Context =
    android.view.ContextThemeWrapper(base,0).apply { applyOverrideConfiguration(config) }
