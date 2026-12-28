package cm.naxa.naxa360

import android.content.Context
import android.util.AtomicFile
import androidx.compose.runtime.*
import java.io.File
import java.nio.ByteBuffer
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.delay
import org.json.JSONObject

private fun JSONObject.exact(vararg keys:String) {
    require(this.keys().asSequence().toSet()==keys.toSet())
}
private fun JSONObject.whole(name:String,min:Long=1L,max:Long=Long.MAX_VALUE):Long {
    val raw=get(name)
    require(raw is Int || raw is Long)
    return (raw as Number).toLong().also { require(it in min..max) }
}
private fun JSONObject.code(name:String)=(get(name) as String).also { require(policyCode(it)) }
private fun JSONObject.rows(name:String,max:Int):List<JSONObject> {
    val array=getJSONArray(name)
    require(array.length() in 1..max)
    return List(array.length()) { array.getJSONObject(it) }
}
private fun fresh(at:Instant,age:Duration,clock:java.time.Clock):Boolean {
    val elapsed=Duration.between(at,clock.instant())
    return !elapsed.isNegative && elapsed<=age
}

// Device-local reservations for this edition and grant generation only. The
// limit is never reset on re-entry and a failed reservation produces no advice.
private val insightReservationLock=Any()
private class LocalAllowance(context:Context,identity:String,private val maximum:Int) {
    private val label="workspace.allowance.v1."+bookHash(identity.toByteArray())
    private val file=AtomicFile(File(context.noBackupFilesDir,"$label.bin"))
    fun reserve(allowed:()->Boolean) = synchronized(insightReservationLock) {
        check(allowed())
        val count=if(!file.baseFile.exists() && !File(file.baseFile.path+".bak").exists())0 else {
            val blob=file.openRead().use {
                check(it.channel.size()==32L)
                it.readBytes()
            }
            ByteBuffer.wrap(BookVault.unseal(label,blob)).int
        }
        check(count in 0 until maximum)
        val encrypted=BookVault.seal(label,ByteBuffer.allocate(4).putInt(count+1).array())
        check(allowed())
        BookVault.replace(file,encrypted)
    }
}

@Composable private fun WhileAuthorized(allowed:()->Boolean,content:@Composable ()->Unit) {
    var valid by remember { mutableStateOf(allowed()) }
    LaunchedEffect(Unit) {
        while(valid) {
            delay(500)
            valid=allowed()
        }
    }
    if(valid && allowed()) content() else JourneyDenied()
}

// Projection from the authenticated, scoped WorkspaceSource response only.
// No posted transactions, generated observations or actions outside the app.
internal fun workspaceInsights(context:Context,m:OrgMandate,epoch:Long,data:JSONObject,
    live:()->Boolean):List<WorkspaceLink> =
    workspaceInsights(context,m,epoch,data,live,java.time.Clock.systemUTC())

internal fun workspaceInsights(context:Context,m:OrgMandate,epoch:Long,data:JSONObject,live:()->Boolean,clock:java.time.Clock):List<WorkspaceLink> {
    val modules=data.optJSONObject("modules") ?: return emptyList()
    return try {
        val id=data.get("id") as String
        require(validSite(id) && listOf(m.actor,m.scope.organization,m.scope.site).all(::validSite))
        require(m.permits(OrgRight.SELF) && data.get("edition")==ORG_EDITION &&
            data.get("enabled")==true && data.get("role")==m.role.name && data.whole("version")==epoch &&
            data.get("organization")==m.scope.organization && data.get("site")==m.scope.site &&
            data.get("actor")==m.actor)
        val expires=minOf(m.until,Instant.ofEpochMilli(data.whole("until")))
        val portfolio=data.get("subject") as String
        require(portfolio.matches(Regex("[A-Za-z0-9][A-Za-z0-9_.:-]{0,127}")))
        val scope=PerfPartition(m.scope.organization,m.scope.site,portfolio)
        fun current()=runCatching { live() && clock.instant()<expires }.getOrDefault(false)
        check(current())
        when(m.role) {
            OrgRole.FINANCE -> {
                val ledger=modules.getJSONObject("ledger")
                ledger.exact("source","zone","captured","maxAgeSeconds","items")
                val source=ledger.code("source")
                val zone=ZoneId.of(ledger.get("zone") as String)
                val currency=data.get("currency") as String
                val captured=Instant.ofEpochMilli(ledger.whole("captured"))
                val maxAge=Duration.ofSeconds(ledger.whole("maxAgeSeconds"))
                val items=ledger.rows("items",500).map { row ->
                    if(row.has("refundOf"))row.exact("key","at","minor","refundOf")
                    else row.exact("key","at","minor")
                    FeedItem(scope,source,row.code("key"),Instant.ofEpochMilli(row.whole("at")),
                        currency,row.whole("minor"),if(row.isNull("refundOf"))null else row.code("refundOf"))
                }
                val batch=FeedBatch(scope,source,captured,items)
                fun allowed()=current() && fresh(captured,maxAge,clock)
                val grant=FeedGrant(scope,portfolio,source,epoch,expires,canPost=false)
                val feed=ScopedFeed({ token -> grant.takeIf { token==id && allowed() } },clock::instant)
                fun read()=feed.read(id,scope,source,currency,maxAge) { batch }
                read() // Detect conflicting keys, over-refunds and overflow before exposing the link.
                listOf(WorkspaceLink(m,WorkspacePage.LEDGER,{ it===m && allowed() }) {
                    WhileAuthorized(::allowed) {
                        MovementPanel(scope,epoch,zone,currency,::allowed,::read)
                    }
                })
            }
            OrgRole.ANALYST,OrgRole.DIRECTOR -> {
                val config=modules.getJSONObject("insights")
                config.exact("allowance","maxAgeSeconds","facts")
                val limit=config.whole("allowance",0,Int.MAX_VALUE.toLong()).toInt()
                val age=Duration.ofSeconds(config.whole("maxAgeSeconds"))
                val rows=config.rows("facts",Insight.entries.size)
                val facts=rows.associate { row ->
                    row.exact("kind","source","at","observed","threshold","inspected","population")
                    val kind=Insight.valueOf(row.get("kind") as String)
                    val observed=row.whole("observed",0,999999999999999L)
                    val population=row.whole("population",1,Int.MAX_VALUE.toLong())
                    val inspected=row.whole("inspected",1,population)
                    val fact=InsightFact(scope,row.code("source"),Instant.ofEpochMilli(row.whole("at")),
                        mapOf(kind.metric to observed.toString()),inspected.toInt(),population.toInt())
                    kind to (fact to row.whole("threshold",0))
                }
                require(facts.size==rows.size)
                fun allowed()=current() && facts.values.all { fresh(it.first.at,age,clock) }
                check(allowed())
                val identity=listOf(ORG_EDITION,scope.tenant,scope.site,m.actor,id,epoch.toString()).joinToString("|")
                val budget=LocalAllowance(context,identity,limit)
                val grant=InsightGrant(scope,m.actor,facts.keys,facts.values.map { it.first.source }.toSet(),
                    expires,limit,age)
                val desk=InsightDesk({ token -> grant.takeIf { token==id && allowed() } },clock::instant)
                listOf(WorkspaceLink(m,WorkspacePage.INSIGHTS,{ it===m && allowed() }) {
                    WhileAuthorized(::allowed) {
                        InsightJourneyPanel(desk,id,source={ kind ->
                            facts[kind]?.also { budget.reserve(::allowed) }
                        })
                    }
                })
            }
            else -> emptyList()
        }
    } catch(_:Exception) { emptyList() }
}
