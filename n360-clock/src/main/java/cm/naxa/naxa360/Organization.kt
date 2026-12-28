package cm.naxa.naxa360

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.util.Locale
import kotlinx.coroutines.*
import org.json.JSONObject

internal const val ORG_EDITION="naxa360-org-20261225.1"
internal const val PASSWORD_PATH="/auth/v1/token?grant_type=password"
private val uuidPattern=Regex("[a-f0-9]{8}(-[a-f0-9]{4}){3}-[a-f0-9]{12}")
private const val EMPTY_SITE="00000000-0000-0000-0000-000000000000"
internal fun validSite(id:String)=uuidPattern.matches(id) && id!=EMPTY_SITE
internal fun organizationProfile(project:String,key:String,site:String,managedOrigin:String):Boolean =
    managedOrigin.isEmpty() && project.matches(Regex("[a-z0-9]{20}")) &&
    key.matches(Regex("sb_publishable_[A-Za-z0-9_-]{16,180}")) && (site.isEmpty() || validSite(site))

// A configured certificate origin always takes precedence. Never offer a
// password fallback after failed enrolment, or accept an endpoint via Intent.
internal fun orgConfigured()=!BuildConfig.DEBUG && organizationProfile(BuildConfig.ORG_PROJECT,
    BuildConfig.ORG_PUBLIC,BuildConfig.ORG_SITE,BuildConfig.API_ORIGIN)
internal fun orgOrigin():String {
    check(orgConfigured())
    return "https://"+BuildConfig.ORG_PROJECT+".supabase.co"
}

internal class OrganizationAccess private constructor(
    val token:String,val expires:Long,val actor:String,val organization:String,val site:String,val subject:String,
    private val stamp:String,private val types:List<CockpitReadState.Type>, val time:ServerTime?
) {
    private val issued = types.map { type ->
        CockpitPreviewRead.Request(organization,type,subject,mapOf("unitId" to site),stamp)
    }
    fun requests(): List<CockpitPreviewRead.Request> = issued.toList()

    // Only use requests minted for this receipt, never caller-supplied JSON or an RPC name.
    internal fun payload(request: CockpitPreviewRead.Request): JSONObject {
        require(issued.any { it === request })
        return JSONObject().put("p",JSONObject()
            .put("organization",organization).put("site",site).put("subjectId",subject)
            .put("scope",JSONObject().put("unitId",site)).put("asOf",stamp)
            .put("type",request.type.name.lowercase(Locale.ROOT)))
    }

    fun call(session: ReadSession, request: CockpitPreviewRead.Request): Pair<Int,JSONObject?> {
        if (!session.authorizedFor(this)) return 401 to null
        return session.post("/rest/v1/rpc/naxa360_preview",payload(request))
    }

    // Exact output of the edition bound above, from 06_rh360.sql. Managed-device
    // preview replies are a separate contract and do not pass through this filter.
    internal fun accepts(request: CockpitPreviewRead.Request, result: Map<String,Any?>): Boolean {
        if (issued.none { it === request }) return false
        if (result["status"]=="DATA_UNAVAILABLE" || result["status"]=="NOT_APPLICABLE")
            return result.keys == setOf("status")
        if (!request.matchesPreview(result)) return false
        val base = setOf("status","scope","context","policyId","policyVersion","calculation")
        val keys = if (request.type == CockpitReadState.Type.TARGET) base + "direction" else base
        if (result.keys != keys) return false
        val context = result["context"] as? Map<*,*> ?: return false
        if (context.keys != setOf("tenantId","subjectId","asOf","factCount","type")) return false
        val calculation = result["calculation"] as? Map<*,*> ?: return false
        val expected = when (request.type) {
            CockpitReadState.Type.TARGET -> setOf("status","met","remaining","achievementBps")
            CockpitReadState.Type.SCORE -> setOf("status","scoreBps")
            CockpitReadState.Type.COMMISSION -> setOf("status","amountMinor","currency")
            CockpitReadState.Type.LIFECYCLE -> setOf("status","elapsedDays","state")
            else -> return false
        }
        return calculation.keys == expected &&
            CockpitReadState.project(request.type,200,result).status == CockpitReadState.Status.VALIDATED_PREVIEW
    }
    companion object {
        fun from(body:JSONObject,actor:String,wanted:String,token:String,tokenExpiry:Long,now:Long,time:ServerTime?=null):OrganizationAccess {
            require(body.keys().asSequence().toSet() == setOf("actor","organization","site","subject",
                "role","edition","acceptedAt","expiresAt","indicators","asOf"))
            require(validBearer(token))
            require(validSite(actor) && body.get("actor")==actor && body.get("edition")==ORG_EDITION &&
                body.get("role")=="indicator-reader")
            val site=body.get("site") as String
            val org=body.get("organization") as String
            val subject=body.get("subject") as String
            require(validSite(org) && validSite(site) && (wanted.isEmpty() || site==wanted) &&
                subject.matches(Regex("[A-Za-z0-9][A-Za-z0-9_.:-]{0,127}")))
            val accepted=Instant.parse(body.get("acceptedAt") as String).toEpochMilli()
            val expires=body.get("expiresAt") as Long
            time?.checkIssued(accepted)
            require(accepted>0 && accepted<=now && expires>now && expires>accepted &&
                expires-accepted<=900000L && tokenExpiry>maxOf(now,accepted))
            val indicators=body.getJSONArray("indicators")
            require(indicators.length() in 1..4)
            val stamp=body.get("asOf") as String
            val snapshot=Instant.parse(stamp)
            require(java.time.format.DateTimeFormatterBuilder().appendInstant(3).toFormatter().format(snapshot)==stamp &&
                snapshot.toEpochMilli()<=accepted)
            val types=List(indicators.length()){ index->
                val code=indicators.get(index) as String
                CockpitReadState.Type.valueOf(code.uppercase(Locale.ROOT)).also {
                    require(code==it.name.lowercase(Locale.ROOT))
                }
            }
            require(types.distinct().size==types.size)
            return OrganizationAccess(token,minOf(expires,tokenExpiry),actor,org,site,subject,stamp,types,time)
        }
    }
}

