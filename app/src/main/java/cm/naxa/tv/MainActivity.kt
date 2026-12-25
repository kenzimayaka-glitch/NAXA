package cm.naxa.tv
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation3.ui.NavDisplay
import androidx.navigation3.runtime.NavEntry
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.common.MediaItem
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.*

class MainActivity:ComponentActivity(){
 private var release by mutableIntStateOf(0)
 override fun onNewIntent(intent:android.content.Intent){
  super.onNewIntent(intent)
  if(intent.action=="cm.naxa.tv.RELEASE")release++
 }
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  if(savedInstanceState==null)noBackupFilesDir.listFiles()?.filter{it.name.startsWith("replays-")}?.forEach{it.deleteRecursively()}
  enableEdgeToEdge()
  if(intent.action=="cm.naxa.tv.RELEASE")release++
  setContent { Tv(release) }
 }
}

@Composable fun Tv(release:Int=0){
 val ctx=LocalContext.current
 val prefs=remember{ctx.getSharedPreferences("display",0)}
 val vault=remember{Vault(ctx)}
 var lang by remember { mutableIntStateOf(prefs.getInt("lang",0)) }
 var theme by remember{mutableIntStateOf(prefs.getInt("theme",0))}
 val dark=theme==0 || (theme==2 && androidx.compose.foundation.isSystemInDarkTheme())
 LaunchedEffect(lang,theme){prefs.edit().putInt("lang",lang).putInt("theme",theme).apply()}
 val t:(String,String,String)->String={f,e,a->listOf(f,e,a)[lang]}
 var token by remember { mutableStateOf(vault.restore()) }
 fun logout(){configureReleaseJob(ctx,false,"fr");scheduleAlerts(ctx,emptyList(),false);vault.clear();token="";ctx.getSystemService(android.app.NotificationManager::class.java).cancel(204)}
 LaunchedEffect(token){
  if(token.isNotBlank()){
   val end=vault.expires(token)
   while(System.currentTimeMillis()<end)delay(minOf(30000L,(end-System.currentTimeMillis()).coerceAtLeast(1L)))
   logout()
  }
 }
 val gold=Color(0xFFF9D923)
 val navy=Color(0xFF111B35)
 CompositionLocalProvider(LocalLayoutDirection provides if(lang==2) LayoutDirection.Rtl else LayoutDirection.Ltr){
 MaterialTheme(colorScheme=if(!dark)lightColorScheme(primary=navy,onPrimary=Color.White,background=Color(0xFFFFFDF6),surface=Color.White) else darkColorScheme(primary=gold,onPrimary=navy,background=Color.Black,surface=navy,onBackground=Color(0xFFFFFDF6))){
 Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background){
 Column(Modifier.safeDrawingPadding()){
 Row(Modifier.fillMaxWidth().padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically){
 Text("NAXA TV",Modifier.weight(1f),color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.titleLarge)
 listOf("FR","EN","عربي").forEachIndexed { i,s-> TextButton(onClick={lang=i}){ Text(s,color=if(i==lang)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground) } }
 }
 if(token.isBlank()) Login(t){if(vault.expires(it)>System.currentTimeMillis()){vault.start(it);token=it}} else {
 Alerts(token,t)
 key(token){ Home(t,token,vault,release,theme,{theme=it}){logout()} }
 }
 }
 }
 }
 }
}
@Composable fun Login(t:(String,String,String)->String,accept:(String)->Unit){
 var email by remember { mutableStateOf("") }
 var password by remember { mutableStateOf("") }
 var mode by remember { mutableIntStateOf(0) }
 var state by remember { mutableIntStateOf(0) }
 val scope=rememberCoroutineScope()
 val labels=listOf(t("Connexion","Sign in","تسجيل الدخول"),t("Créer un compte","Sign up","إنشاء حساب"),t("Mot de passe oublié","Reset password","نسيت كلمة المرور"))
 LazyColumn(Modifier.fillMaxSize().imePadding(),contentPadding=PaddingValues(24.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
 item { Text(t("Le divertissement sans frontières.","Entertainment without borders.","ترفيه بلا حدود"),style=MaterialTheme.typography.displaySmall) }
 item { OutlinedTextField(email,{email=it},Modifier.fillMaxWidth(),enabled=state!=1,singleLine=true,label={Text(t("Adresse e-mail","Email","البريد الإلكتروني"))}) }
 if(mode!=2)item { OutlinedTextField(password,{password=it},Modifier.fillMaxWidth(),enabled=state!=1,singleLine=true,visualTransformation=PasswordVisualTransformation(),label={Text(t("Mot de passe","Password","كلمة المرور"))}) }
 item {
 if(state==2) Text(t("Consultez votre messagerie.","Check your inbox.","تحقق من بريدك."))
 if(state==3) Text(t("Échec. Vérifiez vos informations et votre connexion.","Check your details and connection.","تحقق من بياناتك والاتصال."))
 if(BuildConfig.TV_URL.isBlank() || BuildConfig.TV_PUBLIC_KEY.isBlank()) Text(t("Service non configuré","Service not configured","الخدمة غير مهيأة"))
 Button(onClick={
 state=1
 scope.launch {
 val result=withContext(Dispatchers.IO){runCatching{Api.login(email,password,mode)}}
 result.onSuccess { password="";state=2;if(it.isNotBlank())accept(it) }.onFailure { state=3 }
 }
 },modifier=Modifier.fillMaxWidth().heightIn(min=54.dp),enabled=state!=1 && email.contains('@') && (mode==2 || password.isNotEmpty()) && BuildConfig.TV_URL.isNotBlank() && BuildConfig.TV_PUBLIC_KEY.isNotBlank()){
 if(state==1) CircularProgressIndicator(Modifier.size(22.dp),color=Color.Black) else Text(labels[mode])
 }
 }
 items(3){i->if(i!=mode)TextButton(onClick={mode=i;password="";state=0},enabled=state!=1){Text(labels[i])}}
 }
}

@Composable fun Home(t:(String,String,String)->String,token:String,vault:Vault,release:Int,theme:Int,setTheme:(Int)->Unit,exit:()->Unit){
 val context=LocalContext.current
 var rows by remember { mutableStateOf<List<Programme>?>(null) }
 val directory=vault.dir
 val saved=remember{mutableStateMapOf<String,java.io.File>()}
 val positions=remember{mutableStateMapOf<String,Long>()}
 val tasks=remember{mutableStateMapOf<String,Job>()}
 var offlineOnly by remember{mutableStateOf(false)}
 var clock by remember{mutableLongStateOf(System.currentTimeMillis())}
 LaunchedEffect(Unit){
  while(true){
   clock=System.currentTimeMillis()
   rows.orEmpty().filter{it.until<=clock}.forEach{p->
    tasks.remove(p.id)?.cancel()
    saved.remove(p.id)?.delete()
    positions.remove(p.id)
   }
   delay(1000)
  }
 }
 val stack=remember { mutableStateListOf<Any>("root") }
 var tab by remember { mutableIntStateOf(0) }
 LaunchedEffect(release){if(release>0){while(stack.size>1)stack.removeAt(stack.lastIndex);tab=4}}
 var query by remember { mutableStateOf("") }
 var failed by remember { mutableStateOf(false) }
 var retry by remember { mutableIntStateOf(0) }
 val scope=rememberCoroutineScope()
 var favorites by remember { mutableStateOf(setOf<String>()) }
 var stageRows by remember { mutableStateOf<Map<String,StageEntry>?>(null) }
 val mediaRoom=remember(token){mutableStateOf<String?>(null)}
 var stageRevision by remember { mutableIntStateOf(0) }
 var stageChanging by remember { mutableStateOf(false) }
 var stageFailed by remember { mutableStateOf(false) }
 val display=remember{context.getSharedPreferences("display",0)}
 var eco by remember { mutableStateOf(display.getBoolean("eco",false)) }
 LaunchedEffect(eco){display.edit().putBoolean("eco",eco).apply()}

 var busy by remember { mutableStateOf(false) }
 var error by remember { mutableStateOf(false) }
 var only by remember { mutableStateOf(false) }
 fun favorite(p:Programme){
    if(busy)return
    busy=true
    error=false
    val old=favorites
    val removing=p.id in old
    scope.launch {
        withContext(Dispatchers.IO){runCatching{Api.change(token,p.id,false,removing)}}.onSuccess {
            val next=if(removing) old-p.id else old+p.id
            favorites=next
        }.onFailure { error=true }
        busy=false
    }
 }
 fun stageAction(room:String,action:StageAction){
    if(busy)return
    val current=stageRows ?: return
    if(action in setOf(StageAction.ACCEPT_AUDIO,StageAction.ACCEPT_VIDEO) && current[room]?.canAccept!=true)return
    if(action==StageAction.REQUEST && room in current)return
    if(action==StageAction.WITHDRAW && room !in current)return
    busy=true
    error=false
    stageChanging=true
    stageRevision++
    stageRows=null
    stageFailed=false
    scope.launch {
       val result=withContext(Dispatchers.IO){runCatching{
          reconcileStage(room,action,{
             if(action in setOf(StageAction.ACCEPT_AUDIO,StageAction.ACCEPT_VIDEO))Api.confirm(token,room,action==StageAction.ACCEPT_VIDEO)
             else Api.change(token,room,true,action==StageAction.WITHDRAW)
          },{Api.queue(token)})
       }}
       result.onSuccess{(fresh,ok)->stageRows=fresh;error=!ok}
          .onFailure{stageFailed=true}
       busy=false
       stageChanging=false
       stageRevision++
    }
 }
 var guide by remember { mutableStateOf<Map<String,List<Slot>>>(emptyMap()) }
 var plans by remember{mutableStateOf(emptyList<Plan>())}
 fun refreshPlans(next:List<Plan>){
  plans=next
  scheduleAlerts(context,next,display.getBoolean("alerts",false))
 }
 fun plan(id:String,kind:String,remove:Boolean){
  if(busy)return
  busy=true
  error=false
  scope.launch{
   withContext(Dispatchers.IO){runCatching{changePlan(token,id,kind,remove)}}.onSuccess{refreshPlans(it)}.onFailure{error=true}
   busy=false
  }
 }
 DisposableEffect(display){
  val listener=android.content.SharedPreferences.OnSharedPreferenceChangeListener{prefs,key->
   if(key=="alerts")scheduleAlerts(context,plans,prefs.getBoolean("alerts",false))
  }
  display.registerOnSharedPreferenceChangeListener(listener)
  onDispose{display.unregisterOnSharedPreferenceChangeListener(listener)}
 }
 LaunchedEffect(retry){
  while(true){
   withContext(Dispatchers.IO){runCatching{agenda(token)}}.onSuccess{if(!busy)refreshPlans(it)}
   guide=withContext(Dispatchers.IO){runCatching{Api.schedule(token)}.getOrDefault(emptyMap())}
   delay(60000)
  }
 }
 val titles=listOf(t("Accueil","Home","الرئيسية"),t("Replay","Replay","إعادة"),"TV",t("Radio","Radio","راديو"),t("Mon espace","Account","حسابي"))
 val icons=listOf(Icons.Default.Home,Icons.Default.Refresh,Icons.Default.PlayArrow,Icons.Default.Favorite,Icons.Default.Person)
 LaunchedEffect(retry){
 failed=false
 val result=withContext(Dispatchers.IO){runCatching{Api.load(token)}}
 if(result.exceptionOrNull() is AccessDenied){exit();return@LaunchedEffect}
 val current=result.getOrNull()
 if(current!=null){
  vault.store(current)
  rows=current
 }else if(result.exceptionOrNull() is java.io.IOException){
  rows=vault.local()
  failed=rows.isNullOrEmpty()
  if(!failed){tab=1;offlineOnly=true}
 }
 if(current==null && rows==null){failed=true;return@LaunchedEffect}
 val valid=vault.local()
 val files=valid.map{vault.file(it)}.toSet()
 directory.listFiles()?.filter{it !in files}?.forEach{it.delete()}
 saved.clear()
 valid.forEach{saved[it.id]=vault.file(it)}
 if(current!=null){
  favorites=withContext(Dispatchers.IO){runCatching{Api.ids(token,false)}.getOrDefault(emptySet())}

 }
 }
 LaunchedEffect(token,retry,stageRevision,rows!=null){
  if(rows==null || stageChanging)return@LaunchedEffect
  val revision=stageRevision
  while(true){
   val fresh=withContext(Dispatchers.IO){runCatching{Api.queue(token)}}
   if(revision!=stageRevision)return@LaunchedEffect
   stageRows=fresh.getOrNull()
   stageFailed=fresh.isFailure
   delay(if(stageRows.isNullOrEmpty())15000L else 5000L)
  }
 }
 NavDisplay(backStack=stack,onBack={if(stack.size>1)stack.removeAt(stack.lastIndex)},entryProvider={key->
 NavEntry(key){
 if(key is Int) MatchScreen(key,t){if(stack.size>1)stack.removeAt(stack.lastIndex)}
 else if(key is Programme) Watch(key,token,t,eco,saved[key.id],positions){if(stack.size>1)stack.removeAt(stack.lastIndex)}
 else Scaffold(bottomBar={NavigationBar{
 titles.forEachIndexed{i,label->NavigationBarItem(selected=tab==i,onClick={tab=i;query=""},icon={Icon(icons[i],null,Modifier.size(if(i==2)36.dp else 24.dp),tint=if(i==2)MaterialTheme.colorScheme.primary else LocalContentColor.current)},label={Text(label)})}
 }}){pad->
 LazyColumn(Modifier.padding(pad),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
 item { Text(titles[tab],style=MaterialTheme.typography.headlineLarge) }
 if(tab==4){
  if(error)item{Text(t("Modification refusée","Change failed","تعذر التعديل"))}
  if(plans.isNotEmpty())item{Text(t("Mon agenda","My agenda","جدولي"),style=MaterialTheme.typography.titleLarge)}
  items(plans,key={it.key}){entry->
   val status=when(entry.state){
    "review"->t("En attente de contrôle","Pending review","قيد المراجعة")
    "ready"->t("Disponible","Ready","جاهز")
    "withdrawn"->t("Retiré","Withdrawn","مسحوب")
    "recording"->t("En cours","Recording","تسجيل")
    "failed"->t("Échec","Failed","تعذر")
    else->if(clock>=entry.end)t("Terminé","Ended","انتهى") else t("Prévu","Scheduled","مجدول")
   }
   Text(Slot(entry.id,entry.title,entry.start,entry.end,false).label())
   Text((if(entry.kind=="record")t("Enregistrement","Recording","تسجيل") else t("Rappel","Reminder","تذكير"))+" · "+status)
   rows?.find{it.id==entry.replay&&it.until>clock}?.let{media->Button(onClick={stack.add(media)}){Text(t("Lire","Play","تشغيل"))}}
   TextButton(enabled=!busy,onClick={plan(entry.id,entry.kind,true)}){Text(t("Retirer","Remove","حذف"))}
  }
 }
 if(tab==4)item{ Row(verticalAlignment=Alignment.CenterVertically){Switch(eco,{eco=it});Text(t("Économie de données","Data saver","توفير البيانات"))}
 Updates(token,t)
 TextButton(onClick={setTheme((theme+1)%3)}){Text(listOf(t("Thème sombre","Dark theme","داكن"),t("Thème clair","Light theme","فاتح"),t("Thème système","System theme","النظام"))[theme])}
 gameLabels(t).forEachIndexed{i,label->TextButton(onClick={stack.add(i)}){Text(label+" · "+if(i==3)t("Solo ou duo","Solo or duo","فردي أو ثنائي") else t("Solo","Solo","فردي"))}}
 QuizDuel(token,t); Sudoku(t); Arcade(t); Dominos(t); Tournament(t); Button(onClick=exit){Text(t("Déconnexion","Sign out","خروج"))} }
 else {
 item { OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),singleLine=true,label={Text(t("Rechercher","Search","بحث"))}) }
 item { FilterChip(selected=only,onClick={only=!only},label={Text(t("Favoris","Favorites","المفضلة"))}) }
 if(error)item{Text(t("Modification refusée","Change failed","تعذر التعديل"))}
 if(tab==1)item{FilterChip(selected=offlineOnly,onClick={offlineOnly=!offlineOnly},label={Text(t("Hors connexion","Offline","دون اتصال"))})}
 val visible=rows.orEmpty().filter{(!only || it.id in favorites) && (tab!=1 || !offlineOnly || it.id in saved)}.available(tab,query,clock)
 when {
 failed->item{Button(onClick={retry++}){Text(t("Réessayer","Retry","إعادة المحاولة"))}}
 rows==null->item{LinearProgressIndicator()}
 visible.isEmpty()->item{Text(t("Aucun programme disponible","No programmes available","لا توجد برامج متاحة"))}
 else->items(visible,key={it.id}){p->Card(onClick={stack.add(p)},modifier=Modifier.fillMaxWidth()){
 Column(Modifier.padding(20.dp)){Text(p.kind.uppercase(),color=MaterialTheme.colorScheme.primary);Text(p.name,style=MaterialTheme.typography.titleLarge)
 if(p.kind=="replay"){
  if((positions[p.id]?:0)>0)Text(t("Reprendre","Resume","متابعة")+" · "+(positions.getValue(p.id)/1000)+" s")
  if(p.bytes>0 && p.hash.isNotBlank())TextButton(onClick={
   if(p.id in saved)saved.remove(p.id)?.delete()
   else if(p.id in tasks)tasks[p.id]?.cancel()
   else {
    val file=vault.file(p)
    val job=scope.launch(start=CoroutineStart.LAZY){
     try{
      download(p.url,p.bytes,p.hash,file)
      if(System.currentTimeMillis()<p.until)saved[p.id]=file else file.delete()
     }catch(e:CancellationException){file.delete();throw e}
     catch(e:Exception){file.delete();error=true}
     finally{tasks.remove(p.id)}
    }
    tasks[p.id]=job
    job.start()
   }
  }){Text(when(p.id){
    in saved->t("Supprimer la copie","Remove copy","حذف النسخة")
    in tasks->t("Annuler","Cancel","إلغاء")
    else->t("Télécharger hors ligne","Download offline","تنزيل دون اتصال")+" · "+p.bytes
  })}
 }
 guide[p.id]?.take(3)?.forEach{slot->
  Text("Douala · "+slot.label())
  if(slot.start>clock){
   val kinds=if(slot.recordable)listOf("reminder","record") else listOf("reminder")
   kinds.forEach{kind->
    val chosen=plans.any{it.id==slot.id&&it.kind==kind}
    FilterChip(selected=chosen,enabled=!busy,onClick={plan(slot.id,kind,chosen)},label={Text(if(kind=="record")t("Programmer","Schedule recording","جدولة التسجيل") else t("Rappel","Reminder","تذكير"))})
   }
  }
 }
 TextButton(enabled=!busy,onClick={favorite(p)}){Text((if(p.id in favorites)"♥ " else "♡ ")+t("Favori","Favorite","المفضلة"))}
 if(p.kind=="tv"){
  val queue=stageRows
  val entry=queue?.get(p.id)
  if(stageFailed)TextButton(enabled=!busy,onClick={stageRevision++}){
   Text(t("Revérifier la file","Check queue again","إعادة التحقق من قائمة الانتظار"))
  }
  if(entry?.canAccept==true)StageConsent(t,busy){stageAction(p.id,it)}
  if(entry?.accepted==true){
   if(entry.state=="waiting")Text(t("Accord enregistré · En attente","Consent recorded · Waiting","تمت الموافقة · في الانتظار"))
   else if(entry.muted)Text(t("Micro coupé en régie","Muted by studio","الاستوديو كتم الصوت"))
   else if(entry.allows(entry.video)&&p.open&&p.until>clock)GuestControls(token,p.id,entry.video,t,mediaRoom)
  }
  if(queue!=null && (p.open || entry!=null))TextButton(enabled=!busy,onClick={stageAction(p.id,if(entry!=null)StageAction.WITHDRAW else StageAction.REQUEST)}){
   Text(if(entry!=null)t("Retirer ma demande","Withdraw","سحب الطلب") else t("Demander la parole","Request to speak","طلب التحدث"))
  }
 }
}
 }}
 }
 }
 }
 }
 }
 })
}
@Composable fun Watch(p:Programme,token:String,t:TranslateTV,eco:Boolean,file:java.io.File?,positions:MutableMap<String,Long>,close:()->Unit){
 val context=LocalContext.current
 val player=remember(p){ExoPlayer.Builder(context).build()}
 DisposableEffect(player){onDispose{if(p.kind=="replay")positions[p.id]=resumePoint(player.currentPosition,player.duration);player.release()}}
 LaunchedEffect(player){
 val remaining=p.until-System.currentTimeMillis()
 if(remaining>0){
 if(eco)player.trackSelectionParameters=player.trackSelectionParameters.buildUpon().setMaxVideoSize(854,480).setMaxVideoBitrate(700000).build()
 player.setMediaItem(if(file!=null)MediaItem.fromUri(android.net.Uri.fromFile(file)) else MediaItem.fromUri(p.url))
 if(p.kind=="replay")positions[p.id]?.let{player.seekTo(it)}
 player.prepare()
 player.play()
 delay(remaining)
 }
 player.stop()
 close()
 }
 var chat by remember{mutableStateOf(false)}
 Column(Modifier.fillMaxSize()) { TextButton(onClick=close){Text("×  "+p.name)}
 if(p.kind=="tv"&&p.open)TextButton(onClick={chat=!chat}){Text(if(chat)t("Masquer le chat","Hide chat","إخفاء الدردشة") else t("Discussion en direct","Live chat","الدردشة المباشرة"))}
 AndroidView(factory={PlayerView(it).apply{this.player=player}},modifier=Modifier.fillMaxWidth().weight(if(chat)0.4f else 1f))
 if(chat)Box(Modifier.weight(0.6f)){LivePanel(token,p.id,t)}
 }
}