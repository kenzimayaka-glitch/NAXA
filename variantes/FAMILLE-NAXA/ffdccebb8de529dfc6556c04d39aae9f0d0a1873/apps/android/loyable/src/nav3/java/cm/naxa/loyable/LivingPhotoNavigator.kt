package cm.naxa.loyable

import android.os.Build
import android.view.Window
import android.window.BackEvent
import android.window.OnBackAnimationCallback
import android.window.OnBackInvokedDispatcher
import androidx.annotation.RequiresApi
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay

internal val LivingPhotoBackProgress = SemanticsPropertyKey<Float>("LivingPhotoBackProgress")

/** Keep the preview in the dashboard layout; host its Nav3 detail in a bounded window. */
@Composable internal fun LivingPhotoNavigator(decodedPhoto:ImageBitmap,asset:String,description:String,locale:String,active:Boolean){
 var expanded by remember(asset){mutableStateOf(false)}
 LaunchedEffect(active){if(!active)expanded=false}
 val openLabel=when(locale){"en"->"Enlarge photo";"ar"->"تكبير الصورة";"ff-CM"->"Ƴellit natal";else->"Agrandir la photo"}
 val closeLabel=when(locale){"en"->"Close photo";"ar"->"إغلاق الصورة";"ff-CM"->"Uddu natal";else->"Fermer la photo"}
 Image(bitmap=decodedPhoto,contentDescription=description,modifier=Modifier.fillMaxWidth().aspectRatio(16f/9f).clip(MaterialTheme.shapes.large).clickable(enabled=active,onClickLabel=openLabel){expanded=true}.testTag("living-photo-"+asset),contentScale=ContentScale.Crop)
 if(expanded&&active)LivingPhotoDetailWindow(decodedPhoto,description,locale){expanded=false}
}

@Composable internal fun LivingPhotoDetailWindow(decodedPhoto:ImageBitmap,description:String,locale:String,onClose:()->Unit){
 val closeLabel=when(locale){"en"->"Close photo";"ar"->"إغلاق الصورة";"ff-CM"->"Uddu natal";else->"Fermer la photo"}
 Dialog(onDismissRequest=onClose,properties=DialogProperties(usePlatformDefaultWidth=false)){
   val view = LocalView.current
   val window = (view.parent as? DialogWindowProvider)?.window ?: (view as? DialogWindowProvider)?.window
   val updatedClose by rememberUpdatedState(onClose)
   val motion = livingMotionEnabled()
   var progress by remember { mutableFloatStateOf(0f) }
   var swipeDirection by remember { mutableFloatStateOf(1f) }
   val useWindowBack = Build.VERSION.SDK_INT >= 34 && window != null
   if (Build.VERSION.SDK_INT >= 34 && window != null) {
     LivingPhotoProgressiveWindowBack(window, { p, edge ->
       progress = p.coerceIn(0f, 1f)
       swipeDirection = if (edge == BackEvent.EDGE_RIGHT) -1f else 1f
     }, { progress = 0f }, { progress = 0f; updatedClose() })
   }
   Surface(Modifier.fillMaxWidth(.94f).fillMaxHeight(.90f)
     .semantics { this[LivingPhotoBackProgress] = progress }
     .graphicsLayer {
       if (motion) {
         scaleX = 1f - .10f * progress
         scaleY = scaleX
         translationX = swipeDirection * size.width * .12f * progress
       }
     }.testTag("living-photo-window"), shape=MaterialTheme.shapes.extraLarge){
    val stack=remember{listOf("detail")}
    NavDisplay(backStack=stack,onBack=onClose,entryProvider={route->
     NavEntry(route){
      Column(Modifier.fillMaxSize().padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
       TextButton(onClick=onClose,modifier=Modifier.testTag("living-photo-close")){Text(closeLabel)}
       Image(bitmap=decodedPhoto,contentDescription=description,modifier=Modifier.weight(1f).fillMaxWidth().testTag("living-photo-detail"),contentScale=ContentScale.Fit)
      }
     }
    })
    // A one-entry NavDisplay cannot pop its root. Keep the existing Android fallback
    // only where the window cannot receive progressive API 34 Back.
    if (!useWindowBack) BackHandler(onBack = onClose)
   }
  }
}

@RequiresApi(34)
@Composable
private fun LivingPhotoProgressiveWindowBack(
    window: Window,
    onProgress: (Float, Int) -> Unit,
    onCancel: () -> Unit,
    onCommit: () -> Unit,
) {
    val progress by rememberUpdatedState(onProgress)
    val cancel by rememberUpdatedState(onCancel)
    val commit by rememberUpdatedState(onCommit)
    DisposableEffect(window) {
        val dispatcher = window.onBackInvokedDispatcher
        val callback = object : OnBackAnimationCallback {
            override fun onBackStarted(backEvent: BackEvent) = progress(backEvent.progress, backEvent.swipeEdge)
            override fun onBackProgressed(backEvent: BackEvent) = progress(backEvent.progress, backEvent.swipeEdge)
            override fun onBackCancelled() = cancel()
            override fun onBackInvoked() = commit()
        }
        dispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback)
        onDispose { dispatcher.unregisterOnBackInvokedCallback(callback) }
    }
}
