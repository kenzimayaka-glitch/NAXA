package cm.naxa.kiosko

fun main() {
    var checks = 0
    for (owner in listOf(false,true)) for (write in listOf(false,true))
        for (grant in listOf(false,true)) {
            val policy = SiteTeamPolicy(owner,write,grant)
            val full = write && owner
            val plan = write && (owner || grant)
            fun verify(actual: Boolean, expected: Boolean) {
                check(actual == expected)
                checks++
            }
            for (page in listOf("staff","attendance","planning")) verify(policy.section(page),plan)
            verify(policy.section("pay"),full)
            verify(policy.section("unknown"),false)
            verify(policy.action("planning","publish_shift"),plan)
            verify(policy.action("planning","cancel_shift"),full)
            verify(policy.action("staff","link_staff_member"),full)
            verify(policy.action("staff","post_attendance"),full)
            verify(policy.action("pay","approve_pay"),full)
            verify(policy.action("staff","publish_shift"),false)
            verify(policy.action("unknown","publish_shift"),false)
        }
    check(checks == 96)
    println("policy checks = "+checks)
}
