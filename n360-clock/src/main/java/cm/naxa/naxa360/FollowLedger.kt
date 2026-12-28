package cm.naxa.naxa360

import androidx.compose.runtime.*
import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal enum class Health { UNKNOWN, ACTIVE, AT_RISK, DORMANT, INACTIVE }
internal enum class ContactEvidence { VISIT, REPLY, RENEWAL }
internal data class Touch(val contact: BookKey, val day: LocalDate, val source: ContactEvidence)
internal data class FollowRule(val version: Int, val months: Boolean, val riskDays: Int,
                               val dormancy: Int, val inactive: Int) {
    init {
        require(version > 0)
        require(dormancy in 1..(if(months) 60 else 1825))
        require(inactive in (dormancy+1)..(if(months) 120 else 3650))
        require(riskDays in 1 until if(months) dormancy * 28 else dormancy)
    }
    fun due(day: LocalDate, count: Int): LocalDate =
        if(months) day.plusMonths(count.toLong()) else day.plusDays(count.toLong())
}
internal data class FollowSnapshot(
    val owner: BookKey, val rule: FollowRule, val touch: Touch?, val status: Health,
    val dormantOn: LocalDate?, val inactiveOn: LocalDate?, val canContact: Boolean
)
internal data class FollowReview(val snapshot: FollowSnapshot, val day: LocalDate)

internal class FollowLedger(private val book: PersonalBook, private val today: () -> LocalDate) {
    var rules by mutableStateOf(listOf(FollowRule(1,true,60,3,5)))
        private set
    val rule get() = rules.last()
    var touches by mutableStateOf(listOf<Touch>())
        private set
    var reviews by mutableStateOf(listOf<FollowReview>())
        private set
    internal fun restore(state:BookImage) {
        rules=state.rules
        touches=state.touches
        reviews=state.reviews
    }
    fun configure(months: Boolean, risk: Int, dormant: Int, inactive: Int): Boolean {
        if (rules.size >= 100) return false
        val next = runCatching { FollowRule(rule.version+1, months,risk,dormant,inactive) }.getOrNull() ?: return false
        if(rule.copy(version=next.version)!=next) rules = rules + next
        return book.commit()
    }
    fun record(touch: Touch): Boolean {
        val customer = book.find(touch.contact) ?: return false
        if (customer.linkedTo != null || customer.step != DealStep.CUSTOMER ||
            touch.day.isAfter(today()) || touch.day.year !in 1900..9999 ||
            touch.source == ContactEvidence.VISIT || touches.size>=1000 || touch in touches) return false
        touches = touches + touch
        return book.commit()
    }
    fun snapshot(key: BookKey): FollowSnapshot? {
        val account = book.find(key) ?: return null
        if(account.linkedTo!=null || account.step!=DealStep.CUSTOMER) return null
        val date = today()
        val events = touches.filter { book.primary(it.contact)?.key===key } +
            book.timeline(key).filter { it.state==VisitState.DONE }.map {
                Touch(it.owner,it.start.atZone(book.zone).toLocalDate(),ContactEvidence.VISIT)
            }
        val last = events.filter { it.day<=date }.maxByOrNull { it.day }
        val dormant = last?.let { rule.due(it.day,rule.dormancy) }
        val inactive = last?.let { rule.due(it.day,rule.inactive) }
        val status = when {
            last==null -> Health.UNKNOWN
            inactive!=null && date>=inactive -> Health.INACTIVE
            dormant!=null && date>=dormant -> Health.DORMANT
            ChronoUnit.DAYS.between(last.day,date) >= rule.riskDays -> Health.AT_RISK
            else -> Health.ACTIVE
        }
        return FollowSnapshot(key,rule,last,status,dormant,inactive,book.permitted(key))
    }
    fun reviewed(s: FollowSnapshot) = reviews.any {
        it.snapshot.owner===s.owner && it.snapshot.touch==s.touch &&
            it.snapshot.rule==s.rule && it.snapshot.status==s.status
    }
    fun acknowledge(s: FollowSnapshot): Boolean {
        if(s.status !in listOf(Health.AT_RISK, Health.DORMANT, Health.INACTIVE) ||
            snapshot(s.owner)!=s || reviewed(s) || reviews.size>=1000) return false
        reviews=reviews+FollowReview(s,today())
        return book.commit()
    }
}
