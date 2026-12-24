package cm.naxa.loyable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Brand colors are stable in light mode; wallpaper colors never tint page backgrounds.
internal val LoyableLight = lightColorScheme(
    primary = Color(0xFF14283F), onPrimary = Color.White,
    primaryContainer = Color(0xFFE7F2FF), onPrimaryContainer = Color(0xFF14283F),
    secondary = Color(0xFF23724F), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2F4EC), onSecondaryContainer = Color(0xFF14523A),
    tertiary = Color(0xFFA64834), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE6DE), onTertiaryContainer = Color(0xFF753020),
    background = Color.White, onBackground = Color(0xFF14283F),
    surface = Color.White, onSurface = Color(0xFF14283F),
    surfaceVariant = Color(0xFFF1F5F9), onSurfaceVariant = Color(0xFF526171),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White, surfaceContainer = Color(0xFFF3F7FB),
    surfaceContainerHigh = Color(0xFFECF2F8), surfaceContainerHighest = Color(0xFFE8EFF6),
    outline = Color(0xFF6F8094), outlineVariant = Color(0xFFE0E9F1),
    error = Color(0xFFB4233C), onError = Color.White, errorContainer = Color(0xFFFFE7E8), onErrorContainer = Color(0xFF731B27)
)
internal val LoyableDark = darkColorScheme(
    primary = Color(0xFFB8D8FF), onPrimary = Color(0xFF122B49),
    primaryContainer = Color(0xFF22456C), onPrimaryContainer = Color(0xFFE2EAFF),
    secondary = Color(0xFF80D8BE), onSecondary = Color(0xFF123D34),
    secondaryContainer = Color(0xFF21473D), onSecondaryContainer = Color(0xFFCEEEE4),
    tertiary = Color(0xFFFFB49F), onTertiary = Color(0xFF172033),
    tertiaryContainer = Color(0xFF652F24), onTertiaryContainer = Color(0xFFFFDBD1),
    background = Color(0xFF101B2B), onBackground = Color(0xFFF3F6FC),
    surface = Color(0xFF17283D), onSurface = Color(0xFFF3F6FC),
    surfaceVariant = Color(0xFF23354D), onSurfaceVariant = Color(0xFFB7C4D9),
    outline = Color(0xFF91A3BE), outlineVariant = Color(0xFF40526F),
    error = Color(0xFFFFB4AB)
)
internal val androidx.compose.material3.ColorScheme.waitingTone: Color
 get()=if(this==LoyableDark) Color(0xFFFFC779) else Color(0xFF995800)
internal val androidx.compose.material3.ColorScheme.comparisonTone: Color
 get()=if(this==LoyableDark) Color(0xFFCBB9FF) else Color(0xFF6248A5)
internal val LoyableShapes = Shapes(
 extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp),
 medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(22.dp), extraLarge = RoundedCornerShape(28.dp)
)

@Composable
internal fun LoyableModule(content: @Composable () -> Unit) {
 val palette=MaterialTheme.colorScheme
 val regularText=LocalDensity.current.fontScale<=1.25f
 Surface(modifier=Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.medium,color=palette.surface) {
  Column(Modifier.fillMaxWidth().padding(if(regularText)10.dp else 14.dp),verticalArrangement=Arrangement.spacedBy(if(regularText)6.dp else 10.dp)) { content() }
 }
}

// Bundled, licensed typefaces; no remote font fetch on Android.
@OptIn(ExperimentalTextApi::class)
internal fun loyableTypography(locale: String): Typography {
 val arabic=FontFamily(Font(R.font.loyable_arabic))
 val family=if(locale=="ar")arabic else FontFamily(
  Font(R.font.loyable_manrope,weight=FontWeight.Normal,variationSettings=FontVariation.Settings(FontVariation.weight(400))),
  Font(R.font.loyable_manrope,weight=FontWeight.SemiBold,variationSettings=FontVariation.Settings(FontVariation.weight(600))),
  Font(R.font.loyable_manrope,weight=FontWeight.Bold,variationSettings=FontVariation.Settings(FontVariation.weight(700))))
 val body=if(locale=="ar")arabic else FontFamily(
  Font(R.font.loyable_manrope,weight=FontWeight.Normal,variationSettings=FontVariation.Settings(FontVariation.weight(400))),
  Font(R.font.loyable_manrope,weight=FontWeight.Medium,variationSettings=FontVariation.Settings(FontVariation.weight(500))))
 val t = Typography()
 return Typography(
  displayLarge=t.displayLarge.copy(fontFamily=family,fontWeight=FontWeight.Bold,fontFeatureSettings="tnum"), displayMedium=t.displayMedium.copy(fontFamily=family,fontWeight=FontWeight.Bold,fontFeatureSettings="tnum"), displaySmall=t.displaySmall.copy(fontFamily=family,fontWeight=FontWeight.Bold,fontFeatureSettings="tnum"),
  headlineLarge=t.headlineLarge.copy(fontFamily=family,fontWeight=FontWeight.Bold,fontFeatureSettings="tnum"), headlineMedium=t.headlineMedium.copy(fontFamily=family,fontWeight=FontWeight.Bold,fontFeatureSettings="tnum"), headlineSmall=t.headlineSmall.copy(fontFamily=family,fontWeight=FontWeight.Bold,fontFeatureSettings="tnum"),
  titleLarge=t.titleLarge.copy(fontFamily=family,fontWeight=FontWeight.Bold,fontFeatureSettings="tnum"), titleMedium=t.titleMedium.copy(fontFamily=family,fontWeight=FontWeight.Bold,fontFeatureSettings="tnum"), titleSmall=t.titleSmall.copy(fontFamily=family,fontWeight=FontWeight.Bold,fontFeatureSettings="tnum"),
  bodyLarge=t.bodyLarge.copy(fontFamily=body,fontWeight=FontWeight.Normal,fontFeatureSettings="tnum"), bodyMedium=t.bodyMedium.copy(fontFamily=body,fontWeight=FontWeight.Normal,fontFeatureSettings="tnum"), bodySmall=t.bodySmall.copy(fontFamily=body,fontWeight=FontWeight.Normal,fontFeatureSettings="tnum"),
  labelLarge=t.labelLarge.copy(fontFamily=body,fontWeight=FontWeight.Medium), labelMedium=t.labelMedium.copy(fontFamily=body,fontWeight=FontWeight.Medium), labelSmall=t.labelSmall.copy(fontFamily=body,fontWeight=FontWeight.Medium)
 )
}
