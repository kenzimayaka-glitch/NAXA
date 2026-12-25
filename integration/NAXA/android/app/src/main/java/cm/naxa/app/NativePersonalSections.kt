package cm.naxa.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

internal fun canManagePersonalAccount(p:NaxaProfile) =
    p.ageVerified && p.role=="client" && p.activeWorkspace=="client" && p.effectiveRole=="client" && isNaxaUuid(p.userId)

internal fun validPersonalRating(score:Int, comment:String) =
    score in 1..5 && comment.length<=500 && (score>3 || comment.isNotBlank())

internal fun allowAccountClosure(confirmation:String, password:String, accepted:Boolean) =
    accepted && confirmation=="SUPPRIMER" && password.isNotEmpty()

internal data class PurchaseSummary(val ref:String, val office:String,val date:String,val total:Long,val items:List<String>)

internal fun parsePaidLines(owner:String, lines:List<JSONObject>):List<PurchaseSummary> {
    require(isNaxaUuid(owner))
    return lines.groupBy { row ->
        require(row.getString("client_id")==owner && row.getString("statut") in setOf("payee","retiree"))
        row.getString("reservation_id").also { require(isNaxaUuid(it)) }
    }.map { (id, rows) ->
        val first=rows.first()
        val amount=first.get("total_transaction").toString().toBigDecimal().longValueExact()
        val office=first.getString("pharmacie")
        require(amount>=0 && office.isNotBlank())
        val detail=rows.map { row ->
            require(row.getString("pharmacie")==office && row.get("total_transaction").toString().toBigDecimal().longValueExact()==amount)
            val n=row.getInt("quantite")
            val value=row.get("total_ligne").toString().toBigDecimal().longValueExact()
            require(n>0 && value>=0)
            "$n × "+row.getString("medicament")+" · $value FCFA"
        }
        PurchaseSummary(id,office,first.optString("achat_le","").ifBlank { first.optString("reservation_creee_le","") }.take(10),amount,detail)
    }
}

internal interface ClientAccountStore {
    suspend fun purchases():List<PurchaseSummary>
    suspend fun review():Pair<Int,String>
    suspend fun save(score:Int,comment:String)
    suspend fun close(confirmation:String,password:String,accepted:Boolean)
}

private class PersonalData(private val ops:NativeOperations):ClientAccountStore {
    private val owner=ops.profile.userId
    private val http=OkHttpClient.Builder().callTimeout(25,TimeUnit.SECONDS)
        .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build()

    private suspend fun write(body:JSONObject, closure:Boolean):String = withContext(Dispatchers.IO) {
        require(canManagePersonalAccount(ops.profile))
        val url=if(closure) {
            val origin=BuildConfig.NAXA_BASE_URL.toHttpUrl()
            require(origin.isHttps && origin.host=="naxa-plus.naxa-home.workers.dev" && origin.port==443)
            origin.newBuilder().encodedPath("/api/account/delete").query(null).build()
        } else {
            BuildConfig.SUPABASE_URL.toHttpUrl().newBuilder().addPathSegments("rest/v1/client_preferences")
                .addQueryParameter("on_conflict","user_id").addQueryParameter("select","user_id,note_app,avis_app").build()
        }
        require(url.isHttps)
        val builder=Request.Builder().url(url).header("Cache-Control","no-store")
            .header("Authorization","Bearer "+ops.auth.verifiedClientToken(owner))
            .post(body.toString().toRequestBody("application/json".toMediaType()))
        if(!closure) builder.header("apikey",BuildConfig.SUPABASE_ANON_KEY)
            .header("Prefer","resolution=merge-duplicates,return=representation")
        http.newCall(builder.build()).execute().use {
            check(it.isSuccessful)
            requireNotNull(it.body).string()
        }
    }

