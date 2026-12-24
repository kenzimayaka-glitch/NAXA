package cm.naxa.rh

/** Android display guard only. This never grants a server permission or persists an assignment. */
internal data class AssignmentScope(val actor: String, val tenant: String, val site: String, val session: String)
internal data class AssignmentSnapshot(
    val id: String, val scope: AssignmentScope, val post: String, val effectiveDate: String
)
internal enum class AssignmentEvidence { VERIFIED_READBACK, UNVERIFIED }
internal fun assignmentEvidence(
    active: AssignmentScope?,
    expected: AssignmentSnapshot,
    readback: AssignmentSnapshot?
): AssignmentEvidence = if (
    active != null && active == expected.scope &&
    expected.id.isNotBlank() && expected.post.isNotBlank() && expected.effectiveDate.isNotBlank() &&
    expected == readback
) AssignmentEvidence.VERIFIED_READBACK else AssignmentEvidence.UNVERIFIED
