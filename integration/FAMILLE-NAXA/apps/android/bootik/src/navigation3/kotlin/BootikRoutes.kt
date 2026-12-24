package cm.naxa.bootik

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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.MotionDurationScale
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay

@Composable internal fun BootikRoutes(stack:List<String>,pop:()->Unit,screen:@Composable (String)->Unit){
 val motionContext=rememberCoroutineScope().coroutineContext
 NavDisplay(
  backStack=stack,
  onBack=pop,
  predictivePopTransitionSpec={ edge ->
   if(motionContext[MotionDurationScale]?.scaleFactor==0f) EnterTransition.None togetherWith ExitTransition.None
   else {
    val direction=if(edge==BackEventCompat.EDGE_RIGHT) -1 else 1
    val enter=slideInHorizontally(tween(240)){width->(-direction*width*.08f).toInt()} +
     fadeIn(tween(240),initialAlpha=.85f)
    val exit=slideOutHorizontally(tween(240)){width->(direction*width*.22f).toInt()} +
     fadeOut(tween(240),targetAlpha=.72f)
    enter togetherWith exit
   }
  },
  entryProvider={ id -> NavEntry(id){ key -> if(key!=stack.first()) screen(key) } }
 )
}
