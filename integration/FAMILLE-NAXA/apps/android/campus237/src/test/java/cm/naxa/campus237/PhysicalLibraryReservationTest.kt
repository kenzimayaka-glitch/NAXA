package cm.naxa.campus237

import org.junit.Assert.assertEquals
import org.junit.Test
import cm.naxa.campus237.PhysicalLibraryReservation as Policy

class PhysicalLibraryReservationTest {
    private val title = Policy.Title("ref-a", "school-a", true)
    private val pupil = Policy.Pupil("pupil-a", "school-a", true, true)
    private val actor = Policy.Actor("staff-a", "school-a", "librarian")
    private val request = Policy.Entry("r1", title.school, title.id, pupil.id, "waiting")
    private val earlier = request.copy(id = "r2", pupil = "pupil-b")

    @Test fun positionCountsOnlyLiveEntriesAndIsNotAnAllocation() {
        assertEquals(Policy.ReadyForServerQueue(request, 2, 60), Policy.prepare(title, pupil, actor, request,
            listOf(earlier, earlier.copy(id = "r3", state = "fulfilled")), 60))
    }
    @Test fun foreignSchoolAndRoleDenied() {
        val denied = Policy.Rejected("INVALID_RESERVATION")
        assertEquals(denied, Policy.prepare(title, pupil, actor.copy(school = "school-b"), request, emptyList(), 0))
        assertEquals(denied, Policy.prepare(title, pupil, actor.copy(role = "family"), request, emptyList(), 0))
    }
    @Test fun duplicateStudentAndInvalidQueueDenied() {
        assertEquals(Policy.Rejected("ALREADY_RESERVED"), Policy.prepare(title, pupil, actor, request,
            listOf(earlier.copy(pupil = pupil.id)), 0))
        assertEquals(Policy.Rejected("INVALID_QUEUE"), Policy.prepare(title, pupil, actor, request,
            listOf(earlier, earlier), 0))
    }
}
