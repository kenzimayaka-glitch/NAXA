package cm.naxa.campus237

/** Qualification of a reservation request, not assignment of a copy or proof of persistence. */
internal object PhysicalLibraryReservation {
    data class Title(val id: String, val school: String, val active: Boolean)
    data class Pupil(val id: String, val school: String, val active: Boolean, val eligible: Boolean)
    data class Actor(val id: String, val school: String, val role: String)
    data class Entry(val id: String, val school: String, val title: String, val pupil: String, val state: String)
    sealed interface Result
    data class Rejected(val reason: String) : Result
    data class ReadyForServerQueue(val request: Entry, val indicativePosition: Int, val requestedAt: Long) : Result
    
    fun prepare(title: Title, pupil: Pupil, actor: Actor, request: Entry, queue: List<Entry>, now: Long): Result {
        fun valid(id: String) = id.isNotEmpty() && id.trim() == id
        if (!listOf(title.id, title.school, pupil.id, actor.id, request.id).all(::valid) ||
            !title.active || !pupil.active || !pupil.eligible || actor.role != "librarian" ||
            pupil.school != title.school || actor.school != title.school || request.school != title.school ||
            request.title != title.id || request.pupil != pupil.id || request.state != "waiting" ||
            now !in 0..9_007_199_254_740_991L
        ) return Rejected("INVALID_RESERVATION")
        val seen = mutableSetOf(request.id)
        var ahead = 0
        for (item in queue) {
            if (!valid(item.id) || !valid(item.pupil) || !seen.add(item.id) ||
                item.school != title.school || item.title != title.id ||
                item.state !in setOf("waiting", "allocated", "cancelled", "fulfilled")
            ) return Rejected("INVALID_QUEUE")
            if (item.state == "waiting" || item.state == "allocated") {
                if (item.pupil == pupil.id) return Rejected("ALREADY_RESERVED")
                ahead++
            }
        }
        return ReadyForServerQueue(request, ahead + 1, now)
    }
}
