package cm.naxa.naxa360

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private val day = lightColorScheme(
    primary = Color(0xFF185448), onPrimary = Color.White,
    primaryContainer = Color(0xFFD3EEE6), onPrimaryContainer = Color(0xFF092F28),
    secondary = Color(0xFF2458D3), onSecondary = Color.White,
    secondaryContainer = Color(0xFFDFE7FF), onSecondaryContainer = Color(0xFF102F75),
    tertiary = Color(0xFF6845A8), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEDE3FF), onTertiaryContainer = Color(0xFF39205E),
    background = Color.White, onBackground = Color(0xFF11201E),
    surface = Color.White, onSurface = Color(0xFF11201E),
    surfaceVariant = Color(0xFFE9F1EE), onSurfaceVariant = Color(0xFF374C47),
    outline = Color(0xFF607570), outlineVariant = Color(0xFFCADAD5),
    error = Color(0xFFB42338), onError = Color.White,
    inverseSurface = Color(0xFF142521), inverseOnSurface = Color.White,
    inversePrimary = Color(0xFFA7CDC2)
)

private val night = darkColorScheme(
    primary = Color(0xFFA7CDC2), onPrimary = Color(0xFF092F28),
    primaryContainer = Color(0xFF185448), onPrimaryContainer = Color(0xFFD3EEE6),
    secondary = Color(0xFFB6CBFF), onSecondary = Color(0xFF102F75),
    secondaryContainer = Color(0xFF193D89), onSecondaryContainer = Color(0xFFDFE7FF),
    tertiary = Color(0xFFD6BFFF), onTertiary = Color(0xFF39205E),
    tertiaryContainer = Color(0xFF50317F), onTertiaryContainer = Color(0xFFEDE3FF),
    background = Color(0xFF0D1715), onBackground = Color(0xFFF0F7F5),
    surface = Color(0xFF0D1715), onSurface = Color(0xFFF0F7F5),
    surfaceVariant = Color(0xFF20332F), onSurfaceVariant = Color(0xFFC2D4CF),
    outline = Color(0xFF90A69F), outlineVariant = Color(0xFF405651),
    error = Color(0xFFFFB2BB), onError = Color(0xFF640B1D),
    inverseSurface = Color(0xFFE9F1EE), inverseOnSurface = Color(0xFF142521),
    inversePrimary = Color(0xFF185448)
)

@Composable
internal fun NaxaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) night else day, content = content)
}

@Composable
internal fun NaxaWordmark(compact: Boolean = false) {
    Image(
        painter = painterResource(R.drawable.naxa360_logo),
        contentDescription = stringResource(R.string.app_name),
        modifier = Modifier
            .semantics { heading() }
            .background(Color.White, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .width(if (compact) 104.dp else 148.dp)
            .aspectRatio(642f / 202f)
    )
}
