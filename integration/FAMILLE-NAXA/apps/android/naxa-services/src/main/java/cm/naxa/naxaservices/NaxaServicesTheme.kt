package cm.naxa.naxaservices

import androidx.compose.material3.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
        headlineLarge = t.headlineLarge.copy(fontFamily = manrope, fontSize = 31.sp, lineHeight = 38.sp, letterSpacing = (-0.45).sp, fontWeight = FontWeight.Bold),
        headlineMedium = t.headlineMedium.copy(fontFamily = manrope, fontSize = 26.sp, lineHeight = 33.sp, letterSpacing = (-0.45).sp, fontWeight = FontWeight.Bold),
        headlineSmall = t.headlineSmall.copy(fontFamily = manrope, fontSize = 22.sp, lineHeight = 29.sp, letterSpacing = (-0.45).sp, fontWeight = FontWeight.Bold),
        titleLarge = t.titleLarge.copy(fontFamily = manrope, fontSize = 20.sp, lineHeight = 27.sp, letterSpacing = (-0.45).sp, fontWeight = FontWeight.Bold),
        titleMedium = t.titleMedium.copy(fontFamily = manrope, fontSize = 16.sp, lineHeight = 23.sp, letterSpacing = (-0.45).sp, fontWeight = FontWeight.Bold),
        titleSmall = t.titleSmall.copy(fontFamily = manrope),
        bodyLarge = t.bodyLarge.copy(fontFamily = manrope),
        bodyMedium = t.bodyMedium.copy(fontFamily = manrope),
        bodySmall = t.bodySmall.copy(fontFamily = manrope),
        labelLarge = t.labelLarge.copy(fontFamily = manrope, fontWeight = FontWeight.Bold, fontSize = 15.sp),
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
        surfaceContainerLowest = paper, surfaceContainerHighest = wash,
        surfaceDim = wash, surfaceBright = surface,
        inverseSurface = ink, inverseOnSurface = paper, inversePrimary = if(light) Color(0xFFACC6FF) else ServiceInk.cobalt,
        surfaceContainerHigh = wash,
        primary = ink, onPrimary = paper, primaryContainer = wash, onPrimaryContainer = ink,
        secondary = blue, onSecondary = paper, secondaryContainer = wash, onSecondaryContainer = blue,
        tertiary = if (light) ServiceInk.iris else Color(0xFFCEBDFF), onTertiary = paper,
        outline = muted, outlineVariant = if (light) Color(0xFFDADDE2) else Color(0xFF42464C),
        error = if (light) ServiceInk.signal else Color(0xFFFFABB4), onError = paper
    )
    MaterialTheme(colorScheme = scheme, typography = editorial, shapes = Shapes(
        extraSmall = RoundedCornerShape(10.dp), small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(20.dp),
        extraLarge = RoundedCornerShape(24.dp)
    ), content = content)
}

// Keep the activity in the context chain for permission and document launchers.
internal fun workspaceContext(base:android.content.Context,config:android.content.res.Configuration):android.content.Context =
    android.view.ContextThemeWrapper(base,0).apply { applyOverrideConfiguration(config) }
