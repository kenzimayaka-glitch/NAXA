package cm.naxa.naxa360

import java.time.Instant
import org.json.JSONObject

private fun JSONObject.crmText(name:String)=(get(name) as String).also {
    require(it.isNotBlank() && it==it.trim() && it.none { c->c.isISOControl() })
}

private fun JSONObject.crmNumber(name:String):Long {
    val value=get(name)
    require(value is Int || value is Long)
    return (value as Number).toLong()
}

private fun JSONObject.crmFields(vararg expected:String) {
    require(keys().asSequence().toSet()==expected.toSet())
}

private fun JSONObject.crmRows(name:String):List<JSONObject> {
    val rows=getJSONArray(name)
    return List(rows.length()) { rows.getJSONObject(it) }
}

private inline fun <reified T:Enum<T>> JSONObject.crmSet(name:String):Set<T> {
    val values=getJSONArray(name)
    return List(values.length()) { enumValueOf<T>(values.get(it) as String) }
        .toSet().also { require(it.size==values.length()) }
}

// Only OfficeBinding's authenticated directory snapshot can supply these modules.
// The local mandate is opaque. The session owner invalidates it on directory change.
internal fun workspaceCrm(m:OrgMandate,epoch:Long,data:JSONObject,live:()->Boolean):List<WorkspaceLink> =
    workspaceCrm(m,epoch,data,live,java.time.Clock.systemUTC())

internal fun workspaceCrm(m:OrgMandate,epoch:Long,data:JSONObject,live:()->Boolean,clock:java.time.Clock):List<WorkspaceLink> =
    runCatching {
        val contract=when(m.role) {
            OrgRole.SELLER -> { require(m.permits(OrgRight.ROUTE)); true }
            OrgRole.CUSTOMER -> { require(m.permits(OrgRight.PORTAL)); true }
            OrgRole.MARKETING -> false
            else -> return emptyList()
        }
        require(m.permits(OrgRight.SELF) && live() && epoch>0)
        val name=if(contract) "contract" else "audience"
        val module=data.getJSONObject("modules").getJSONObject(name)
        val id=data.crmText("id")
        val subject=data.crmText("subject")
        val currency=data.crmText("currency")
        require(listOf(id,m.actor,m.scope.organization,m.scope.site).all(::validSite))
        require(data.get("enabled")==true && data.get("edition")==ORG_EDITION &&
            data.get("actor")==m.actor && data.get("organization")==m.scope.organization &&
            data.get("site")==m.scope.site && data.get("role")==m.role.name &&
            data.crmNumber("version")==epoch)
        require(module.get("mandate")==id && module.crmNumber("epoch")==epoch &&
            module.get("tenant")==m.scope.organization && module.get("site")==m.scope.site &&
            module.get("role")==m.role.name && module.get("actor")==m.actor &&
            module.get("subject")==subject && module.get("currency")==currency)
        val captured=Instant.ofEpochMilli(module.crmNumber("captured"))
        val until=Instant.ofEpochMilli(module.crmNumber("until"))
        require(captured>Instant.EPOCH && until<=Instant.ofEpochMilli(data.crmNumber("until")))
        fun current():Boolean = runCatching {
            val now=clock.instant()
            live() && !now.isBefore(captured) && now<until && now<m.until
        }.getOrDefault(false)
        require(current())
        val identity=CrmIdentity(m.scope,m.actor)
        val link=if(contract) crmContract(m,identity,module,captured,::current)
            else crmAudience(m,identity,module,captured,::current)
        listOf(link).filter { it.visible(m) }
    }.getOrDefault(emptyList())

private val crmBinding=arrayOf("actor","tenant","site","role","subject","mandate","epoch",
    "captured","until","currency","product","events")

