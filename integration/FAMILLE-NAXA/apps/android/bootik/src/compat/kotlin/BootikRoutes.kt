package cm.naxa.bootik

import androidx.compose.runtime.Composable
import androidx.activity.compose.BackHandler

@Composable internal fun BootikRoutes(stack:List<String>,pop:()->Unit,screen:@Composable (String)->Unit){
 BackHandler(enabled=stack.size>1,onBack=pop)
 if(stack.size>1)screen(stack.last())
}
