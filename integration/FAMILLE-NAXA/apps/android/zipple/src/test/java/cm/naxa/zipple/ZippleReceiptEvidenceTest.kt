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
 @Test fun refuseMixedOrdersAndPrivateCodes(){
  for(s in listOf(" ID transaction : ABCD23", " Financial Transaction ID: TEST234", " Code de sécurité 1234", " O.T.P. 1234", " one-time password 1234", " vous avez reçu 200 XAF"))assertNull(receiptReference(msg("5000")+s,"mtn_momo",5000))
 }
}
