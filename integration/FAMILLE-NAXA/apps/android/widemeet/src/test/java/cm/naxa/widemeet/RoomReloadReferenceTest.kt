package cm.naxa.widemeet

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomReloadReferenceTest {
 private val requested=RoomReloadReference("room-a",17)
 @Test fun acceptsSameRoomAtSameOrNewerRevision() {
  assertTrue(requested.accepts("room-a",17))
  assertTrue(requested.accepts("room-a",18))
 }
 @Test fun rejectsOlderStateAndDifferentRoom() {
  assertFalse(requested.accepts("room-a",16))
  assertFalse(requested.accepts("room-b",18))
 }
}
