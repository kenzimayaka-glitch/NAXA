package cm.naxa.kiosko

/** Presentation only. The authority rechecks the grant for every operation. */
internal class SiteTeamPolicy(owner: Boolean, write: Boolean, delegated: Boolean) {
    private val full = owner && write
    val local = !owner && write && delegated

    fun section(key: String): Boolean = when (key) {
        "staff", "attendance", "planning" -> full || local
        "pay" -> full
        else -> false
    }

    fun action(section: String, operation: String): Boolean =
        when (section) {
            "planning" -> (operation == "publish_shift" && (full || local)) ||
                (operation == "cancel_shift" && full)
            "staff" -> full && operation in setOf("create_staff_profile", "post_attendance",
                "revoke_staff_link", "link_staff_member")
            "pay" -> full && operation in setOf("prepare_pay", "approve_pay")
            else -> false
        }
}