internal fun endOrganizationSession(token:String) {
    runCatching {
        ReadSession(orgOrigin(),token,15000L,hosted=true,transportOnly=true)
            .post("/auth/v1/logout?scope=local",JSONObject())
    }
}

internal fun verifiedIdentity(result: JSONObject, now: Long): Pair<String, Long> {
    val user=result.getJSONObject("user")
    val actor=user.get("id") as String
    require(validSite(actor) && (!user.has("is_anonymous") || user.get("is_anonymous")==false))
    val seconds=result.get("expires_at")
    require(seconds is Int || seconds is Long)
    val expiry=Math.multiplyExact((seconds as Number).toLong(),1000L)
    require(expiry>now)
    return actor to expiry
}

private suspend fun organizationSignIn(app:SessionApplication,email:String,password:String,site:String,personal:Boolean) {
    require(site.isEmpty() || validSite(site))
    require(if(personal)site.isEmpty() else BuildConfig.ORG_SITE.isEmpty() || site==BuildConfig.ORG_SITE)
    val nonce=app.startOrganizationLogin()
    var tokenToRevoke:String?=null
    try {
        val access=withContext<Any>(Dispatchers.IO){
            val login=ReadSession(orgOrigin(),BuildConfig.ORG_PUBLIC,20000L,hosted=true,transportOnly=true)
            lateinit var identityTime:ServerTime
            lateinit var receiptTime:ServerTime
            val observe:(ServerTime)->Unit = { receiptTime=it }
            val (status,result)=login.post(PASSWORD_PATH,JSONObject().put("email",email.trim()).put("password",password)) { identityTime=it }
            require(status==200 && result!=null)
            val token=result.get("access_token") as String
            tokenToRevoke=token
            val (actor,expiry)=verifiedIdentity(result,identityTime.millis())
            val session=ReadSession(orgOrigin(),token,expiry,hosted=true,time=identityTime)
            val args=JSONObject().put("actor",actor).put("app",BuildConfig.APPLICATION_ID).put("edition",ORG_EDITION)
            if(personal){
                args.put("edition",PERSONAL_EDITION).put("personal",true).put("accepted",true)
                val body=JSONObject().put("p",args)
                val start=session.post("/rest/v1/rpc/naxa360_personal_start_sync",body,observe)
                val (code,reply)=if(start.first==404) session.post("/rest/v1/rpc/naxa360_personal_start",body,observe) else start
                require(code==200 && reply!=null)
                return@withContext PersonalAccess.from(reply,actor,token,expiry,receiptTime.millis(),receiptTime)
            }
            if(site.isNotEmpty())args.put("site",site)
            val (code,reply)=session.post("/rest/v1/rpc/naxa360_start",JSONObject().put("p",args),observe)
            require(code==200 && reply!=null)
            OrganizationAccess.from(reply,actor,site,token,expiry,receiptTime.millis(),receiptTime)
        }
        currentCoroutineContext().ensureActive()
        when(access){
            is PersonalAccess -> app.completePersonalLogin(nonce,access)
            is OrganizationAccess -> app.completeOrganizationLogin(nonce,access)
            else -> error("Unexpected scope")
        }
        tokenToRevoke=null
    } finally {
        tokenToRevoke?.let { token -> withContext(NonCancellable+Dispatchers.IO) { endOrganizationSession(token) } }
    }
}

