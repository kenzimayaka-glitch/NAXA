package cm.naxa.collect

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.work.WorkManager
import kotlinx.coroutines.*
import org.json.JSONObject

class AccountSpace(val context:Context,val session:DraftSession){
 val folder="sync-"+session.actor+"-"+session.site+"-local"
 val local=Vault(context,partition=folder)
 val queue=Outbox(context,session.actor,session.site)
 fun logout(){
  queue.clear()
  local.related().erase()
  
  local.business().withdrawals().erase()
  local.business().papers().erase()
  local.business().rejected().erase()
  local.business().erase()
  local.erase()
  runCatching{session.signOut()}
 }
}

@Composable
fun Workspace(ctx:Context,guest:Vault){
 val config=remember{runCatching{JSONObject(ctx.assets.open("runner.json").bufferedReader().use{it.readText()})}.getOrNull()}
 var account by remember{mutableStateOf<AccountSpace?>(null)}
 var dialog by remember{mutableStateOf(false)}
 var busy by remember{mutableStateOf(false)}
 var error by remember{mutableStateOf("")}
 val scope=rememberCoroutineScope()
 val active=account
 key(active?.folder?:"guest"){
  App(active?.local?:guest,active,config!=null){dialog=true;error=""}
 }
 if(dialog)MaterialTheme{
  Dialog(onDismissRequest={if(!busy)dialog=false}){
   Surface(shape=MaterialTheme.shapes.large){
    Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
     if(active==null && config!=null){
      var email by remember{mutableStateOf("")}
      var pass by remember{mutableStateOf("")}
      Text("Connexion de recette",style=MaterialTheme.typography.titleLarge)
      Text("Site isolé · les brouillons de démonstration restent séparés.")
      OutlinedTextField(email,{email=it},label={Text("E-mail")},singleLine=true,modifier=Modifier.testTag("mail"))
      OutlinedTextField(pass,{pass=it},label={Text("Mot de passe")},singleLine=true,visualTransformation=PasswordVisualTransformation(),modifier=Modifier.testTag("pass"))
      Button(enabled=!busy && email.isNotBlank() && pass.isNotEmpty(),onClick={
       busy=true
       val login=email.trim()
       val secret=pass
       pass=""
       scope.launch{
        try{
         val result=withContext(Dispatchers.IO){
          val session=DraftSession.signIn("http://127.0.0.1:54321",config.getString("key"),login,secret,config.getString("site"))
          session.verifyAccess()
          AccountSpace(ctx,session)
         }
         account=result;dialog=false
        }catch(e:Exception){error="Connexion refusée ou site indisponible."}finally{busy=false}
       }
      }){Text("Se connecter")}
     }else if(active!=null){
      Text("Fermer la session ?",style=MaterialTheme.typography.titleLarge)
      Text("Cette action efface les copies locales du compte sur ce site, y compris les changements non transmis.")
      Button(enabled=!busy,onClick={
       busy=true
       scope.launch{
        try{withContext(Dispatchers.IO){active.logout()};account=null;dialog=false}
        catch(e:Exception){account=null;error="Purge incomplète. Vérifier le stockage."}
        finally{busy=false}
       }
      }){Text("Effacer et quitter")}
     }
     if(error.isNotEmpty())Text(error,color=MaterialTheme.colorScheme.error)
     TextButton(enabled=!busy,onClick={dialog=false}){Text("Annuler")}
    }
   }
  }
 }
}

suspend fun sendScoped(account:AccountSpace,rows:List<List<String>>,links:List<Pair<String,List<String>>>):String{
 val manager=WorkManager.getInstance(account.context)
 val id=withContext(Dispatchers.IO){account.queue.stage(account.session,rows,links)}
 while(true){
  val state=withContext(Dispatchers.IO){manager.getWorkInfoById(id).get()?.state}
  if(state?.isFinished==true)return if(state==androidx.work.WorkInfo.State.SUCCEEDED)"Versions confirmées par le serveur" else "Envoi non confirmé · vérifier les droits et les versions"
  delay(400)
 }
}