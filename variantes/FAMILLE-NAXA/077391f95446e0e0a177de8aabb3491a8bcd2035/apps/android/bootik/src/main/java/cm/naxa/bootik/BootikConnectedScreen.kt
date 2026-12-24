package cm.naxa.bootik
import android.os.Build
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.CancellationSignal
import android.hardware.biometrics.BiometricPrompt
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.launch
import org.json.JSONObject

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable fun BootikConnectedScreen(api:BootikApi,offline:BootikScopedDao,onBack:()->Unit){
 val context=LocalContext.current
 val connectivity=remember(context){context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as ConnectivityManager}
 fun online():Boolean=connectivity.getNetworkCapabilities(connectivity.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)==true
 var networkOnline by remember{mutableStateOf(online())}
 LaunchedEffect(connectivity){while(true){networkOnline=online();kotlinx.coroutines.delay(2000)}}
 val scope=rememberCoroutineScope()
 val vault=remember{SessionVault(context.applicationContext)}
 val pinManager=remember{LocalAccessPinManager(context.applicationContext)}
 val biometricPrefs=remember{context.getSharedPreferences("bootik_biometric_optin",0)}
 val localePrefs=remember{context.getSharedPreferences("bootik_login_locale",0)}
 var locale by remember{mutableStateOf(localePrefs.getString("locale","fr")?:"fr")}
 fun tr(fr:String,en:String,ff:String)=when(locale){"en"->en;"ff-CM"->ff;else->fr}
 var identifier by remember{mutableStateOf("")};var password by remember{mutableStateOf("")}
 var session by remember{mutableStateOf<BootikSession?>(null)};var site by remember{mutableStateOf("")}
 var message by remember{mutableStateOf("")};var busy by remember{mutableStateOf(false)}
 var firstUseDone by remember{mutableStateOf(false)};var showPassword by remember{mutableStateOf(false)}
 var rememberDevice by remember{mutableStateOf(false)}
 var savedToken by remember{mutableStateOf(vault.loadRefreshToken())}
 var unlocked by remember{mutableStateOf<String?>(null)}
 var pin by remember{mutableStateOf("")};var confirmation by remember{mutableStateOf("")}
 var universe by remember{mutableStateOf("retailer")};var plan by remember{mutableStateOf("access")}
 var setupIdentifier by remember{mutableStateOf("")};var changing by remember{mutableStateOf(false)};var currentPw by remember{mutableStateOf("")};var newPw by remember{mutableStateOf("")};var confirmPw by remember{mutableStateOf("")}
 var biometricSignal by remember{mutableStateOf<CancellationSignal?>(null)}
 val memberKey=session?.let{it.organization+":"+it.member}
 DisposableEffect(context){
  val lifecycle=(context as? ComponentActivity)?.lifecycle
  val observer=LifecycleEventObserver{_,event->if(event==Lifecycle.Event.ON_STOP){unlocked=null;pin="";confirmation="";biometricSignal?.cancel();biometricSignal=null}}
  lifecycle?.addObserver(observer)
  onDispose{lifecycle?.removeObserver(observer);biometricSignal?.cancel()}
 }
 fun task(block:suspend ()->Unit){if(busy)return;busy=true;scope.launch{try{block()}catch(e:kotlinx.coroutines.CancellationException){throw e}catch(e:Exception){message="Opération refusée ou indisponible"}finally{busy=false}}}
 fun establish(s:BootikSession){firstUseDone=false;session=s;site=s.sites.first().id;unlocked=null;pin="";confirmation="";message="Session confirmée. Déverrouillez avec votre PIN."}
 fun unlock(s:BootikSession,key:String){require(s.expiresAt>System.currentTimeMillis());s.refreshToken?.let{vault.save(it);savedToken=it};unlocked=key;pin="";confirmation="";message="Accès local déverrouillé"}
 var restoredPath by rememberSaveable{mutableStateOf(arrayListOf<String>())}
 fun signOut(s:BootikSession){task{try{api.logout(s);message="Session révoquée"}finally{vault.clear();savedToken=null;session=null;restoredPath=arrayListOf();unlocked=null;site="";password="";pin="";confirmation=""}}}

 val focus=LocalFocusManager.current
 val current=session
 val workspaceReady=current!=null&&!current.requirePasswordChange&&!changing&&firstUseDone&&unlocked==memberKey&&memberKey!=null
 val role=current?.role.orEmpty()
 val fn=current?.functionCode
 val navScope=if(current==null)"" else listOf(current.organization,current.member,site,role,fn.orEmpty()).joinToString(""){it.length.toString()+"#"+it}
 val history=remember(navScope){BootikHistory(role,fn).apply{resumeBootikPath(this,navScope,restoredPath)}}
 val launchActivity=context as? ComponentActivity
 LaunchedEffect(workspaceReady,navScope){
  if(workspaceReady){
   val intent=launchActivity?.intent
   intent?.getStringExtra("cm.naxa.bootik.destination")?.let{target->
    intent.removeExtra("cm.naxa.bootik.destination")
    history.enter(target)
   }
  }
 }
 if(workspaceReady){
  val snapshot=history.snapshot()
  SideEffect{restoredPath=ArrayList(listOf(navScope)+snapshot)}
 }
 val positions=remember(current?.organization,current?.member,site,role,fn){mutableMapOf<String,androidx.compose.foundation.ScrollState>()}
 val drawer=rememberDrawerState(DrawerValue.Closed)
 fun selectRoute(next:String){
  focus.clearFocus()
  history.select(next)
  scope.launch{drawer.close()}
 }
 LaunchedEffect(workspaceReady){if(!workspaceReady)drawer.close()}
 LaunchedEffect(current?.token){
  if(current!=null){
   while(current.sessionStillValid())kotlinx.coroutines.delay(1000)
   if(session?.token==current.token){unlocked=null;session=null;restoredPath=arrayListOf();site="";pin="";confirmation="";biometricSignal?.cancel();message="Session expirée ou horloge modifiée. Reconnectez-vous."}
  }
 }

 CompositionLocalProvider(LocalBootikEnglish provides (locale=="en")){
 ModalNavigationDrawer(drawerState=drawer,gesturesEnabled=workspaceReady,drawerContent={
  if(workspaceReady&&current!=null)BootikSecondaryDrawer(current.role,history.stack.last(),current.functionCode,current.sites.firstOrNull{it.id==site}?.name.orEmpty(),::selectRoute)
 }){
 Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background){
 Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal+WindowInsetsSides.Bottom)).imePadding()){
 Column(Modifier.fillMaxSize()){

 if(!workspaceReady || current==null){
 Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
 Spacer(Modifier.windowInsetsTopHeight(WindowInsets.safeDrawing))
 if(!workspaceReady)Text("BootiK",style=MaterialTheme.typography.headlineLarge,color=MaterialTheme.colorScheme.primary)
 if(!networkOnline)Text(if(locale=="en")"Offline. Pending operations can be sent from Stock when connected." else "Hors connexion. À la reconnexion, envoyez les opérations en attente depuis Stocks.",color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodyMedium,modifier=Modifier.testTag("network-offline"))
 if(current==null){
 Row(horizontalArrangement=Arrangement.End,modifier=Modifier.fillMaxWidth()){listOf("fr" to "FR","en" to "EN","ff-CM" to "FF").forEach{(code,label)->TextButton(enabled=locale!=code,onClick={locale=code;localePrefs.edit().putString("locale",code).apply()},modifier=Modifier.testTag("locale-"+if(code=="ff-CM")"ff" else code)){Text(label)}}}
 Text(tr("Connexion","Sign in","Naatu"),modifier=Modifier.testTag("login-title"),style=MaterialTheme.typography.headlineMedium)
 OutlinedTextField(identifier,{identifier=it},label={Text(tr("Identifiant","ID","Innol"))},singleLine=true,modifier=Modifier.fillMaxWidth().testTag("login-identifier"))
 OutlinedTextField(password,{password=it},label={Text(tr("Mot de passe","Password","Finnde"))},singleLine=true,modifier=Modifier.fillMaxWidth().testTag("login-password"),visualTransformation=if(showPassword)VisualTransformation.None else PasswordVisualTransformation(),trailingIcon={TextButton(onClick={showPassword=!showPassword}){Text(if(showPassword)tr("Masquer","Hide","Suuɗu") else tr("Afficher","Show","Hollu"))}})
 Row{Checkbox(rememberDevice,{rememberDevice=it},enabled=!busy);Text(tr("Rester connecté sur cet appareil","Stay signed in on this device","Heddo e naatugol e kaɓirgol ngol"))}
 Button(modifier=Modifier.fillMaxWidth().heightIn(min=52.dp).testTag("login-submit"),enabled=!busy&&identifier.isNotBlank()&&password.isNotBlank(),onClick={task{try{val previous=savedToken;if(previous!=null){api.forget(previous);vault.clear();savedToken=null};establish(api.login(identifier,password,rememberDevice))}finally{password=""}}}){Text(tr("Se connecter","Sign in","Naatu"))}
 if(savedToken!=null){
 Button(enabled=!busy,onClick={task{val old=savedToken?:return@task;val s=api.refresh(old);vault.clear();savedToken=null;establish(s)}}){Text("Reprendre ma session")}
 TextButton(enabled=!busy,onClick={task{try{savedToken?.let{api.forget(it)};message="Session révoquée"}finally{vault.clear();savedToken=null}}}){Text("Oublier cet appareil")}
 }
 TextButton(enabled=!busy&&identifier.isNotBlank(),onClick={task{api.recovery(identifier);message="Demande transmise"}}){Text(tr("Mot de passe oublié","Forgot password?","A yejjitii finnde maa?"))}
 TextButton(enabled=!busy,onClick=onBack){Text(if(locale=="en")"Local drafts" else "Brouillons locaux")}
 }else if(current.requirePasswordChange||changing){
 Text(if(current.requirePasswordChange)"Configurer mon accès" else "Changer le mot de passe")
 Text("8 à 64 caractères, sans composition imposée (72 octets maximum) ; les sessions seront révoquées.")
 if(current.requirePasswordChange)OutlinedTextField(setupIdentifier,{setupIdentifier=it},label={Text("Nouvel identifiant (BK-NOM)")},enabled=!busy) else OutlinedTextField(currentPw,{currentPw=it},label={Text("Mot de passe actuel")},visualTransformation=PasswordVisualTransformation(),enabled=!busy)
 OutlinedTextField(newPw,{newPw=it},label={Text("Nouveau mot de passe")},visualTransformation=PasswordVisualTransformation(),enabled=!busy)
 OutlinedTextField(confirmPw,{confirmPw=it},label={Text("Confirmer le nouveau mot de passe")},visualTransformation=PasswordVisualTransformation(),enabled=!busy)
 Button(enabled=!busy&&validBootikPassword(newPw)&&newPw==confirmPw&&(if(current.requirePasswordChange)canonicalBootikSetupIdentifier(setupIdentifier)!=null else currentPw.isNotBlank()&&newPw!=currentPw),onClick={task{try{if(current.requirePasswordChange)api.completeSetup(current,setupIdentifier,newPw,confirmPw) else api.changePassword(current,currentPw,newPw);vault.clear();savedToken=null;session=null;restoredPath=arrayListOf();unlocked=null;site="";changing=false;message="Mot de passe changé. Reconnectez-vous."}finally{currentPw="";newPw="";confirmPw=""}}}){Text("Confirmer le changement")}
 TextButton(enabled=!busy,onClick={changing=false;currentPw="";newPw="";confirmPw="";signOut(current)}){Text("Se déconnecter")}
 }else if(memberKey!=null && unlocked!=memberKey){
 val configured=pinManager.isConfigured(memberKey)
 Text(if(configured)"Déverrouillage sécurisé" else "Créer un PIN personnel à quatre chiffres")
 OutlinedTextField(pin,{if(it.length<=4&&it.all{c->c in '0'..'9'})pin=it},label={Text("PIN")},visualTransformation=PasswordVisualTransformation(),singleLine=true)
 if(!configured)OutlinedTextField(confirmation,{if(it.length<=4&&it.all{c->c in '0'..'9'})confirmation=it},label={Text("Confirmer le PIN")},visualTransformation=PasswordVisualTransformation(),singleLine=true)
 Button(enabled=!busy&&LocalAccessPinPolicy.isValid(pin)&&(configured||pin==confirmation),onClick={task{
  val result=if(configured)pinManager.verify(memberKey,pin) else pinManager.enroll(memberKey,pin)
  if(result.code==LocalAccessPinCode.SUCCESS)unlock(current,memberKey)else{pin="";confirmation="";message=if(result.code==LocalAccessPinCode.LOCKED)"PIN temporairement verrouillé" else "PIN refusé"}
 }}){Text(if(configured)"Déverrouiller" else "Enregistrer mon PIN")}
 if(Build.VERSION.SDK_INT>=28&&configured&&biometricPrefs.getBoolean(memberKey,false)&&pinManager.canUseBiometric(memberKey)&&current.expiresAt>System.currentTimeMillis()){
 Button(enabled=!busy,onClick={
  val signal=CancellationSignal();biometricSignal=signal
  BiometricPrompt.Builder(context).setTitle("Déverrouiller BOOTIK").setNegativeButton("Utiliser le PIN",context.mainExecutor){_,_->signal.cancel()}.build().authenticate(signal,context.mainExecutor,object:BiometricPrompt.AuthenticationCallback(){
   override fun onAuthenticationSucceeded(result:BiometricPrompt.AuthenticationResult){if(!signal.isCanceled&&session?.member==current.member&&pinManager.canUseBiometric(memberKey)&&current.expiresAt>System.currentTimeMillis())task{unlock(current,memberKey)}}
   override fun onAuthenticationError(errorCode:Int,errString:CharSequence){message="Biométrie indisponible. Utilisez le PIN."}
  })
 }){Text("Utiliser la biométrie")}
 }
 TextButton(enabled=!busy,onClick={signOut(current)}){Text("Se déconnecter")}
 }else if(!firstUseDone){
 key(current.token){BootikFirstUse(api,current,{firstUseDone=true},{signOut(current)})}
 }
 Text(message)
 }
 }else{
 var requestId by remember(site){mutableStateOf("")}
 var consent by remember(site){mutableStateOf(false)}

 val contextSelection=remember(current.organization,current.member,site,role,fn){BootikContextSelection()}
 val page:@Composable (String)->Unit={route->
  CompositionLocalProvider(LocalSelection provides contextSelection,LocalActivePage provides (history.stack.last()==route)){
  val scroll=positions.getOrPut(route){androidx.compose.foundation.ScrollState(0)}
  Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background){
   Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
    Spacer(Modifier.windowInsetsTopHeight(WindowInsets.safeDrawing))
    BootikWorkspaceHeader(current,site,networkOnline,route,::selectRoute){scope.launch{drawer.open()}}
    if(route=="overview")BootikOrderPushOptIn(current)
 if(route=="overview"){
 BootikRoleDashboard(current,site,::selectRoute)
 if(current.role=="promoteur")BootikOrganizationMode(api,current,site,busy||requestId.isNotBlank(),::selectRoute){id->site=id;message=""}
 var activityRows by remember(current.organization,current.member,site){mutableStateOf<List<JSONObject>?>(null)}
 Button(enabled=!busy,onClick={task{val rows=api.operation(current,site,"activities",JSONObject()).getJSONArray("activities");activityRows=(0 until rows.length()).map{rows.getJSONObject(it)}}}){Text("Afficher mes activités")}
 activityRows?.let{rows->for((u,label) in listOf("retailer" to "Détaillants","distributor" to "Distributeurs")){val scoped=rows.filter{it.optString("universe_code")==u};if(scoped.isNotEmpty()){Text(label,style=MaterialTheme.typography.titleMedium);scoped.filter{BootikProfilePresentation.recognized(it.optString("profile_code"),u)}.forEach{row->BootikActivityCard(row.optString("display_name"),row.optString("profile_code"))}}}}
 if(BuildConfig.BOOTIK_B2B_DOCUMENT_PREVIEW&&current.functionCode=="delivery"){
  var deliveryActivity by remember(current.organization,current.member,site){mutableStateOf("")}
  val choices=activityRows.orEmpty().filter{it.optString("universe_code")=="distributor"}
  if(choices.isNotEmpty()){
   Text("Mes tournées",style=MaterialTheme.typography.titleMedium)
   choices.forEach{a->FilterChip(selected=deliveryActivity==a.getString("id"),
    onClick={deliveryActivity=a.getString("id")},label={Text(a.getString("display_name"))})}
   choices.firstOrNull{it.getString("id")==deliveryActivity}?.let{
    key(current.organization,current.member,site,deliveryActivity){BootikB2bTours(api,current,site,deliveryActivity)}
   }
  }
 }
 Text("Site actif")
 current.sites.forEach{s->Row{RadioButton(selected=site==s.id,onClick={site=s.id;message=""},enabled=!busy&&requestId.isBlank());Text(s.name)}}
 }
 if(route=="profile"){
 BootikAccountActions(current,busy,
  lock={unlocked=null;pin="";confirmation=""},
  password={changing=true},
  refresh={current.refreshToken?.let{token->task{val fresh=api.refresh(token);vault.clear();savedToken=null;establish(fresh)}}},
  logout={signOut(current)}){

 if(Build.VERSION.SDK_INT>=28&&memberKey!=null){
 var bioEnabled by remember(memberKey){mutableStateOf(biometricPrefs.getBoolean(memberKey,false))}
 Row{Checkbox(bioEnabled,{bioEnabled=it;biometricPrefs.edit().putBoolean(memberKey,it).apply()},enabled=!busy);Text("Autoriser le déverrouillage biométrique")}
 }
 }
 }
 if(route=="team"){
 if(current.role!="staff"){
  var team by remember(current.organization,current.member,site){mutableStateOf<List<String>>(emptyList())}
  Text("Équipe du site")
  Button(enabled=!busy,onClick={task{val rows=api.operation(current,site,"team",JSONObject()).getJSONArray("members");team=(0 until rows.length()).map{val row=rows.getJSONObject(it);row.optString("display_name").takeIf{it.isNotBlank()&&it!="null"} .orEmpty().ifBlank{row.getString("user_id").take(8)}+" • "+BootikAccountCatalog.memberLabel(row.optString("function_code"),row.getString("role"))+" • "+(if(row.getBoolean("active"))"Actif" else "Inactif")}}}){Text("Actualiser l’équipe")}
  team.forEach{Text(it)}
  if(current.role=="promoteur")key(current.organization,current.member,site,current.token){BootikAccountGuide(api,current,site){selectRoute("security")}}
 }
 key(current.organization,current.member,site,"attendance"){BootikAttendancePanel(api,current,site)}
 }
 if(route=="billing"){
 Text(if(current.role=="staff")"Mes droits" else "Abonnement")
 FlowRow{Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){RadioButton(universe=="retailer",{universe="retailer"},enabled=!busy);Text("Détaillants")};Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){RadioButton(universe=="distributor",{universe="distributor"},enabled=!busy);Text("Distributeurs")}}
 if(current.role!="staff")FlowRow{Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){RadioButton(plan=="access",{plan="access"},enabled=!busy);Text("ACCÈS")};Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){RadioButton(plan=="premium",{plan="premium"},enabled=!busy);Text("PREMIUM")}}
 Button(enabled=!busy,onClick={task{val result=api.operation(current,site,"entitlement",JSONObject().put("universe",universe));message=if(result.getBoolean("active"))"Droits actifs" else "Droits inactifs"}}){Text("Vérifier mes droits")}
 if(current.role!="staff")Button(enabled=!busy,onClick={task{val result=api.operation(current,site,"trial",JSONObject().put("universe",universe).put("plan",plan));message="Fin d’essai : "+result.getString("expires_at")}}){Text("Activer les 72 heures")}
 BootikPaymentPanel(api,current,site,universe,plan)
 }
 if(route=="security"){key(current.organization,current.member,site){BootikSecurityPanel(api,current,site)}}
 if(route=="cash"){key(current.organization,current.member,site){BootikCashPanel(api,current,site)}}
 if(route=="stock"||route=="cash"){key(current.organization,current.member,site){BootikSalesPanel(api,offline,current,site,route)}}
 if(current.role!="staff"&&route in setOf("overview","catalog","finance","customers","cash","team","purchases","stock"))key(current.organization,current.member,site){
  BootikMasterPanel(api,current,site,route)
 }
 if(route=="assistance"){
 Text("NAXA SECURITY et assistance")
 Row{Checkbox(consent,{consent=it},enabled=!busy);Text("Je consens à demander une session multimédia")}
 key(current.organization,current.member,site){BootikSupportTickets(api,current,site)}
 listOf("ticket" to "Assistance","camera" to "Vidéosurveillance","audio" to "Appel audio","video" to "Visioconférence","screen" to "Partage d’écran").forEach{(kind,label)->
 Button(enabled=!busy&&requestId.isBlank()&&(kind !in setOf("audio","video","screen")||consent)&&(kind!="camera"||current.role!="staff"),onClick={task{val result=api.operation(current,site,"support",JSONObject().put("kind",kind).put("consent",consent));requestId=result.getString("request_id");message="Demande enregistrée par le serveur, flux non démarré";consent=false}}){Text(label)}}
 if(requestId.isNotBlank())Button(enabled=!busy,onClick={task{val result=api.operation(current,site,"support-cancel",JSONObject().put("request_id",requestId));check(result.getBoolean("cancelled"));requestId="";message="Demande annulée"}}){Text("Annuler la demande")}
 }
    if(message.isNotBlank())Text(message)
   }
  }
 }
 }
 key(current.organization,current.member,site,role,fn){
  BootikStage(history,Modifier.weight(1f).fillMaxWidth(),page)
 }
 BackHandler(enabled=drawer.isOpen || (history.stack.size==1&&history.tab!="overview")){
  if(drawer.isOpen)scope.launch{drawer.close()}else {focus.clearFocus();history.back()}
 }
 }
 if(workspaceReady&&current!=null)BootikWorkspaceNav(current.role,history.tab,::selectRoute,current.functionCode)
 }
 Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.safeDrawing).background(MaterialTheme.colorScheme.background.copy(alpha=.90f)))
 }
 }
 }
}
}

@Composable internal fun BootikAccountActions(session:BootikSession,busy:Boolean,lock:()->Unit,password:()->Unit,refresh:()->Unit,logout:()->Unit,biometric:@Composable ()->Unit){
 val english=LocalBootikEnglish.current
 Text(BootikAccountCatalog.memberLabel(session.functionCode.orEmpty(),session.role),style=MaterialTheme.typography.headlineSmall)
 HorizontalDivider()
 biometric()
 TextButton(enabled=!busy,onClick=lock){Text(if(english)"Lock" else "Verrouiller")}
 TextButton(enabled=!busy,onClick=password){Text(if(english)"Change password" else "Changer le mot de passe")}
 if(session.refreshToken!=null)TextButton(enabled=!busy,onClick=refresh){Text(if(english)"Refresh session" else "Renouveler la session")}
 Button(enabled=!busy,onClick=logout){Text(if(english)"Sign out" else "Se déconnecter")}
}