@Composable
internal fun OrganizationGate(app:SessionApplication,connected:Boolean,content:@Composable ()->Unit){
    val english=LocalConfiguration.current.locales[0].language=="en"
    val owner=app.personal
    if(owner!=null){
        key(owner){PersonalCockpit(owner,english){app.closePersonal(owner)}}
        return
    }
    if(connected){
        Column(Modifier.fillMaxSize().safeDrawingPadding()){
            TextButton(onClick={app.disconnect()},modifier=Modifier.testTag("org-logout")){
                Text(if(english)"Sign out" else "Se déconnecter")
            }
            Box(Modifier.weight(1f).fillMaxWidth()){content()}
        }
        return
    }
    var resume by remember { mutableStateOf(false) }
    if(resume) {
        ResumeBook(orgOrigin()) {resume=false}
        return
    }
    val scope=rememberCoroutineScope()
    var email by remember{mutableStateOf("")}
    var password by remember{mutableStateOf("")}
    var site by remember{mutableStateOf(BuildConfig.ORG_SITE)}
    var personal by remember(email){mutableStateOf(false)}
    var agreed by remember(personal,email,site){mutableStateOf(false)}
    var busy by remember{mutableStateOf(false)}
    var failed by remember{mutableStateOf(false)}
    Surface(Modifier.fillMaxSize()){
        Column(Modifier.safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement=Arrangement.spacedBy(14.dp)){
            NaxaWordmark()
            TextButton(enabled=!busy,onClick={password="";resume=true},modifier=Modifier.testTag("vault-open")) {
                Text(androidx.compose.ui.res.stringResource(R.string.vault_unlock))
            }
            Text(if(english)"Use your confirmed account." else "Utilisez votre compte confirmé.")
            OutlinedTextField(value=email,onValueChange={email=it.take(320);failed=false},singleLine=true,enabled=!busy,
                keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Email),
                label={Text(if(english)"Email" else "Adresse e-mail")},modifier=Modifier.fillMaxWidth().testTag("org-email"))
            OutlinedTextField(value=password,onValueChange={password=it;failed=false},singleLine=true,enabled=!busy,
                keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password),
                visualTransformation=PasswordVisualTransformation(),
                label={Text(if(english)"Password" else "Mot de passe")},modifier=Modifier.fillMaxWidth().testTag("org-password"))
            Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
                Checkbox(checked=personal,onCheckedChange={personal=it;failed=false},enabled=!busy,modifier=Modifier.testTag("personal-choice"))
                Text(if(english)"Create or open my private workspace" else "Créer ou ouvrir mon espace personnel")
            }
            if(personal){
                Text(if(english)"Only your own declarations. No access to company data." else "Cet espace contient vos déclarations personnelles. Il ne donne aucun accès aux données d’entreprise.")
            }else if(BuildConfig.ORG_SITE.isEmpty()){
                OutlinedTextField(value=site,onValueChange={site=it.trim().lowercase(Locale.ROOT).take(36);failed=false},
                    singleLine=true,enabled=!busy,isError=site.isNotEmpty()&&!validSite(site),
                    label={Text(if(english)"Site ID" else "Identifiant du site")},
                    supportingText={Text(if(english)"Leave blank if you have one site."
                        else "Laissez vide si vous êtes affecté à un seul site.")},
                    modifier=Modifier.fillMaxWidth().testTag("org-site"))
            }
            if(failed)Text(if(english)"Sign-in failed. Check your connection, credentials and site access."
                else "Connexion refusée. Vérifiez le réseau, vos identifiants et votre accès au site.",
                color=MaterialTheme.colorScheme.error,modifier=Modifier.testTag("org-error"))
            if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
            TermsNotice(organization=true,personal=personal)
            if(personal)Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
                Checkbox(checked=agreed,onCheckedChange={agreed=it},enabled=!busy,modifier=Modifier.testTag("personal-terms"))
                Text(if(english)"I accept the private workspace terms." else "J’accepte les conditions de l’espace personnel.")
            }
            Button(enabled=!busy && email.isNotBlank() && password.isNotEmpty() && (if(personal)agreed else site.isEmpty()||validSite(site)),
                modifier=Modifier.fillMaxWidth().testTag("org-continue"),onClick={
                    if(!busy){
                        busy=true
                        failed=false
                        val credential=password
                        password=""
                        scope.launch {
                            try { organizationSignIn(app,email,credential,if(personal)"" else site,personal) }
                            catch(cancelled:CancellationException){throw cancelled}
                            catch(_:Exception){failed=true}
                            finally{busy=false}
                        }
                    }
                }) { Text(if(personal){if(english)"Open my workspace" else "Ouvrir mon espace"} else if(english)"Continue" else "Continuer") }
        }
    }
}
