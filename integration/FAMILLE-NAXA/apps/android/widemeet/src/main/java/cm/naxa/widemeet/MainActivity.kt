package cm.naxa.widemeet

import android.os.Bundle
import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import android.os.SystemClock
import cm.naxa.widemeet.auth.*

private val Green=Color(0xFF017F42);private val Yellow=Color(0xFFFCC102)
private val White=Color(0xFFFFFFFF);private val Black=Color(0xFF121714)
private val Blue=Color(0xFF29B9FF);private val Orange=Color(0xFFFF9A24)
private val Red=Color(0xFFE43636);private val Deep=Color(0xFF013F22)
private val tabs=listOf("Accueil","Agenda","Chat","Archives","Profil")
private val tabsEn=listOf("Home","Calendar","Chat","Archives","Profile")
private val symbols=listOf("⌂","▦","◉","▤","○")
private fun searchKey(value: String): String =
    java.text.Normalizer.normalize(value.trim(), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").lowercase(java.util.Locale.ROOT)

private val menuFr=listOf("Contacts et favoris","Actualités","Équipe","Réunions simultanées","Statistiques","Votes et enquêtes","Décisions et tâches","Abonnements","Sécurité","Livechat et support","FAQ","Langue","Apparence","Paramètres","WideMeet Connect","Transcription et IA","Traduction et écoute")
private val menuEn=listOf("Contacts and favorites","News","Team","Concurrent meetings","Statistics","Polls and surveys","Decisions and tasks","Subscriptions","Security","Live chat and support","FAQ","Language","Appearance","Settings","WideMeet Connect","Transcription and AI","Translation and listening")

class MainActivity:ComponentActivity(){
 private var pendingNotice by mutableStateOf<String?>(null)
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  if(savedInstanceState==null)pendingNotice=noticeFromTap(this,intent)
  window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
  enableEdgeToEdge()
  setContent{WideMeetRoot(pendingNotice){if(it==pendingNotice)pendingNotice=null}}
 }
 override fun onNewIntent(next:android.content.Intent){
  super.onNewIntent(next)
  pendingNotice=noticeFromTap(this,next)
 }
}