    override suspend fun purchases():List<PurchaseSummary> {
        require(canManagePersonalAccount(ops.profile))
        val rows=ops.lookup("client_achats","client_id,reservation_id,pharmacie,achat_le,reservation_creee_le,total_transaction,quantite,medicament,total_ligne,statut",
            "client_id" to "eq.$owner","statut" to "in.(payee,retiree)","order" to "achat_le.desc.nullslast,reservation_id.desc","limit" to "501")
        // Never show the possibly incomplete last order in a truncated page.
        return parsePaidLines(owner,if(rows.size<=500) rows else rows.dropLastWhile { it.getString("reservation_id")==rows.last().getString("reservation_id") })
    }
    override suspend fun review():Pair<Int,String> {
        val rows=ops.lookup("client_preferences","user_id,note_app,avis_app","user_id" to "eq.$owner","limit" to "2")
        if(rows.isEmpty()) return 0 to ""
        val row=rows.single()
        check(row.getString("user_id")==owner)
        return row.optInt("note_app",0) to row.optString("avis_app","")
    }
    override suspend fun save(score:Int,comment:String) {
        require(validPersonalRating(score,comment))
        val saved=JSONArray(write(JSONObject().put("user_id",owner).put("note_app",score)
            .put("avis_app",comment.trim()).put("updated_at",java.time.Instant.now().toString()),false))
        check(saved.length()==1 && saved.getJSONObject(0).let {
            it.getString("user_id")==owner && it.getInt("note_app")==score && it.optString("avis_app","")==comment.trim()
        })
    }
    override suspend fun close(confirmation:String,password:String,accepted:Boolean) {
        require(allowAccountClosure(confirmation,password,accepted))
        check(JSONObject(write(JSONObject().put("confirmation",confirmation).put("password",password),true)).get("ok")==true)
    }
}

@Composable
internal fun NativePersonalSections(ops:NativeOperations,back:()->Unit,logout:()->Unit) {
    if(!canManagePersonalAccount(ops.profile)) { LaunchedEffect(ops){back()};return }
    key(ops) { ClientAccountContent(remember(ops) { PersonalData(ops) },back,logout) }
}

