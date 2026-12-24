package cm.naxa.naxaservices

import android.util.Log
import androidx.activity.BackEventCompat
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlinx.coroutines.launch

internal const val nativeStack = true

@Composable
internal fun WorkspaceDisplay(
    routes: List<AppRoute>,
    modifier: Modifier,
    onBack: () -> Unit,
    content: @Composable (AppRoute) -> Unit
) {
    // QA-only observer: does not register a handler or consume a back event.
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    LaunchedEffect(dispatcher) {
        Log.i("NsBackQATrace", "dispatcher_present=${dispatcher != null}")
        if (dispatcher != null) {
            launch {
                dispatcher.transitionState.collect { state ->
                    val event = (state as? NavigationEventTransitionState.InProgress)?.latestEvent
                    Log.i("NsBackQATrace", "event=${state.javaClass.simpleName} progress=${event?.progress} edge=${event?.swipeEdge}")
                }
            }
            launch {
                dispatcher.history.collect { history ->
                    Log.i("NsBackQATrace", "history size=${history.mergedHistory.size} index=${history.currentIndex}")
                }
            }
        }
    }
    LaunchedEffect(routes) {
        Log.i("NsBackQATrace", "workspace_stack=${routes.joinToString("/") { it.name }}")
    }
    val motionContext = rememberCoroutineScope().coroutineContext
    androidx.navigation3.ui.NavDisplay(
        backStack = routes,
        modifier = modifier,
        onBack = onBack,
        entryDecorators = emptyList(),
        // NavDisplay seeks this transform with the real gesture and restores it on cancel.
        // Do not change the ordinary forward/pop transitions or the back-stack handler.
        predictivePopTransitionSpec = { edge ->
            if (motionContext[MotionDurationScale]?.scaleFactor == 0f) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                val direction = if (edge == BackEventCompat.EDGE_RIGHT) -1 else 1
                val enter = slideInHorizontally(tween(240)) { width -> (-direction * width * .08f).toInt() } +
                    fadeIn(tween(240), initialAlpha = .85f)
                val exit = slideOutHorizontally(tween(240)) { width -> (direction * width * .22f).toInt() } +
                    fadeOut(tween(240), targetAlpha = .72f)
                enter togetherWith exit
            }
        },
        entryProvider = { key ->
            androidx.navigation3.runtime.NavEntry(key) { route ->
                DisposableEffect(route) {
                    Log.i("NsBackQATrace", "scene_enter=${route.name}")
                    onDispose { Log.i("NsBackQATrace", "scene_leave=${route.name}") }
                }
                content(route)
            }
        }
    )
}
