package cm.naxa.zipple
import org.junit.Test
import org.junit.Assert.*

class ZippleReceiptEvidenceTest {
 private fun msg(amount:String,date:String="2026-12-24") =
  "You have received $amount XAF from Test (600000001) to your Mobile Money account at $date 12:34:56. Financial transaction ID: QA-123456."
 @Test fun neverInflateOrJoinReceipts(){
  assertEquals("QA123456",receiptReference(msg("5,000.00"),"mtn_momo",5000))
  assertNull(receiptReference(msg("5,000.00"),"mtn_momo",500000))
  assertNull(receiptReference(msg("5000.65"),"mtn_momo",5000))
  assertNull(receiptReference(msg("5000","2026-02-31"),"mtn_momo",5000))
  assertNull(receiptReference(msg("5000")+" "+msg("5000"),"mtn_momo",5000))
  assertNull(receiptReference(msg("5000")+" OTP 1234","mtn_momo",5000))
 }
}
