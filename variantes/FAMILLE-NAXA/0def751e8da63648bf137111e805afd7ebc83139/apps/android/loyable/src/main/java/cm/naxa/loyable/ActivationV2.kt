package cm.naxa.loyable

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import java.text.Normalizer
import java.util.Locale

internal fun canonicalActivationLogin(value:String):String? {
 val id=Normalizer.normalize(value.trim(),Normalizer.Form.NFKC).uppercase(Locale.ROOT)
 return id.takeIf{it.length in 5..49&&it.matches(Regex("LY-[A-Z0-9]+(?:-[A-Z0-9]+)*"))}
}
internal fun validActivationPassword(value:String):Boolean =
 value.codePointCount(0,value.length) in 8..64&&value.toByteArray(Charsets.UTF_8).size<=72&&value.any{!it.isWhitespace()}

@Composable internal fun ActivationV2Dialog(api:LoyableAuth,initialIdentifier:String,locale:String="fr",onClose:()->Unit,onActivated:(String)->Unit){
 fun label(fr:String,en:String)=if(locale=="en")en else fr
 var id by remember{mutableStateOf(initialIdentifier)}
 var code by remember{mutableStateOf("")}
 var password by remember{mutableStateOf("")}
 var confirmation by remember{mutableStateOf("")}
 var ticket by remember{mutableStateOf<String?>(null)}
 var expiry by remember{mutableLongStateOf(0L)}
 var busy by remember{mutableStateOf(false)}
 var review by remember{mutableStateOf(false)}
 var message by remember{mutableStateOf("")}
 val scope=rememberCoroutineScope()
 Dialog(onDismissRequest={if(!busy)onClose()}){
  Surface(shape=MaterialTheme.shapes.large){
   Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
    Text(if(review)label("Vérification nécessaire","Verification required") else if(ticket==null)label("Première connexion","First sign-in") else label("Personnalisez vos accès","Set your sign-in details"),style=MaterialTheme.typography.headlineSmall)
    if(!review){
     OutlinedTextField(id,{id=it.take(49)},label={Text(if(ticket==null)label("Identifiant initial","Initial ID") else label("Nouvel identifiant","New ID"))},enabled=!busy,singleLine=true,modifier=Modifier.fillMaxWidth().testTag("activation-id"))
     if(ticket==null){
      OutlinedTextField(code,{code=it.filter{c->c in '0'..'9'}.take(6)},label={Text(label("Code temporaire","Temporary code"))},enabled=!busy,singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.NumberPassword),visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth().testTag("activation-code"))
      Button(enabled=!busy&&canonicalActivationLogin(id)!=null&&code.length==6,modifier=Modifier.fillMaxWidth(),onClick={
       busy=true;message="";val supplied=code;code=""
       scope.launch{try{
        val r=withContext(Dispatchers.IO){api.beginActivation(id,supplied)}
        val t=r.optString("ticket");val confirmed=canonicalActivationLogin(r.optString("identifier"));val seconds=r.optInt("expiresIn")
        if(r.optBoolean("ok")&&t.matches(Regex("[a-f0-9]{64}"))&&confirmed!=null&&seconds in 1..300){id=confirmed;ticket=t;expiry=android.os.SystemClock.elapsedRealtime()+seconds*1000L}
        else message=label("Vérifiez votre identifiant et votre code.","Check your ID and code.")
       }catch(e:CancellationException){throw e}catch(_:Exception){message=label("Activation indisponible. Réessayez.","Activation unavailable. Try again.")}finally{busy=false}}
      }){Text(label("Continuer","Continue"))}
     }else{
      OutlinedTextField(password,{password=it.take(128)},label={Text(label("Nouveau mot de passe","New password"))},enabled=!busy,singleLine=true,visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth().testTag("activation-password"))
      OutlinedTextField(confirmation,{confirmation=it.take(128)},label={Text(label("Confirmer le mot de passe","Confirm password"))},enabled=!busy,singleLine=true,visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth().testTag("activation-confirm"))
      Button(enabled=!busy&&canonicalActivationLogin(id)!=null&&validActivationPassword(password)&&password==confirmation,modifier=Modifier.fillMaxWidth(),onClick={
       if(android.os.SystemClock.elapsedRealtime()>=expiry){ticket=null;password="";confirmation="";message=label("Autorisation expirée. Demandez un nouveau code.","Access expired. Request a new code.")}
       else {
        val proof=ticket!!;val chosen=id;val pw=password;val confirm=confirmation;busy=true;message=""
        scope.launch{try{
         val r=withContext(Dispatchers.IO){api.completeActivation(proof,chosen,pw,confirm)}
         if(r.optBoolean("ok")&&r.optString("identifier")==canonicalActivationLogin(chosen)){ticket=null;onActivated(r.getString("identifier"))}
         else when(r.optString("error")){
          "IDENTIFIER_UNAVAILABLE"->message=label("Cet identifiant est déjà utilisé.","This ID is already in use.")
          "PASSWORD_REJECTED"->message=label("Choisissez un autre mot de passe.","Choose another password.")
          else->{ticket=null;review=true;message=label("Activation non confirmée. Contactez NAXA.","Activation could not be confirmed. Contact NAXA.")}
         }
        }catch(e:CancellationException){throw e}catch(_:Exception){ticket=null;review=true;message=label("Activation non confirmée. Contactez NAXA.","Activation could not be confirmed. Contact NAXA.")}finally{password="";confirmation="";busy=false}}
       }
      }){Text(label("Activer mon compte","Activate my account"))}
     }
    }
    if(message.isNotEmpty())Text(message)
    TextButton(enabled=!busy,onClick=onClose){Text(label("Retour à la connexion","Back to sign-in"))}
   }
  }
 }
}