private fun crmContract(m:OrgMandate,who:CrmIdentity,data:JSONObject,captured:Instant,
    current:()->Boolean):WorkspaceLink {
    data.crmFields(*crmBinding,"party","quote","revision","price","units","discount")
    val party=data.crmText("party")
    if(m.role==OrgRole.CUSTOMER) require(party==data.crmText("subject"))
    val offer=CrmOffer(CrmKey(m.scope,party),data.crmText("quote"),
        Math.toIntExact(data.crmNumber("revision")),data.crmText("product"),data.crmText("currency"),
        data.crmNumber("price"),Math.toIntExact(data.crmNumber("units")),data.crmNumber("discount"))
    require(data.getJSONArray("events").length()<=1024)
    val receipts=data.crmRows("events").map { row ->
        row.crmFields("at","action","source","reference","amount")
        val at=Instant.ofEpochMilli(row.crmNumber("at"))
        require(at<=captured)
        CrmProof(offer,CrmAction.valueOf(row.crmText("action")),row.crmText("source"),
            row.crmText("reference"),at,row.crmNumber("amount"))
    }
    val deal=CrmDeal.fromReceipt(who,offer,receipts,current)
    return WorkspaceLink(m,WorkspacePage.CONTRACT,{ current() }) {
        if(current()) CrmDealPanel(deal) {
            check(current())
            // Recheck the last attested event without issuing a signature.
            receipts.lastOrNull()
        } else JourneyDenied()
    }
}

private fun crmAudience(m:OrgMandate,who:CrmIdentity,data:JSONObject,captured:Instant,
    current:()->Boolean):WorkspaceLink {
    data.crmFields(*crmBinding,"campaign","channel","contacts")
    val grants=mutableMapOf<CrmKey,Set<CrmPermission>>()
    val contacts=data.crmRows("contacts").map { row ->
        row.crmFields("id","canonical","opposed","consent","permissions","stage")
        val key=CrmKey(m.scope,row.crmText("id"))
        val rights=row.crmSet<CrmPermission>("permissions")
        require(CrmPermission.READ in rights && CrmPermission.CAMPAIGN in rights)
        require(grants.put(key,rights)==null)
        CrmParty(key,row.crmText("canonical"),row.get("opposed") as Boolean,
            row.crmSet<CrmChannel>("consent"),DealStep.valueOf(row.crmText("stage")))
    }
    // Never count two records for the same person with potentially conflicting consent.
    require(contacts.map { it.canonical }.toSet().size==contacts.size)
    val query=CrmAudienceQuery(data.crmText("campaign"),data.crmText("product"),
        CrmChannel.valueOf(data.crmText("channel")),data.crmText("currency"),grants.keys)
    val workspace=CrmWorkspace(m.scope.organization,contacts) { actor,right,key ->
        actor===who && current() && right in grants[key].orEmpty() &&
            right in setOf(CrmPermission.READ,CrmPermission.CAMPAIGN,CrmPermission.IMPORT,CrmPermission.READ_INVOICE)
    }
    val batch=data.crmRows("events").map { row ->
        row.crmFields("id","party","at","channel","kind","cost")
        val key=CrmKey(m.scope,row.crmText("party"))
        val rights=grants.getValue(key)
        val channel=CrmChannel.valueOf(row.crmText("channel"))
        require(CrmPermission.IMPORT in rights &&
            (channel!=CrmChannel.INVOICE || CrmPermission.READ_INVOICE in rights))
        val at=Instant.ofEpochMilli(row.crmNumber("at"))
        require(at<=captured)
        CrmEvent(row.crmText("id"),key,query.product,at,channel,
            CrmEventKind.valueOf(row.crmText("kind")),query.id,row.crmNumber("cost"))
    }
    // Initialize the local projection before display, including costs and attribution.
    workspace.ingest(who,batch)
    workspace.campaign(who,query.id,query.product,query.channel,query.contacts)
    return WorkspaceLink(m,WorkspacePage.AUDIENCE,{ current() }) {
        if(current()) CrmCampaignPanel(workspace,who,query) { check(current()); batch }
        else JourneyDenied()
    }
}
