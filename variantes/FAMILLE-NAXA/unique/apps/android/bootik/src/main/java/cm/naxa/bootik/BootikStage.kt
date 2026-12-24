package cm.naxa.bootik

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import org.json.JSONObject

internal class BootikContextSelection {
 var activities by mutableStateOf<List<Pair<String,String>>>(emptyList())
 var records by mutableStateOf<List<JSONObject>>(emptyList())
 var activity by mutableStateOf("")
 var automatic by mutableStateOf(false)
}
internal val LocalSelection=staticCompositionLocalOf<BootikContextSelection?>{null}
internal val LocalActivePage=compositionLocalOf{true}

@Composable internal fun BootikStage(history:BootikHistory,modifier:Modifier=Modifier,page:@Composable (String)->Unit){
 val focus=LocalFocusManager.current
 val visited=remember(history){mutableSetOf<String>()}
 val active=history.tab
 SideEffect{visited.add(active)}
 Box(modifier){
  Box(if(history.stack.size>1)Modifier.clearAndSetSemantics{} else Modifier){
   for(id in history.tabs)key(id){
    if(id==active || id in visited)BootikWorkspaceSection(id==active){page(id)}
   }
  }
  key(active){BootikRoutes(history.stack,{focus.clearFocus();history.back()},page)}
 }
}
