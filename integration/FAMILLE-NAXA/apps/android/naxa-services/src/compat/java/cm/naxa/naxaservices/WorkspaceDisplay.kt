package cm.naxa.naxaservices

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.animation.*
import androidx.compose.animation.core.tween

internal const val nativeStack = false

@Composable
internal fun WorkspaceDisplay(
    routes: List<AppRoute>,
    modifier: Modifier,
    onBack: () -> Unit,
    content: @Composable (AppRoute) -> Unit
) {
    AnimatedContent(targetState=routes.last(),modifier=modifier,transitionSpec={
        (fadeIn(tween(190,70)) + slideInVertically(tween(240)) { it/42 }) togetherWith fadeOut(tween(100))
    },label="workspace") { destination -> content(destination) }
}
