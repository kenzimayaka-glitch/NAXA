package cm.naxa.naxaservices

internal sealed interface MeetingChange {
    data class Interaction(val action: String, val value: String?, val target: String?) : MeetingChange
}

internal data class PendingMeetingChange(val change: MeetingChange, val requestId: String)

/** Preserve the exact mutation across an uncertain response without adopting a different action. */
internal fun reserveMeetingChange(
    pending: PendingMeetingChange?,
    change: MeetingChange,
    newId: () -> String,
): PendingMeetingChange? {
    if (pending != null) return pending.takeIf { it.change == change }
    return PendingMeetingChange(change, newId())
}
