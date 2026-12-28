package cm.naxa.naxa360

import android.content.Context
import android.util.AtomicFile
import java.io.*
import java.time.Instant

// Receipt is tied to the immutable incident, including site and escalation date.
// Rebuilding an incident with a different schedule must not reuse a previous receipt.
internal class IncidentInbox(context:Context,private val event:AutoIncident,route:AutoRoute,
    private val authorized:(AutoIncident,String)->Boolean) {
    private companion object {val lock=Any()}
    private val alerts=AutoAlerts(event.scope,mapOf(event.kind to route),authorized).also {it.register(event)}
    private fun packed(vararg fields:String)=ByteArrayOutputStream().also { bytes->
        DataOutputStream(bytes).use { out->fields.forEach {out.writeUTF(it)} }
    }.toByteArray()
    private val label="incident.v1."+bookHash(packed(event.scope.tenant,event.scope.site,event.scope.contact,event.id))
    private val stamp=bookHash(packed(label,event.kind.name,event.opened.toString(),event.escalation.toString(),
        route.initial,route.supervisor))
    private val file=AtomicFile(File(context.noBackupFilesDir,label+".bin"))
    private fun acknowledged():Boolean {
        if(!file.baseFile.exists() && !File(file.baseFile.path+".bak").exists())return false
        val data=file.openRead().use { require(it.channel.size() in 29L..8192L);it.readBytes() }
        DataInputStream(ByteArrayInputStream(BookVault.unseal(label,data))).use {
            check(it.readUTF()==stamp && it.readUTF().isNotBlank())
            check(Instant.parse(it.readUTF())>=event.opened && it.read()==-1)
        }
        return true
    }
    fun visible(actor:String,now:Instant):Boolean=synchronized(lock) {
        actor in alerts.recipients(event,now) && !acknowledged() && authorized(event,actor)
    }
    fun acknowledge(actor:String,now:Instant):Boolean=synchronized(lock) {
        require(actor in alerts.recipients(event,now))
        if(acknowledged())false else {
            val bytes=BookVault.seal(label,packed(stamp,actor,now.toString()))
            check(authorized(event,actor))
            BookVault.replace(file,bytes)
            true
        }
    }
}
