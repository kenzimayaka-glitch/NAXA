package cm.naxa.naxa360

import android.content.Context
import android.util.AtomicFile
import java.io.*
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

private val journalLock=Any()
private const val MAX_ARCHIVE=8*1024*1024
private const val MAX_COUNT=100000

// Synchronous restore before the host exposes the new office. The directory
// remains the only source of identity, role, leads and invoice assignments.
internal fun bindWorkspaceJournal(context:Context,office:OrgOffice,mandate:OrgMandate,epoch:Long,
    mandateId:String,live:()->Boolean) =
    bindWorkspaceJournal(context,office,mandate,epoch,mandateId,live,java.time.Clock.systemUTC())

internal fun bindWorkspaceJournal(context:Context,office:OrgOffice,mandate:OrgMandate,epoch:Long,
    mandateId:String,live:()->Boolean,clock:java.time.Clock) {
    if(!mandate.permits(OrgRight.ROUTE) && !mandate.permits(OrgRight.PORTAL))return
    val scope=mandate.scope
    require(epoch>0 && listOf(scope.organization,scope.site,mandate.actor,mandateId).all(::validSite))
    fun allowed()=live() && clock.instant()<mandate.until
    check(allowed() && office.live(mandate))
    val identity=listOf(ORG_EDITION,scope.organization,scope.site,mandate.actor,
        mandate.role.name,mandateId,epoch.toString()).joinToString("|")
    val label="workspace.journal.v1."+bookHash(identity.toByteArray())
    val file=AtomicFile(File(context.noBackupFilesDir,"$label.bin"))
    fun read():ByteArray? {
        check(allowed())
        if(!file.baseFile.exists() && !File(file.baseFile.path+".bak").exists())return null
        return file.openRead().use {
            check(it.channel.size() in 29L..(MAX_ARCHIVE+28L))
            it.readBytes()
        }
    }
    val raw=synchronized(journalLock) { read() }
    var previous=raw?.let(::bookHash)
    val restored=if(raw==null) OfficeSnapshot() else decodeJournal(BookVault.unseal(label,raw),mandate)
    check(allowed())
    office.attachJournal(mandate,restored,::allowed) { snapshot ->
        synchronized(journalLock) {
            check(read()?.let(::bookHash)==previous)
            val bytes=encodeJournal(snapshot)
            check(bytes.size<=MAX_ARCHIVE)
            val sealedBytes=BookVault.seal(label,bytes)
            val hash=bookHash(sealedBytes)
            check(allowed())
            BookVault.replace(file,sealedBytes)
            previous=hash
        }
    }
}

private fun encodeJournal(snapshot:OfficeSnapshot):ByteArray {
    val bytes=ByteArrayOutputStream()
    DataOutputStream(bytes).use { out ->
        fun size(n:Int) { require(n in 0..MAX_COUNT); out.writeInt(n) }
        size(snapshot.routes.size)
        for((date,plan) in snapshot.routes) {
            out.writeLong(date.toEpochDay())
            size(plan.size)
            plan.forEach(out::writeUTF)
        }
        size(snapshot.reports.size)
        for(report in snapshot.reports) {
            require(report.status==OrgReview.SUBMITTED && report.reason==null)
            out.writeLong(report.day.toEpochDay())
            out.writeUTF(report.lead)
            out.writeUTF(report.outcome)
            out.writeUTF(report.reflection)
        }
        size(snapshot.ratings.size)
        for((ref,rating) in snapshot.ratings) {
            out.writeUTF(ref)
            out.writeInt(rating)
        }
        val withdrawal=snapshot.withdrawal
        out.writeBoolean(withdrawal!=null)
        if(withdrawal!=null) {
            out.writeUTF(withdrawal.request)
            out.writeUTF(withdrawal.receipt.orEmpty())
        }
    }
    return bytes.toByteArray()
}

private fun decodeJournal(bytes:ByteArray,m:OrgMandate):OfficeSnapshot =
    DataInputStream(bytes.inputStream()).use { input ->
        fun count()=input.readInt().also { require(it in 0..MAX_COUNT) }
        fun text()=input.readUTF().also { require(it.isNotBlank()) }
        fun note()=text().also { require(it.length<=500) }
        fun day()=LocalDate.ofEpochDay(input.readLong())
        val routes=mutableMapOf<LocalDate,List<String>>()
        repeat(count()) {
            val date=day()
            val plan=List(count()) { text() }
            require(plan.distinct().size==plan.size && routes.put(date,plan)==null)
        }
        val reports=List(count()) { OrgReport(m.actor,day(),text(),note(),note()) }
        require(reports.distinctBy { it.day to it.lead }.size==reports.size)
        val ratings=mutableMapOf<String,Int>()
        repeat(count()) {
            val ref=text()
            val value=input.readInt()
            require(value in 1..5 && ratings.put(ref,value)==null)
        }
        val withdrawal=if(input.readBoolean()) {
            val id=text()
            require(UUID.fromString(id).toString()==id)
            OrgWithdrawal(m.scope,m.actor,id,input.readUTF().ifEmpty { null })
        } else null
        check(input.read()==-1)
        OfficeSnapshot(routes,reports,ratings,withdrawal)
    }