@Composable private fun WideMeetRoot(pendingNotice:String?,consumeNotice:(String)->Unit){
 val context=LocalContext.current
 val gateway=remember{AuthGateway(context,BuildConfig.WIDEMEET_AUTH_URL)}
 val roomGateway=remember{RoomGateway(BuildConfig.WIDEMEET_AUTH_URL)}
 var session by remember{mutableStateOf<Session?>(null)}
 var signIn by remember{mutableStateOf(false)}
 var locked by remember{mutableStateOf(gateway.hasRememberedSession())}
 var renewing by remember{mutableStateOf(false)}
 var logoutError by remember{mutableStateOf(false)}
 var switchError by remember{mutableStateOf(false)}
 var switching by remember{mutableStateOf(false)}
 var switchDialog by remember{mutableStateOf(false)}
 val coroutineScope=rememberCoroutineScope()
 val current=session?.let{activeWorkspace(it,System.currentTimeMillis(),SystemClock.elapsedRealtime())}
 LaunchedEffect(session?.accessToken,current?.kind,switching){val s=session?:return@LaunchedEffect;if(current?.kind!="enterprise"||s.requirePasswordChange||switching)return@LaunchedEffect;val activity=generateSequence(context){(it as? android.content.ContextWrapper)?.baseContext?.takeIf{base->base!==it}}.filterIsInstance<ComponentActivity>().firstOrNull()?:return@LaunchedEffect;while(true){if(activity.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)){try{gateway.identity(s,"center-presence-beat",org.json.JSONObject())}catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:Exception){/* Presence is optional; do not disrupt the session. */}};delay(30000)}}
 val prefs=remember{context.getSharedPreferences("widemeet.appearance.v1",Context.MODE_PRIVATE)}
 var dark by rememberSaveable{mutableStateOf(prefs.getBoolean("dark",false))}
 var english by rememberSaveable{mutableStateOf(prefs.getBoolean("english",false))}
 var motion by rememberSaveable{mutableStateOf(prefs.getBoolean("motion",true))}
 var tab by rememberSaveable{mutableIntStateOf(0)}
 var requestedMeeting by remember(session?.memberId,session?.activeWorkspaceId,session?.deviceId){mutableStateOf<String?>(null)}
 var detail by rememberSaveable{mutableStateOf("")}
 val mailDesk=remember(session?.memberId,session?.activeWorkspaceId,session?.deviceId){MailDesk()}
 val tabHistory=remember(session?.memberId,session?.activeWorkspaceId,session?.deviceId){mutableMapOf<Int,String>()}
 val savedScroll=remember(session?.memberId,session?.activeWorkspaceId,session?.deviceId){
  mutableMapOf<Pair<Int,String>,androidx.compose.foundation.ScrollState>()
 }
 fun selectTab(destination:Int){
  if(tab==destination){tabHistory.remove(tab);detail="";return}
  tabHistory[tab]=detail
  tab=destination
  detail=tabHistory.remove(destination).orEmpty()
 }
 var menu by rememberSaveable{mutableStateOf(false)}
 var tour by rememberSaveable{mutableIntStateOf(-1)}
 LaunchedEffect(session,switching){while(session!=null){val s=session?:break;if(!validLease(s,System.currentTimeMillis(),SystemClock.elapsedRealtime())){session=null;gateway.clearLocalSession();break};if(!switching&&!s.requirePasswordChange&&gateway.canRefresh()&&s.expiresAt-System.currentTimeMillis()<=60000){renewing=true;try{session=gateway.refresh(s)}catch(e:kotlinx.coroutines.CancellationException){throw e}catch(e:Exception){session=null;locked=gateway.hasRememberedSession();signIn=!locked;detail="";tab=0}finally{renewing=false};break};delay(1000)}}
 // A tap carries only a notice ID. Resolve its current meeting under the authenticated lease.
 val latestNotice by rememberUpdatedState(pendingNotice)
 val latestActor by rememberUpdatedState(session)
 LaunchedEffect(pendingNotice,session,current?.id,locked,signIn,switching,renewing) {
  val id=pendingNotice ?: return@LaunchedEffect
  val actor=session ?: return@LaunchedEffect
  if(locked || signIn || renewing)return@LaunchedEffect
  if(switching || current==null || actor.requirePasswordChange) {
   consumeNotice(id)
   return@LaunchedEffect
  }
  try {
   val meeting=resolveTappedMeeting(id,actor,roomGateway::request) {
    latestNotice==id && latestActor===actor && !switching && !locked &&
     noticeTapAllowed(context,actor)
   }
   if(meeting!=null && latestNotice==id && latestActor===actor) {
    requestedMeeting=meeting
    menu=false
    detail=""
    tab=1
   }
  }finally{consumeNotice(id)}
 }
 // A committed system return closes the current native screen, not the whole activity.
 BackHandler(enabled=!locked&&!switching&&!renewing&&(signIn||detail.isNotEmpty()||tab!=0)){
  when {
   signIn->signIn=false
   detail.isNotEmpty()->detail=""
   else->tab=0
  }
 }
 var pulse by remember{mutableIntStateOf(0)}
 val alpha=remember{Animatable(0f)}
 val startup=remember{Animatable(0f)}
 val systemMotion=Settings.Global.getFloat(context.contentResolver,Settings.Global.ANIMATOR_DURATION_SCALE,1f)>0f
 val animate=motion&&systemMotion
 LaunchedEffect(dark,english,motion){prefs.edit().putBoolean("dark",dark).putBoolean("english",english).putBoolean("motion",motion).apply()}
 LaunchedEffect(animate){if(animate){startup.snapTo(.6f);startup.animateTo(0f,tween(1200))}else startup.snapTo(0f)}
 LaunchedEffect(pulse,animate){if(pulse>0&&animate){alpha.snapTo(.5f);alpha.animateTo(0f,tween(1700))}else alpha.snapTo(0f)}
 fun changeWorkspace(id:String){val s=session?:return;if(switching||renewing||id==s.activeWorkspaceId)return;switching=true;switchDialog=false;switchError=false;coroutineScope.launch{try{session=gateway.switchWorkspace(s,id);detail="";tab=0}catch(e:kotlinx.coroutines.CancellationException){throw e}catch(e:Exception){session=null;detail="";tab=0;switchError=true}finally{switching=false}}}
 fun logout(){if(switching||renewing)return;val s=session?:return;session=null;logoutError=false;coroutineScope.launch{try{gateway.logout(s)}catch(e:Exception){logoutError=true}}}
 fun toggle(){if(!dark&&animate)pulse++ else pulse=0;dark=!dark}
 fun tr(fr:String,en:String)=if(english)en else fr
 val labels=if(english)tabsEn else tabs
 val menuLabels=if(english)menuEn else menuFr
 val colors=if(dark)darkColorScheme(primary=Green,onPrimary=Black,secondary=Yellow,onSecondary=Black,background=Color(0xFF101611),surface=Color(0xFF1A241C),onSurface=White,onBackground=White,error=Color(0xFFFF7777)) else lightColorScheme(primary=Deep,onPrimary=White,secondary=Yellow,onSecondary=Black,background=Color(0xFFFCFCFD),surface=White,onSurface=Black,onBackground=Black,error=Color(0xFFC02626))
 val unavailable=tr("Cet espace sera disponible à la connexion de votre compte.","This area will be available when your account is connected.")
 MaterialTheme(colorScheme=colors){
 Box(Modifier.fillMaxSize()){
 if(signIn)WideMeetSignInBackground(Modifier.matchParentSize())
 Scaffold(containerColor=if(signIn)Color.Transparent else colors.background,contentWindowInsets=WindowInsets.safeDrawing,topBar={
 Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
  if(!signIn)IconButton(onClick={menu=true},modifier=Modifier.testTag("wm-menu").semantics{contentDescription=tr("Options","Options")}){
   val ink=colors.onSurface
   Canvas(Modifier.size(24.dp)){
    drawLine(ink,Offset(0f,size.height*.33f),Offset(size.width,size.height*.33f),strokeWidth=2.dp.toPx())
    drawLine(ink,Offset(0f,size.height*.67f),Offset(size.width*.62f,size.height*.67f),strokeWidth=2.dp.toPx())
   }
  }
  if(!signIn)Surface(color=White,shape=MaterialTheme.shapes.medium,modifier=Modifier.weight(1f)){Image(painterResource(R.drawable.widemeet_logo),contentDescription="WideMeet",modifier=Modifier.height(44.dp).padding(6.dp))}else Spacer(Modifier.weight(1f))
  if(signIn)Surface(color=colors.surface,shape=MaterialTheme.shapes.medium){Row{listOf(false,true).forEach{en->TextButton(onClick={english=en},colors=ButtonDefaults.textButtonColors(containerColor=if(english==en)colors.primary else Color.Transparent,contentColor=if(english==en)colors.onPrimary else colors.onSurface),modifier=Modifier.testTag(if(en)"wm-auth-en" else "wm-auth-fr").semantics{contentDescription=if(en)"English" else "Français";selected=english==en}){Text(if(en)"EN" else "FR")}}}}
  TextButton(onClick={toggle()},colors=if(signIn)ButtonDefaults.textButtonColors(containerColor=colors.surface,contentColor=colors.onSurface)else ButtonDefaults.textButtonColors(),modifier=Modifier.testTag("wm-theme").semantics{contentDescription=tr(if(dark)"Mode clair" else "Mode nuit",if(dark)"Light mode" else "Dark mode")}){Text(if(dark)"☀" else "☾",fontSize=22.sp)}
  if(!signIn && current!=null && !locked){
   var shortcuts by remember(current.id){mutableStateOf(false)}
   Box{
    IconButton(onClick={shortcuts=true},modifier=Modifier.semantics{contentDescription=tr("Raccourcis","Shortcuts")}){Text("⋮",fontSize=24.sp)}
    DropdownMenu(expanded=shortcuts,onDismissRequest={shortcuts=false}){
     if(current.kind=="enterprise")DropdownMenuItem(text={Text(tr("Courrier et documents","Mail and documents"))},onClick={shortcuts=false;detail="work-mail"})
     DropdownMenuItem(text={Text(menuLabels[9])},onClick={shortcuts=false;detail=menuLabels[9]})
     DropdownMenuItem(text={Text(menuLabels[13])},onClick={shortcuts=false;detail=menuLabels[13]})
    }
   }
  }
 }
 },bottomBar={if(!signIn)NavigationBar{labels.forEachIndexed{i,l->NavigationBarItem(modifier=Modifier.testTag("wm-tab-$i"),selected=tab==i&&detail.isEmpty(),onClick={selectTab(i)},icon={Box(Modifier.size(32.dp),contentAlignment=Alignment.Center){if(i==2)ChatTabIcon(dark,tab==i&&detail.isEmpty()) else Text(symbols[i],fontSize=22.sp)}},label={Text(l,fontSize=11.sp)},colors=NavigationBarItemDefaults.colors(indicatorColor=Color.Transparent,selectedIconColor=if(dark)Color(0xFF70D891) else Green,selectedTextColor=colors.onSurface))}}}){padding->
 Box(Modifier.fillMaxSize().padding(padding)){
 val contentScroll=if(session!=null && !signIn && !locked) {
  savedScroll.getOrPut(tab to detail){androidx.compose.foundation.ScrollState(0)}
 }else key(signIn){rememberScrollState()}
 Column(Modifier.fillMaxSize().verticalScroll(contentScroll).padding(16.dp),verticalArrangement=if(signIn)Arrangement.spacedBy(14.dp,Alignment.CenterVertically)else Arrangement.spacedBy(14.dp)){
 if(switchError)Text(tr("Changement d’espace non confirmé. Reconnectez-vous.","Workspace switch unconfirmed. Sign in again."),color=MaterialTheme.colorScheme.error)
 if(logoutError)Text(tr("Déconnexion locale effectuée ; révocation distante non confirmée.","Local sign-out completed; remote revocation unconfirmed."),color=MaterialTheme.colorScheme.error)
 if(locked){UnlockRemembered(english,gateway,{session=it;locked=false;signIn=false;tab=0;detail=""},{locked=false;signIn=true;detail=""})}
 else if(signIn){Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.TopCenter){Box(Modifier.widthIn(max=440.dp).fillMaxWidth()){SignIn(english,BuildConfig.WIDEMEET_AUTH_URL.isNotBlank(),gateway,{session=it;signIn=false;tab=0;detail=""},{signIn=false})}}}
 else if(session?.requirePasswordChange==true){val s=session!!;key(s.deviceId){ChangePassword(english,gateway,s,{session=null;signIn=true;detail=""},{logout()})}}
 else if(current!=null&&session!=null&&(detail in listOf("Nouvelle réunion","New meeting","Programmer","Schedule","Rejoindre","Join")||tab==1&&detail.isEmpty())){
 val s=session!!
 if(detail.isNotEmpty())TextButton(onClick={detail=""}){Text(tr("← Retour","← Back"))}
 key(s.memberId,s.deviceId,s.activeWorkspaceId,detail,tab){RoomPanel(english,roomGateway,s,current,detail in listOf("Nouvelle réunion","New meeting","Programmer","Schedule"),chatGateway=gateway,requestedMeeting=requestedMeeting,onMeetingConsumed={requestedMeeting=null})}
 }
 else if(current?.kind=="enterprise"&&session!=null&&detail=="work-mail"){
  val s=session!!
  key(s.memberId,s.deviceId,s.activeWorkspaceId,s.accessToken,"work-mail"){
   ProfessionalMail(english,gateway,s,mailDesk,close={detail=""})
  }
 }
 else if(current!=null&&session!=null&&detail in listOf("Messages privés","Private messages")){val s=session!!;Text(detail,style=MaterialTheme.typography.headlineMedium);key(s.memberId,s.deviceId,s.activeWorkspaceId,"direct-chat"){WorkspaceChat(english,gateway,s){detail="";tab=2}}}
 else if(current!=null&&session!=null&&(detail in listOf(menuFr[3],menuEn[3],menuFr[4],menuEn[4],menuFr[5],menuEn[5])||tab==2&&detail.isEmpty())){val s=session!!;val center=when(detail){menuFr[3],menuEn[3]->"rooms";menuFr[4],menuEn[4]->"statistics";menuFr[5],menuEn[5]->"polls";else->"chat"};Text(if(detail.isNotEmpty())detail else labels[2],style=MaterialTheme.typography.headlineMedium);TextButton(onClick={detail="";tab=0}){Text(tr("Retour","Back"))};if(center=="chat"&&current.kind=="enterprise")Button(onClick={detail=tr("Messages privés","Private messages")}){Text(tr("Messages privés","Private messages"))};if(center=="chat"&&current.kind=="enterprise")OutlinedButton(onClick={detail="work-mail"},modifier=Modifier.testTag("wm-mail")){Text(tr("Courrier et documents","Mail and documents"))};if(center=="statistics"&&current.kind=="enterprise"&&current.role in setOf("promoteur","manager"))key(s.memberId,s.deviceId,s.activeWorkspaceId,"statistics"){WorkspaceStatistics(english,gateway,s)};key(s.memberId,s.deviceId,s.activeWorkspaceId,center){RoomPanel(english,roomGateway,s,current,center=center,chatGateway=gateway)}}
 else if(current!=null&&session!=null&&current.kind=="enterprise"&&detail in listOf("Actualités","News","company-announcements")){val ss=session!!;TextButton(onClick={detail=""}){Text(tr("Retour","Back"))};key(ss.memberId,ss.deviceId,ss.activeWorkspaceId,detail){CompanyFeed(english,gateway,ss,initialKind=if(detail=="company-announcements")"announcement" else "news")};TextButton(onClick={detail="company-admin"}){Text(tr("Collaborateurs et invitations","Members and invitations"))}}
 else if(current!=null&&session!=null&&detail in (menuFr.take(3)+menuEn.take(3)+listOf(menuFr[7],menuEn[7],menuFr[8],menuEn[8],"company-admin"))){val s=session!!;val mode=when(detail){menuFr[0],menuEn[0]->"contacts";menuFr[1],menuEn[1],"company-admin"->"company";menuFr[2],menuEn[2]->"team";menuFr[8],menuEn[8]->"security";else->"billing"};TextButton(onClick={detail=""}){Text(tr("← Retour","← Back"))};key(s.memberId,s.deviceId,s.activeWorkspaceId,mode){IdentityPanel(english,gateway,s,mode)}}
 else if(current!=null&&session!=null&&detail in listOf(menuFr[6],menuEn[6])&&BuildConfig.WIDEMEET_MINUTES_ENABLED){val s=session!!;TextButton(onClick={detail=""}){Text(tr("Retour","Back"))};key(s.memberId,s.deviceId,s.activeWorkspaceId,"tasks"){TasksPanel(english,roomGateway,s)}}
 else if(current!=null&&session!=null&&(tab==3&&detail.isEmpty()||detail in listOf("Mes rapports","My reports"))&&BuildConfig.WIDEMEET_MINUTES_ENABLED){val s=session!!;if(detail.isNotEmpty()){Text(detail,style=MaterialTheme.typography.headlineMedium);TextButton(onClick={detail=""}){Text(tr("Retour","Back"))};Text(tr("Sélectionnez une réunion autorisée pour consulter et exporter ses documents.","Select an authorized meeting to view and export its documents."))};key(s.memberId,s.deviceId,s.activeWorkspaceId,"minutes"){MinutesPanel(english,roomGateway,s)}}
 else if(current!=null&&session!=null&&tab==4&&detail.isEmpty()){val s=session!!;key(s.memberId,s.deviceId,s.activeWorkspaceId,"profile"){IdentityPanel(english,gateway,s,"profile",{english=it})}}
 else if(current!=null&&session!=null&&detail in listOf(menuFr[11],menuEn[11],menuFr[16],menuEn[16])){val s=session!!;Text(detail,style=MaterialTheme.typography.headlineMedium);TextButton(onClick={detail=""}){Text(tr("Retour","Back"))};key(s.memberId,s.deviceId,"language"){LanguageCenter(english,gateway,s,{english=it},{tab=3;detail=""})}}
 else if(detail in (listOf(menuFr[9],menuEn[9],menuFr[10],menuEn[10])+menuFr.drop(14)+menuEn.drop(14))){TextButton(onClick={detail=""},modifier=Modifier.testTag("wm-help-route-back")){Text(tr("Retour","Back"))};Text(detail,style=MaterialTheme.typography.headlineMedium);val mode=when(detail){menuFr[9],menuEn[9]->"support";menuFr[10],menuEn[10]->"faq";menuFr[14],menuEn[14]->"connect";menuFr[15],menuEn[15]->"transcription";else->"translation"};if(mode=="transcription"&&current!=null&&session!=null){val s=session!!;key(s.memberId,s.deviceId,s.activeWorkspaceId,"transcription"){TranscriptionPanel(english,roomGateway,s,onArchives={tab=3;detail=""})}}else if(mode=="support"&&current!=null&&session!=null){val s=session!!;key(s.memberId,s.deviceId,s.activeWorkspaceId,"support"){SupportCenter(english,gateway,s){detail=menuLabels[10]}}}else HelpCenter(english,mode,current!=null,{key->when(key){"faq"->detail=menuLabels[10];"support"->detail=menuLabels[9];"security"->detail=menuLabels[8];"language"->detail=menuLabels[11];"archives"->{tab=3;detail=""};"agenda"->{tab=1;detail=""};"profile"->{tab=4;detail=""};"signin"->{signIn=true;detail=""}}})}
 else if(detail.isNotEmpty()){TextButton(onClick={detail=""}){Text(tr("← Retour","← Back"))};Text(detail,style=MaterialTheme.typography.headlineMedium)
 if(detail in listOf(menuFr[11],menuFr[12],menuFr[13],menuEn[11],menuEn[12],menuEn[13])){Button(onClick={toggle()}){Text(if(dark)tr("Mode clair","Light mode")else tr("Mode nuit","Dark mode"))};Button(onClick={english=!english;detail=""},modifier=Modifier.testTag("wm-language")){Text(if(english)"Français"else "English")};Row(verticalAlignment=Alignment.CenterVertically){Switch(checked=motion,onCheckedChange={motion=it},modifier=Modifier.testTag("wm-motion"));Text("Animations")}}else {val photo=when(detail){tr("Nouvelle réunion","New meeting")->"meeting";tr("Programmer","Schedule")->"schedule";tr("Rejoindre","Join")->"join";tr("Mes rapports","My reports")->"report";else->null};if(photo!=null)WideMeetPhoto(photo,animate,180.dp);Text(unavailable)}
 }else if(tab==0){
 if(current!=null&&session!=null){val s=session!!;key(s.memberId,s.deviceId,s.activeWorkspaceId,"v2-home"){IdentityPanel(english,gateway,s,"dashboard")};Text(current.name,style=MaterialTheme.typography.bodySmall);Button(onClick={detail=tr("Nouvelle réunion","New meeting")},modifier=Modifier.fillMaxWidth().heightIn(min=88.dp),colors=ButtonDefaults.buttonColors(containerColor=Green,contentColor=White)){Text(tr("Nouvelle réunion","New meeting"),style=MaterialTheme.typography.titleLarge)};Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){OutlinedButton(onClick={detail=tr("Rejoindre","Join")},modifier=Modifier.weight(1f)){Text(tr("Rejoindre","Join"))};OutlinedButton(onClick={detail=tr("Programmer","Schedule")},modifier=Modifier.weight(1f)){Text(tr("Programmer","Schedule"))}};TextButton(onClick={detail=tr("Mes rapports","My reports")}){Text(tr("Mes rapports","My reports"))};if(current.kind=="enterprise")TextButton(onClick={detail=tr("Actualités","News")}){Text(tr("Actualités","News"))};if(current.kind=="enterprise")TextButton(onClick={detail=menuLabels[0]}){Text(tr("Annuaire professionnel","Professional directory"))};if(current.kind=="enterprise")TextButton(onClick={detail="work-mail"}){Text(tr("Courrier et documents","Mail and documents"))};if(s.workspaces.size>1)TextButton(enabled=!switching,onClick={switchDialog=true}){Text(tr("Changer d’espace","Switch workspace"))}}else{
 Card(colors=CardDefaults.cardColors(containerColor=Deep,contentColor=White),modifier=Modifier.fillMaxWidth()){
 Column(Modifier.padding(24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
 Text(tr("Vos réunions, sans frontières.","Your meetings, without borders."),style=MaterialTheme.typography.headlineMedium)
 if(current!=null){Text(current.name);if((session?.workspaces?.size?:0)>1)Button(enabled=!switching,onClick={switchDialog=true}){Text(tr("Changer d’espace","Switch workspace"))}}else Button(onClick={signIn=true},modifier=Modifier.testTag("wm-login")){Text(tr("Se connecter","Sign in"))}
 Text(tr("Découvrez votre espace","Discover your workspace"))
 WideMeetPhoto("home",animate,180.dp)
 Button(onClick={tour=0},modifier=Modifier.testTag("wm-tour"),colors=ButtonDefaults.buttonColors(containerColor=Yellow,contentColor=Black)){Text(tr("Découvrez WideMeet","Discover WideMeet"))}
 }}
 val actions=listOf(tr("Nouvelle réunion","New meeting"),tr("Programmer","Schedule"),tr("Rejoindre","Join"),tr("Mes rapports","My reports"))
 val marks=listOf("＋","▦","↗","▤");val accents=listOf(Green,Yellow,Blue,Orange)
 for(row in 0..1){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){for(col in 0..1){val i=row*2+col
 Card(onClick={detail=actions[i]},modifier=Modifier.weight(1f).heightIn(min=110.dp)){
 Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Surface(color=accents[i],shape=MaterialTheme.shapes.medium){Text(marks[i],color=Black,fontSize=23.sp,modifier=Modifier.padding(8.dp))};Text(actions[i],style=MaterialTheme.typography.titleMedium);WideMeetPhoto(listOf("meeting","schedule","join","report")[i],animate,88.dp)}
 }}}}
 }
 if(current!=null&&session!=null&&BuildConfig.WIDEMEET_PUSH_ENABLED){val s=session!!;key(s.memberId,s.activeWorkspaceId,s.deviceId,"push"){PushPreferences(english,gateway,s)}}
 if(current!=null&&session!=null&&BuildConfig.WIDEMEET_NOTICES_ENABLED){val s=session!!;key(s.memberId,s.deviceId,s.activeWorkspaceId,"notices"){NoticeInbox(english,roomGateway,s,onMeeting={id->requestedMeeting=id;tab=1;detail=""}){kind->when{kind.startsWith("task_")->detail=menuLabels[6];kind=="minutes_published"->{tab=3;detail=""};kind=="periodic_report"->detail=menuLabels[4];kind=="subscription_expiring"->detail=menuLabels[7];kind=="company_news"->detail=tr("Actualités","News");kind=="company_announcement"->detail="company-announcements";else->{tab=1;detail=""}}}}}
 if(current==null||session==null)Card(Modifier.fillMaxWidth()){Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text(labels[1],style=MaterialTheme.typography.titleLarge);Text(unavailable)}}
 }else{Text(labels[tab],style=MaterialTheme.typography.headlineMedium);Card(Modifier.fillMaxWidth()){Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){WideMeetPhoto(listOf("home","schedule","join","archive","signin")[tab],animate,170.dp);Text(unavailable);if(tab==4){TextButton(onClick={detail=menuLabels[13]}){Text(menuLabels[13])};TextButton(onClick={detail=menuLabels[9]}){Text(menuLabels[9])}}}}}
 }
 if(!signIn&&(alpha.value>0f||startup.value>0f))Box(Modifier.matchParentSize().background(Brush.radialGradient(listOf(Yellow.copy(alpha=maxOf(alpha.value,startup.value)),Color.Transparent),center=Offset(0f,0f),radius=700f)))
 }
 }
 }
 if(switchDialog)AlertDialog(onDismissRequest={switchDialog=false},title={Text(tr("Changer d’espace","Switch workspace"))},text={Column{session?.workspaces?.forEach{w->TextButton(enabled=!switching&&w.id!=session?.activeWorkspaceId,onClick={changeWorkspace(w.id)}){Text(w.name)}}}},confirmButton={TextButton(onClick={switchDialog=false}){Text(tr("Fermer","Close"))}})
 if(menu) {
 var filter by rememberSaveable { mutableStateOf("") }
 val needle=searchKey(filter)
 val options=menuLabels.filterIndexed { idx, label ->
   (idx!=7 || session?.let{s->mayPay(s,System.currentTimeMillis(),SystemClock.elapsedRealtime())}==true) &&
    searchKey(label).contains(needle)
 }
 AlertDialog(onDismissRequest={menu=false},title={Text(tr("Options","Options"))},text={Column(Modifier.heightIn(max=450.dp).verticalScroll(rememberScrollState())){OutlinedTextField(filter,{filter=it},singleLine=true,label={Text(tr("Rechercher une option","Search options"))},modifier=Modifier.fillMaxWidth().testTag("wm-find"),trailingIcon={if(filter.isNotEmpty()) TextButton(modifier=Modifier.testTag("wm-clear"),onClick={filter=""}){Text(tr("Effacer","Clear"))}}); if(needle.isEmpty()){if(session!=null)TextButton(onClick={menu=false;logout()}){Text(tr("Se déconnecter","Sign out"))}else TextButton(onClick={menu=false;signIn=true}){Text(tr("Se connecter","Sign in"))};};if(options.isEmpty()) Text(tr("Aucune option trouvée","No matching option"),modifier=Modifier.testTag("wm-empty"));options.forEach{item->TextButton(onClick={detail=item;menu=false},modifier=Modifier.fillMaxWidth().testTag("wm-menu-item-"+menuLabels.indexOf(item))){Text(item)}}}},confirmButton={TextButton(onClick={menu=false}){Text(tr("Fermer","Close"))}})
 }
 if(tour>=0)AlertDialog(onDismissRequest={tour=-1},title={Text("${tour+1}/5 — ${labels[tour]}")},text={Column(verticalArrangement=Arrangement.spacedBy(10.dp)){WideMeetPhoto(listOf("home","schedule","join","archive","signin")[tour],animate,140.dp);Text(unavailable)}},confirmButton={TextButton(onClick={if(tour==4){prefs.edit().putBoolean("discovered",true).apply();tour=-1}else tour++}){Text(if(tour==4)tr("Terminer","Done")else tr("Suivant","Next"))}},dismissButton={TextButton(onClick={tour=-1}){Text(tr("Fermer","Close"))}})
 }
}

@Composable private fun ChatTabIcon(dark:Boolean,active:Boolean){
 val fill=if(dark)Color(0xFF70D891) else Deep
 val ink=if(dark)Black else White
 Canvas(Modifier.size(32.dp).testTag("wm-chat-icon")){
  val d=size.minDimension
  drawCircle(fill,d*.47f)
  drawRoundRect(ink,Offset(d*.22f,d*.28f),Size(d*.56f,d*.38f),CornerRadius(d*.1f,d*.1f))
  drawPath(Path().apply{
   moveTo(d*.32f,d*.63f)
   lineTo(d*.32f,d*.77f)
   lineTo(d*.5f,d*.63f)
   close()
  },ink)
  for(x in listOf(.36f,.5f,.64f))drawCircle(fill,d*.04f,Offset(d*x,d*.47f))
  if(active)drawCircle(ink,d*.42f,style=Stroke(width=d*.04f))
 }
}

