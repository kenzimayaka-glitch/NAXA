package cm.naxa.naxa360

import android.content.Context
import android.util.AtomicFile
import java.io.*
import java.time.LocalDate

// Shared by a reviewer and the named subject on this installation. Access is
// rechecked on every read and before the atomic replacement. No backup/export.
internal class InterviewArchive(context:Context,private val subject:String,private val plan:PerfPlan) {
    private companion object { val lock=Any() }
    private val decision=plan.decision
    private val score=decision.key
    private val partition=score.partition
    private fun packed(fields:List<String>)=ByteArrayOutputStream().also { bytes ->
        DataOutputStream(bytes).use { out -> fields.forEach { out.writeUTF(it) } }
    }.toByteArray()
    private val label="interview.v1."+bookHash(packed(listOf(partition.tenant,partition.site,
        partition.portfolio,subject,score.scoreId,score.version.toString())))
    private val digest=bookHash(packed(listOf(label,decision.reviewer,decision.explanation,decision.confirmed.toString(),
        decision.decided.toString(),plan.action,plan.due.toString())))
    private val storage=AtomicFile(File(context.noBackupFilesDir,label+".bin"))
    private fun encode(item:PerfInterview)=packed(listOf(digest,item.meeting.toString(),item.commitment,
        item.acknowledged?.toString().orEmpty(),item.followUp.orEmpty(),item.completed?.toString().orEmpty()))
    fun read(allowed:()->Boolean):PerfInterview? = synchronized(lock) {
        check(allowed())
        if(!storage.baseFile.exists() && !File(storage.baseFile.path+".bak").exists())null else {
            val raw=storage.openRead().use { file ->
                check(file.channel.size() in 29L..16384L)
                file.readBytes()
            }
            val item=DataInputStream(ByteArrayInputStream(BookVault.unseal(label,raw))).use {
                check(it.readUTF()==digest)
                val row=PerfInterview(plan,LocalDate.parse(it.readUTF()),it.readUTF(),
                    it.readUTF().takeIf(String::isNotEmpty)?.let(LocalDate::parse),
                    it.readUTF().takeIf(String::isNotEmpty),
                    it.readUTF().takeIf(String::isNotEmpty)?.let(LocalDate::parse))
                check(it.read()==-1)
                row
            }
            check(allowed())
            item
        }
    }
    fun replace(old:PerfInterview?,next:PerfInterview,allowed:()->Boolean) = synchronized(lock) {
        check(next.plan==plan && old==read(allowed))
        val encrypted=BookVault.seal(label,encode(next))
        check(allowed())
        BookVault.replace(storage,encrypted)
    }
}