@Composable
internal fun ClientAccountContent(data:ClientAccountStore,back:()->Unit,logout:()->Unit) {
    val english=LocalWorkspaceEnglish.current
    fun t(fr:String,en:String)=if(english) en else fr
    val titles=listOf(t("Mes achats et mon compte","Purchases and account"),t("Factures","Invoices"),t("Donner un avis","Rate the app"),t("Supprimer mon compte","Delete my account"))
    var page by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    var note by remember { mutableStateOf("") }
    val scope=rememberCoroutineScope()
    val leave:()->Unit = { if(!busy) { if(page==0) back() else { page=0; note="" } } }
    BackHandler { leave() }
    Column(Modifier.fillMaxSize().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        TextButton(leave,enabled=!busy){ Text(t("Retour","Back")) }
        Text(titles[page],style=MaterialTheme.typography.headlineSmall)
        if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if(note.isNotBlank()) Text(note)
        key(page) {
            var rows by remember { mutableStateOf<List<PurchaseSummary>?>(null) }
            var score by remember { mutableIntStateOf(0) }
            var comment by remember { mutableStateOf("") }
            var loaded by remember { mutableStateOf(false) }
            if(page==1 || page==2) {
                LaunchedEffect(retry) {
                    busy=true
                    try {
                        if(page==1) rows=data.purchases() else {
                            val current=data.review()
                            score=current.first;comment=current.second
                        }
                        loaded=true
                    } catch(e:CancellationException){throw e}
                    catch(_:Exception){ note=t("Lecture indisponible. Vérifiez la connexion.","Unable to load. Check your connection.") }
                    finally {busy=false}
                }
                if(!loaded && !busy) OutlinedButton({note="";retry++}){Text(t("Réessayer","Retry"))}
            }
            when(page) {
                0 -> Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
                    (1..3).forEach { index ->
                        OutlinedButton({page=index},Modifier.fillMaxWidth().heightIn(min=52.dp)) {
                            Text(titles[index],color=if(index==3) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                1 -> if(loaded) {
                    Text(t("Récapitulatifs des achats récents. Seule l’officine délivre la facture fiscale.","Recent purchase summaries. Only the pharmacy issues tax invoices."))
                    if(rows.isNullOrEmpty()) Text(t("Aucun achat enregistré.","No purchases recorded."))
                    LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                        items(rows.orEmpty(),key={it.ref}) { row ->
                            var detail by remember { mutableStateOf(false) }
                            OutlinedCard(onClick={detail=!detail},modifier=Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                                    Text(row.office,style=MaterialTheme.typography.titleMedium)
                                    Text(row.date+" · "+row.total+" FCFA")
                                    Text(if(detail)t("Masquer","Hide") else t("Voir le détail","Show details"))
                                    if(detail){ Text(row.ref);row.items.forEach { Text(it) } }
                                }
                            }
                        }
                    }
                }
                2 -> if(loaded) Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    Text(t("Votre note sur 5","Your rating out of 5"))
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
                        for(i in 1..5) FilterChip(score==i,{score=i;note=""},{Text(i.toString())},enabled=!busy)
                    }
                    OutlinedTextField(comment,{comment=it.take(500);note=""},enabled=!busy,modifier=Modifier.fillMaxWidth(),minLines=3,
                        label={Text(if(score in 1..3)t("Que pouvons-nous améliorer ?","What can we improve?") else t("Commentaire facultatif","Optional comment"))})
                    Button(enabled=!busy && validPersonalRating(score,comment),onClick={
                        if(!busy){
                            busy=true
                            scope.launch {
                                try { data.save(score,comment); note=t("Avis enregistré.","Rating saved.") }
                                catch(e:CancellationException){throw e}
                                catch(_:Exception){note=t("Enregistrement non confirmé.","Save not confirmed.")}
                                finally {busy=false}
                            }
                        }
                    }) { Text(t("Enregistrer","Save")) }
                }
                3 -> Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
                    var confirmation by remember { mutableStateOf("") }
                    var password by remember { mutableStateOf("") }
                    var dialog by remember { mutableStateOf(false) }
                    Text(t("Cette action est définitive. Saisissez SUPPRIMER et votre mot de passe.","This is permanent. Type SUPPRIMER and enter your password."))
                    OutlinedTextField(confirmation,{confirmation=it.take(20)},Modifier.fillMaxWidth(),label={Text("SUPPRIMER")},singleLine=true,enabled=!busy)
                    OutlinedTextField(password,{password=it},Modifier.fillMaxWidth(),label={Text(t("Mot de passe","Password"))},singleLine=true,
                        visualTransformation=PasswordVisualTransformation(),keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=androidx.compose.ui.text.input.KeyboardType.Password),enabled=!busy)
                    Button({dialog=true},enabled=!busy && allowAccountClosure(confirmation,password,true)){ Text(t("Continuer","Continue")) }
                    if(dialog) AlertDialog(onDismissRequest={dialog=false},title={Text(t("Supprimer définitivement ce compte ?","Permanently delete this account?"))},
                        dismissButton={TextButton({dialog=false;password=""}){Text(t("Annuler","Cancel"))}},
                        confirmButton={TextButton({
                            if(dialog && !busy){
                                dialog=false;busy=true
                                val secret=password
                                password=""
                                scope.launch {
                                    try { data.close(confirmation,secret,true);logout() }
                                    catch(e:CancellationException){throw e}
                                    catch(_:Exception){confirmation="";note=t("Suppression non confirmée. Vérifiez votre compte.","Deletion not confirmed. Check your account.")}
                                    finally {busy=false}
                                }
                            }
                        }){Text(t("Supprimer","Delete"),color=MaterialTheme.colorScheme.error)}})
                }
                else -> Unit
            }
            Unit
        }
    }
}
