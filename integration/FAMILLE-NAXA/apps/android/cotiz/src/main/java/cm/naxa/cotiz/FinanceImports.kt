package cm.naxa.cotiz

internal class FinanceImports {
    class Target(val group: String, val cycle: String, val action: String, val field: String)
    private var active: Target? = null
    fun begin(group: String, cycle: String, action: String, field: String): Target {
        require(group.isNotBlank() && cycle.isNotBlank())
        require(when (field) {
            "entries" -> action == "b2_statement_import"
            "sms_text" -> action == "b2_sms_debit" || action == "b2_sms_credit"
            else -> false
        })
        return Target(group, cycle, action, field).also { active = it }
    }
    fun current(target: Target, group: String, cycle: String, action: String) =
        target === active && group == target.group && cycle == target.cycle && action == target.action
    fun invalidate() { active = null }
}
