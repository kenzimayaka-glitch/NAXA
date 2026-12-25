package cm.naxa.tv
import androidx.compose.runtime.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.json.*

data class LiveLine(val id:String,val text:String,val mine:Boolean,val pending:Boolean)
fun chatRequest(token:String,room:String,command:String,message:String?=null,body:String?=null):List<LiveLine>{
 val data=JSONObject().put("p_room",room).put("p_command",command)
 if(body!=null)data.put("p_body",body)
 if(message!=null)data.put("p_message",message)
 val response=Api.request("/rest/v1/rpc/tv_chat",data,token)
 if(command!="list")return emptyList()
 val entries=JSONArray(response)
 return List(entries.length()){with(entries.getJSONObject(it)){LiveLine(getString("id"),getString("body"),getBoolean("mine"),getString("state")=="pending")}}
}
@Composable fun LivePanel(token:String,room:String,t:TranslateTV,request:(String,String,String,String?,String?)->List<LiveLine> = ::chatRequest){
 key(token,room){
 var draft by remember{mutableStateOf("")}
 var lines by remember{mutableStateOf(emptyList<LiveLine>())}
 var readError by remember{mutableStateOf(false)}
 var error by remember{mutableStateOf(false)}
 var busy by remember{mutableStateOf(false)}
 var revision by remember{mutableIntStateOf(0)}
 val scope=rememberCoroutineScope()
 val listState=rememberLazyListState()
 LaunchedEffect(room,revision){
  while(true){
   val result=withContext(Dispatchers.IO){runCatching{request(token,room,"list",null,null)}}
   result.onSuccess{fresh->
    val follow=lines.isEmpty() || (listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1)==lines.lastIndex
    val changed=lines.lastOrNull()?.id!=fresh.lastOrNull()?.id
    readError=false
    lines=fresh
    if(changed&&follow&&fresh.isNotEmpty())listState.scrollToItem(fresh.lastIndex)
   }.onFailure{readError=true;lines=emptyList()}
   delay(3500)
  }
 }
 fun act(command:String,id:String?=null,text:String?=null){
  if(busy)return
  busy=true
  scope.launch{
   val result=withContext(Dispatchers.IO){runCatching{request(token,room,command,id,text)}}
   error=result.isFailure
   if(!error&&text==draft)draft=""
   busy=false;revision++
  }
 }
 Column(Modifier.fillMaxSize().imePadding().padding(horizontal=12.dp)){
  if(error||readError)Text(t("Accès ou action refusée","Chat or action unavailable","الدردشة غير متاحة"))
  LazyColumn(Modifier.weight(1f),state=listState){
   items(lines,key={it.id}){line->
    Text(line.text)
    if(line.pending)Text(t("En modération","In review","قيد المراجعة"))
    if(!line.mine)Row{
     TextButton(enabled=!busy,onClick={act("report",line.id)}){Text(t("Signaler","Report","إبلاغ"))}
     TextButton(enabled=!busy,onClick={act("block",line.id)}){Text(t("Bloquer","Block","حظر"))}
    }
   }
  }
  Row(Modifier.horizontalScroll(rememberScrollState())){
   for(emoji in listOf("👏","❤️","😂","🔥"))TextButton(enabled=!busy,onClick={act("post",text=emoji)}){Text(emoji)}
  }
  Row{
   OutlinedTextField(draft,{if(it.length<=280)draft=it},Modifier.weight(1f),label={Text(t("Message public","Public message","رسالة عامة"))},maxLines=2)
   TextButton(enabled=!busy&&draft.isNotBlank(),onClick={act("post",text=draft)}){Text(t("Envoyer","Send","إرسال"))}
  }
 }
}
}
