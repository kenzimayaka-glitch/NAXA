package cm.naxa.naxa360

import org.json.JSONObject
import java.time.Duration
import java.time.Instant
import java.util.concurrent.atomic.AtomicBoolean

internal enum class ConnectorKind(val entity:String) {
    NAXAPLUS("pharmacy"),
    SECURITY("contract"),
    SERVICES("service"),
    HOTEL("booking"),
    LOYABLE("subscription"),
    BOOTIK("trade"),
    ZIPPLE("order"),
    GRILLAD("trade"),
    KIOSKO("outlet"),
    COTIZ("organisation"),
    JOBLY("company"),
    CAMPUS237("school"),
    WIDEMEET("meeting"),
    MYNAXA("lead"),
    PORTAL("lead"),
    ERP("invoice"),
    ODOO("order"),
    SALESFORCE("opportunity"),
    DYNAMICS("opportunity"),
    KOBO("survey"),
    GOOGLE("calendar"),
    MICROSOFT("calendar"),
    CSV("batch"),
    API("batch")
}

internal data class ConnectorSnapshot(
    val scope:OrgScope,val producer:ConnectorKind,val reference:String,
    val captured:Instant,val version:Int,val origin:String,val connected:Boolean
)

// The identity host supplies a fixed relative route and a transport factory with
// the same endpoint and identity policy. A response never supplies a URL.
// The host drops this entire reader and its displayed data on a scope change.
internal class ConnectorClient private constructor(
    private val owner:ReadSession,
    private val transport:ReadSession,
    private val scope:OrgScope,
    private val kind:ConnectorKind,
    private val prefix:String,
    val grant:String,
    private val expires:Instant,
    private val active:()->Boolean,
    private val clock:()->Instant
) {
    private val open=AtomicBoolean(true)
    private fun usable()=open.get() && owner.remaining()>0L && transport.remaining()>0L &&
        clock()<expires && runCatching { active() }.getOrDefault(false)

    fun discard() {
        open.set(false)
        transport.revoke()
    }

    // Invalidate local visibility before attempting remote revocation. The
    // boolean acknowledges the remote operation only, not merely local disposal.
    fun revoke():Boolean {
        if(!open.compareAndSet(true,false)) return false
        return try {
            val (code,body)=transport.post(prefix+"/revoke",JSONObject().put("grant",grant))
            code==200 && body!=null && body.opt("grant")==grant && body.opt("revoked")==true
        } finally {
            transport.revoke()
        }
    }

    private fun decode(body:JSONObject,key:String,maximumAge:Duration):ConnectorSnapshot {
        require(body.keys().asSequence().toSet()==setOf("org","site","grant","captured","data"))
        require(body.get("org")==scope.organization && body.get("site")==scope.site && body.get("grant")==grant)
        val captured=Instant.ofEpochMilli(body.get("captured") as Long)
        val age=Duration.between(captured,clock())
        require(!age.isNegative && age<=maximumAge)
        val row=body.getJSONObject("data")
        require(row.keys().asSequence().toSet()==setOf("producer","entity","reference","version","origin","connected"))
        require(row.get("producer")==kind.name && row.get("entity")==kind.entity && row.get("version")==1)
        val reference=kind.name+"/"+key
        require(row.get("reference")==reference)
        val origin=row.get("origin") as String
        require(policyCode(origin))
        return ConnectorSnapshot(scope,kind,reference,captured,1,origin,row.get("connected") as Boolean)
    }

    // Blocking transport. Call on an IO dispatcher. Never fall back to an older
    // result when the authority, response shape, window or source has changed.
    fun read(key:String,maximumAge:Duration):ConnectorSnapshot? {
        require(policyCode(key) && !maximumAge.isNegative)
        if(!usable()) { discard(); return null }
        val body=JSONObject().put("source",kind.name).put("entity",kind.entity)
            .put("key",key).put("org",scope.organization).put("version",1)
        val (code,reply)=transport.post(prefix+"/read",body)
        if(code==401 || code==403) { discard(); return null }
        if(code!=200 || reply==null || !usable()) return null
        val snapshot=runCatching { decode(reply,key,maximumAge) }.getOrNull() ?: return null
        return snapshot.takeIf { usable() }
    }

    companion object {
        fun issue(
            owner:ReadSession,root:String,scope:OrgScope,kind:ConnectorKind,
            active:()->Boolean,openSession:(String,Long)->ReadSession,
            clock:()->Instant=owner.clock::instant
        ):ConnectorClient {
            require(root.matches(Regex("(/[A-Za-z0-9_-]+)+")))
            check(active() && owner.remaining()>0L)
            val prefix=root+"/"+kind.name
            val request=JSONObject().put("org",scope.organization).put("site",scope.site).put("source",kind.name)
            val (code,reply)=owner.post(prefix+"/issue",request)
            check(code==200 && reply!=null)
            require(reply.keys().asSequence().toSet()==setOf("source","org","site","token","grant","expires"))
            require(reply.get("source")==kind.name && reply.get("org")==scope.organization && reply.get("site")==scope.site)
            val expires=reply.get("expires") as Long
            val grant=reply.get("grant") as String
            val token=reply.get("token") as String
            require(policyCode(grant) && validBearer(token) && Instant.ofEpochMilli(expires)>clock())
            check(active() && owner.remaining()>0L)
            val channel=openSession(token,expires)
            check(channel!==owner)
            val client=ConnectorClient(owner,channel,scope,kind,prefix,grant,Instant.ofEpochMilli(expires),active,clock)
            if(channel.endpoint!=owner.endpoint || !client.usable()) {
                client.discard()
                error("Unavailable connector")
            }
            return client
        }
    }
}
