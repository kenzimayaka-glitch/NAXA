package cm.naxa.naxa360

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.json.JSONObject
import java.time.*
import java.util.concurrent.atomic.AtomicBoolean

// The directory is separate from the indicator receipt. Losing the directory
// disables its destinations, without ever upgrading an indicator-only user.
internal class WorkspaceSource(private val access:OrganizationAccess,private val session:ReadSession) {
    val clock get()=session.clock
    fun current()=session.authorizedFor(access)
    private fun scope()=JSONObject().put("actor",access.actor).put("organization",access.organization)
            .put("site",access.site).put("subject",access.subject).put("edition",ORG_EDITION)
    fun rules(data:JSONObject,request:JSONObject):Pair<Int,JSONObject?> {
        check(current())
        val p=JSONObject().put("scope",scope()).put("id",data.get("id"))
            .put("version",data.get("version")).put("request",request)
        return session.post(RULES_PATH,JSONObject().put("p",p)).also {check(current())}
    }
    fun support(data:JSONObject,request:JSONObject):JSONObject {
        check(current())
        val s=scope()
        val p=JSONObject().put("scope",s).put("id",data.get("id")).put("version",data.get("version")).put("request",request)
        val (status,response)=session.post(SUPPORT_PATH,JSONObject().put("p",p))
        check(current() && status==200 && response!=null && response.get("id")==data.get("id") &&
            response.getLong("version")==data.getLong("version"))
        val returned=response.getJSONObject("scope")
        require(s.keys().asSequence().all { returned.get(it)==s.get(it) })
        return response
    }
    fun survey(data:JSONObject,operation:String?):String? {
        check(current() && data.getString("role")=="CUSTOMER")
        val s=scope()
        val p=JSONObject().put("scope",s).put("id",data.get("id")).put("version",data.get("version"))
        if(operation!=null)p.put("operation",operation)
        val (status,body)=session.post("/rest/v1/rpc/naxa360_survey",JSONObject().put("p",p))
        check(status==200 && body!=null && current() && body.get("id")==data.get("id") &&
            body.getLong("version")==data.getLong("version"))
        val echoed=body.getJSONObject("scope")
        require(s.keys().asSequence().all { echoed.get(it)==s.get(it) })
        if(body.get("blocked")==false && operation==null)return null
        require(body.get("blocked")==true && validSite(body.getString("operation")))
        return body.getString("receipt").also {require(validSite(it))}
    }
    fun load():JSONObject? {
        check(current())
        val scope=scope()
        val (code,response)=session.post("/rest/v1/rpc/naxa360_workspace",JSONObject().put("p",scope))
        check(current() && code==200 && response!=null)
        require(scope.keys().asSequence().all { response.get(it)==scope.get(it) })
        if(response.get("enabled")==false)return null
        require(response.get("enabled")==true && validSite(response.getString("id")))
        require(response.getLong("until")>clock.millis())
        return response
    }
    fun expires(data:JSONObject)=Instant.ofEpochMilli(minOf(data.getLong("until"),access.expires))
}

internal const val RULES_PATH="/rest/v1/rpc/naxa360_rules"

