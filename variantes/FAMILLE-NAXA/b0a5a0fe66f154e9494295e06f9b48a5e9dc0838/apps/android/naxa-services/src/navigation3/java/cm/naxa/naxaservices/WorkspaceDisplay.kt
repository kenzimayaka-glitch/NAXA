package cm.naxa.naxaservices

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.animation.*
import androidx.compose.animation.core.tween

internal const val nativeStack = true

@Composable
internal fun WorkspaceDisplay(
    routes: List<AppRoute>,
    modifier: Modifier,
    onBack: () -> Unit,
    content: @Composable (AppRoute) -> Unit
) {
    androidx.navigation3.ui.NavDisplay(
        backStack = routes,
        modifier = modifier,
        onBack = onBack,
        entryDecorators = emptyList(),
        entryProvider = { key -> androidx.navigation3.runtime.NavEntry(key) { route -> content(route) } }
    )
}
