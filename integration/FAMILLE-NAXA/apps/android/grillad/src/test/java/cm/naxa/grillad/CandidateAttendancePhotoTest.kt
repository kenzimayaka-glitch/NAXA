package cm.naxa.grillad
import org.junit.Assert.*
import org.junit.Test

class CandidateAttendancePhotoTest {
 @Test fun responseMustMatchRequestedProof(){
  val encoded="A".repeat(76)+"\n"+"B".repeat(16)
  assertEquals(encoded.replace("\n",""),attendancePhotoBody("A","A",encoded))
  for(id in listOf("B",null,9,""))assertTrue(runCatching{attendancePhotoBody("A",id,encoded)}.isFailure)
  for(raw in listOf("","A".repeat(466672),null,"AA=="))assertTrue(runCatching{attendancePhotoBody("A","A",raw)}.isFailure)
 }

 @Test fun rejectTruncatedReplacedAndOversizeJpeg(){
  val valid=ByteArray(32).apply{
   this[0]=(-1).toByte();this[1]=0xd8.toByte();this[2]=(-1).toByte()
   this[lastIndex-1]=(-1).toByte();this[lastIndex]=0xd9.toByte()
  }
  assertTrue(validAttendanceJpeg(valid))
  assertFalse(validAttendanceJpeg(valid.copyOf(31)))
  assertFalse(validAttendanceJpeg(valid.copyOf().apply{this[2]=0}))
  assertFalse(validAttendanceJpeg(valid.copyOf(350001).apply{this[lastIndex-1]=(-1).toByte();this[lastIndex]=0xd9.toByte()}))
 }
 @Test fun hideWhenRightsOrAvailabilityChangeDuringRead(){
  assertTrue(attendanceProofVisible(true,"A",listOf("A","B")))
  assertFalse(attendanceProofVisible(false,"A",listOf("A")))
  assertFalse(attendanceProofVisible(true,"A",listOf("B")))
  assertFalse(attendanceProofVisible(true,"A",listOf("A","A")))
  assertFalse(attendanceProofVisible(true,"",listOf("")))
 }
}