private class OfficeBinding(val source:WorkspaceSource,val data:JSONObject,context:android.content.Context) {
    private val open=AtomicBoolean(true)
    private val scope=OrgScope(data.getString("organization"),data.getString("site"))
    private val actor=data.getString("actor")
    private val role=OrgRole.valueOf(data.getString("role"))
    private val rights=OrgRight.entries.filter {role in it.roles}.toSet()
    private val clock=source.clock
    val epoch=data.getLong("version").also {require(it>0L)}
    val mandate=OrgMandate(scope,actor,role,source.expires(data),rights)
    fun live()=open.get() && source.current() && clock.instant()<mandate.until
    fun close(){open.set(false)}
    private fun values(key:String):List<JSONObject> {
        val array=data.getJSONArray(key)
        require(array.length()<=500)
        return List(array.length()) {array.getJSONObject(it)}
    }
    private val leads=values("leads")
    private val invoices=values("invoices")
    init {
        require(leads.isEmpty() || mandate.permits(OrgRight.ROUTE))
        require(invoices.isEmpty() || mandate.permits(OrgRight.PORTAL))
    }
    @Volatile private var acknowledgement:String?=null
    var portalTick by mutableIntStateOf(0)
        private set
    val office=OrgOffice(OrgFeed(scope,data.getString("currency"),mapOf(actor to role),
        leads=leads.associate { it.getString("reference") to actor },
        invoices=invoices.map { OrgInvoice(actor,it.getString("reference"),it.getLong("amount")) }),
        clock,{it===mandate && live()},{withdrawal->
            if(live() && withdrawal.scope==scope && withdrawal.customer==actor)acknowledgement else null
        })
    init {
        bindWorkspaceJournal(context,office,mandate,epoch,data.getString("id"),::live,clock)
        refreshPortal()
    }
    fun refreshPortal() {
        if(role!=OrgRole.CUSTOMER)return
        check(live())
        val local=office.withdrawal(mandate)
        val receipt=source.survey(data,local?.takeIf{it.receipt==null}?.request)
        check(live())
        if(receipt!=null && local?.receipt==null) {
            acknowledgement=receipt
            if(local==null)office.withdraw(mandate)
            check(office.withdrawal(mandate)?.receipt==receipt)
            portalTick++
        }
    }
    val desk:PerfDesk?=run {
        val rows=values("points")
        if(rows.isEmpty())return@run null
        require(mandate.permits(OrgRight.DETAIL))
        val reader=PerfReader(PerfPartition(scope.organization,scope.site,data.getString("subject")),
            actor,data.getString("id"))
        val facts=rows.map { row->
            val day=LocalDate.parse(row.getString("day"))
            val metric=PerfMetric(row.getString("source"),row.getString("metric"),row.getInt("revision"),
                row.getString("unit"),PerfCadence.MONTH,PerfAggregation.TOTAL)
            val slice=PerfSlice(reader,metric.cadence.containing(day),PerfLens.valueOf(row.getString("lens")),
                row.getString("product"),metric)
            PerfLine(slice,row.getString("reference"),metric.version,day,row.getString("category"),
                row.getString("value").toBigDecimal())
        }
        val profile=PerfProfile(mandate,reader,facts.map {it.slice},true)
        PerfDesk(profile,clock,{ it===profile && live() }) { slice->facts.filter {it.slice==slice} }
    }
    val rules:RuleAccess?=data.optJSONObject("studio")?.let { studio ->
        require(role==OrgRole.ADMIN)
        val right=PolicyRight.valueOf(studio.getString("right"))
        require(right in setOf(PolicyRight.READ,PolicyRight.EDIT,PolicyRight.REVIEW,PolicyRight.PUBLISH))
        val template=PolicyProfile.parse(studio.getString("template"))
        require(template.currency==office.currency)
        val asOf=Instant.parse(studio.getString("asOf"))
        require(asOf<=clock.instant())
        val facts=studio.getJSONArray("facts")
        require(facts.length()<=500)
        val observations=List(facts.length()) { i->
            val row=facts.getJSONObject(i)
            PolicyFact(scope.organization,row.getString("id"),row.getString("source"),Instant.parse(row.getString("at")),
                row.getLong("minor"),office.currency)
        }
        require(observations.map { it.id }.distinct().size==observations.size)
        val ledger=RuleLedger(scope.organization,scope.site,actor,right) { body->
            check(live())
            source.rules(data,body).also {check(live())}
        }
        RuleAccess(mandate,ledger,template,observations,asOf,LocalDate.now(clock))
    }
    private fun atlas():List<WorkspaceLink> {
        val atlas=data.optJSONObject("atlas")?:return emptyList()
        require(role==OrgRole.DIRECTOR && atlas.length()>0)
        fun receipt()=JSONObject().put("org",scope.organization).put("site",scope.site).put("actor",actor)
            .put("role",role.name).put("proof",data.getString("id")).put("generation",Math.toIntExact(epoch))
            .put("served",clock.millis()).put("expires",mandate.until.toEpochMilli())
        val reader=MandateReader(receipt()) { action,request->
            val updated=source.load()
            if(!live() || updated==null || updated.toString()!=data.toString()) 403 to null
            else if(action=="check")200 to receipt()
            else {
                require(action=="producer")
                val lens=PerfLens.valueOf(request.getString("lens"))
                val batch=updated.getJSONObject("atlas").getJSONObject(lens.name)
                require(batch.getString("source")==lens.producer)
                200 to receipt().put("source",lens.producer).put("lens",lens.name)
                    .put("asOf",batch.getLong("asOf")).put("rows",batch.getJSONArray("rows"))
            }
        }
        return listOf(WorkspaceLink(mandate,WorkspacePage.ATLAS,{it===mandate && live()}) {
            ProducerAtlas(reader,epoch,86400000L)
        })
    }
    val links=listOf(WorkspaceLink(mandate,WorkspacePage.RIGHTS,{it===mandate && live()}) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)
            .testTag("workspace-rights-body"),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            JourneyHeading(journeyText("Mon mandat","My access","تفويضي"))
            Text(data.getString("label"))
            Text(journeyText("Site","Site","الموقع")+" · "+scope.site)
            Text(journeyText("Fin de validité","Valid until","صالح حتى")+" · "+
                mandate.until.atZone(ZoneId.systemDefault()).toLocalDateTime().withNano(0))
        }
    })+workspaceField(context,mandate,epoch,data.getString("id"),::live,data,clock)+atlas()+
        workspaceInsights(context,mandate,epoch,data,::live,clock)+workspaceCrm(mandate,epoch,data,::live,clock)+
        workspaceSupport(mandate,data,::live) {request->
            check(live())
            source.support(data,request).also { check(live()) }
        }
}

