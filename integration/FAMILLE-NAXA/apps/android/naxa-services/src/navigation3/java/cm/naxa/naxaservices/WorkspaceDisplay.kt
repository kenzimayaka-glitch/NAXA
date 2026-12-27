package cm.naxa.naxaservices

import android.util.Log
import androidx.activity.BackEventCompat
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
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
    if (BuildConfig.DEBUG) LaunchedEffect(dispatcher) {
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
    if (BuildConfig.DEBUG) LaunchedEffect(routes) {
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
                val enter = slideInHorizontally(tween(240)) { width -> (-direction * width * .08f).toInt() }
                val exit = slideOutHorizontally(tween(240)) { width -> (direction * width * .22f).toInt() }
                enter togetherWith exit
            }
        },
        entryProvider = { key ->
            androidx.navigation3.runtime.NavEntry(key) { route ->
                if (BuildConfig.DEBUG) DisposableEffect(route) {
                    Log.i("NsBackQATrace", "scene_enter=${route.name}")
                    onDispose { Log.i("NsBackQATrace", "scene_leave=${route.name}") }
                }
                // The previous entry remains visible only across the revealed edge.
                // Opaque surfaces prevent labels and customer data bleeding through.
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    content(route)
                }
            }
        }
    )
}
