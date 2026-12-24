package cm.naxa.bootik

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay

@Composable internal fun BootikRoutes(stack:List<String>,pop:()->Unit,screen:@Composable (String)->Unit){
 NavDisplay(backStack=stack,onBack=pop,entryProvider={ id ->
  NavEntry(id){ key -> if(key!=stack.first()) screen(key) }
 })
}