@Composable internal fun WorkspaceGate(source:WorkspaceSource,cockpit:@Composable ()->Unit) {
    val context=androidx.compose.ui.platform.LocalContext.current.applicationContext
    var office by remember { mutableStateOf<OfficeBinding?>(null) }
    var inside by remember { mutableStateOf(false) }
    var entering by remember { mutableStateOf(false) }
    var resolved by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    DisposableEffect(source){onDispose { office?.close() }}
    LaunchedEffect(attempt,inside) {
        do {
            try {
                val data=withContext(Dispatchers.IO){source.load()}
                ensureActive()
                val before=office
                if(data==null || !source.current()) {
                    before?.close()
                    office=null
                    inside=false
                } else if(before==null || before.data.toString()!=data.toString() || !before.live()) {
                    before?.close()
                    office=null
                    office=withContext(Dispatchers.IO) { OfficeBinding(source,data,context) }
                    if(before!=null)inside=false
                } else if(inside || entering) {
                    withContext(Dispatchers.IO) { before.refreshPortal() }
                }
                if(entering && office!=null)inside=true
                failed=false
            }catch(e:CancellationException){throw e}
            catch(_:Exception){
                office?.close()
                office=null
                inside=false
                failed=true
            }
            entering=false
            resolved=true
            if(inside)delay(4000)
        }while(inside && isActive)
    }
    val binding=office
    Column(Modifier.fillMaxSize()) {
        if(binding!=null && inside) {
            TextButton({inside=false},Modifier.testTag("workspace-home")) {
                Text(journeyText("Retour aux indicateurs","Back to indicators","العودة إلى المؤشرات"))
            }
            Box(Modifier.weight(1f)) {
                key(binding.portalTick) { ProfessionalWorkspace(binding.office,binding.mandate,binding.epoch,rules=binding.rules,desk=binding.desk,links=binding.links) }
            }
        }else{
            if(binding!=null) OutlinedButton({
                entering=true
                attempt++
            },Modifier.fillMaxWidth().padding(horizontal=16.dp).testTag("workspace-enter"),enabled=!entering) {
                Text(journeyText("Espace professionnel","Professional workspace","مساحة العمل"))
            } else if(resolved) TextButton({attempt++},
                Modifier.testTag(if(failed)"workspace-retry" else "workspace-reader-only")) {
                Text(if(failed)journeyText("Réessayer l’accès professionnel","Retry workspace access","إعادة محاولة الدخول")
                else journeyText("Lecture seule · Actualiser les droits","Read only · Refresh access","قراءة فقط · تحديث الصلاحيات"))
            }
            Box(Modifier.weight(1f)){cockpit()}
        }
    }
}
