package cm.naxa.rh

import org.junit.Assert.assertEquals
import org.junit.Test

class AssignmentReadbackTest {
    private val scoped = AssignmentScope("qa-actor", "qa-tenant", "qa-site", "qa-session")
    private val expected = AssignmentSnapshot("qa-assignment", scoped, "qa-post", "2026-12-22")

    @Test fun verifiesExactReadback() {
        assertEquals(AssignmentEvidence.VERIFIED_READBACK, assignmentEvidence(scoped, expected, expected.copy()))
    }

    @Test fun refusesMissingReadbackAndPriorIdentity() {
        listOf(null, scoped.copy(tenant = "other"), scoped.copy(site = "other"),
            scoped.copy(actor = "other"), scoped.copy(session = "new")).forEach {
            assertEquals(AssignmentEvidence.UNVERIFIED, assignmentEvidence(it, expected, expected))
        }
        assertEquals(AssignmentEvidence.UNVERIFIED, assignmentEvidence(scoped, expected, null))
    }

    @Test fun rejectsDifferentAssignmentPostOrEffectiveDate() {
        listOf(expected.copy(id = "other"), expected.copy(post = "other"),
            expected.copy(effectiveDate = "2026-12-23"), expected.copy(scope = scoped.copy(site = "other")))
            .forEach {
                assertEquals(AssignmentEvidence.UNVERIFIED, assignmentEvidence(scoped, expected, it))
            }
    }
}
