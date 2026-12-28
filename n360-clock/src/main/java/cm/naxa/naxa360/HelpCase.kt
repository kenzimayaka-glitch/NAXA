package cm.naxa.naxa360

import java.time.Instant

internal enum class HelpStage { OPEN, ESCALATED, RESOLVED, REOPENED }
internal data class HelpEvent(val stage:HelpStage,val at:Instant,val actor:AccountSpace)
internal data class HelpVersion(val number:Int,val reference:String,val keepUntil:Instant)
internal data class HelpSnapshot(val stage:HelpStage,val mine:Boolean,val rated:Boolean,val files:List<HelpVersion>)
internal class HelpCase(private val security:SessionBoundary,ownerSession:AccessLease,
    private val delegated:(AccountSpace,AccountSpace)->Boolean,
    private val erase:(AccountSpace,String)->Boolean) {
    private val owner=security.owner(ownerSession)
    private val events=mutableListOf(HelpEvent(HelpStage.OPEN,security.instant(),owner))
    private val versions=mutableMapOf<Int,HelpVersion>()
    private val references=mutableSetOf<String>()
    private var survey:Int?=null
    private fun actor(session:AccessLease):AccountSpace {
        val who=security.owner(session)
        check(who==owner || (who.tenant==owner.tenant && who.site==owner.site && delegated(owner,who)))
        return who
    }
    @Synchronized fun snapshot(session:AccessLease):HelpSnapshot {
        val mine=actor(session)==owner
        return HelpSnapshot(events.last().stage,mine,mine && survey!=null,
            if(mine) versions.values.sortedBy { it.number } else emptyList())
    }
    @Synchronized fun verify(session:AccessLease,version:Int,ticket:AttachmentTicket) {
        check(actor(session)==owner)
        val file=security.resolve(session,ticket)
        check(file.owner==owner && versions.getValue(version).reference==file.reference)
    }
    @Synchronized fun history(session:AccessLease):List<HelpEvent> {
        actor(session)
        return events.toList()
    }
    @Synchronized fun move(session:AccessLease,next:HelpStage) {
        val who=actor(session)
        val current=events.last().stage
        check(when(next) {
            HelpStage.ESCALATED -> current==HelpStage.OPEN || current==HelpStage.REOPENED
            HelpStage.RESOLVED -> who!=owner && current!=HelpStage.RESOLVED
            HelpStage.REOPENED -> who==owner && current==HelpStage.RESOLVED
            HelpStage.OPEN -> false
        })
        events+=HelpEvent(next,security.instant(),who)
    }
    @Synchronized fun rate(session:AccessLease,score:Int) {
        check(actor(session)==owner && events.last().stage==HelpStage.RESOLVED && survey==null)
        require(score in 1..5)
        survey=score
    }
    @Synchronized fun canMeet(session:AccessLease,consent:(AccountSpace)->Boolean):Boolean {
        val who=actor(session)
        return consent(owner) && who==actor(session)
    }
    @Synchronized fun attach(session:AccessLease,ticket:AttachmentTicket,until:Instant):HelpVersion {
        check(actor(session)==owner && until>=security.instant())
        val file=security.resolve(session,ticket)
        check(file.owner==owner && references.add(file.reference))
        val version=HelpVersion(references.size,file.reference,until)
        versions[version.number]=version
        return version
    }
    @Synchronized fun open(session:AccessLease,version:Int):AttachmentTicket {
        check(actor(session)==owner)
        return security.issue(session,versions.getValue(version).reference)
    }
    @Synchronized fun remove(session:AccessLease,version:Int) {
        check(actor(session)==owner)
        val file=versions.getValue(version)
        check(security.instant()>=file.keepUntil && erase(owner,file.reference))
        security.forget(owner,file.reference)
        versions.remove(version)
    }
}
