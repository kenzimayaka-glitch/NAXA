package cm.naxa.naxasecurity

import org.json.JSONObject

internal data class SecurityIncidentRead(
    val incidents: List<JSONObject>,
    val notes: List<JSONObject>,
)

/**
 * Project the two authorized reads together. The server still decides access;
 * this boundary only discards out-of-scope or orphan rows before local rendering.
 */
internal suspend fun securityReadIncidentSnapshot(
    site: SecurityNativeSite,
    read: suspend (resource: String) -> List<JSONObject>,
): SecurityIncidentRead {
    fun JSONObject.belongsToSite() =
        optString("organization_id") == site.organization && optString("site_id") == site.id

    val incidents = read("sec_incidents").filter {
        it.belongsToSite() && !it.isNull("id") && it.optString("id").isNotBlank()
    }
    val visibleIds = incidents.mapTo(mutableSetOf()) { it.optString("id") }
    val notes = read("sec_incident_notes").filter {
        it.belongsToSite() && !it.isNull("incident_id") && it.optString("incident_id") in visibleIds
    }
    return SecurityIncidentRead(incidents, notes)
}
