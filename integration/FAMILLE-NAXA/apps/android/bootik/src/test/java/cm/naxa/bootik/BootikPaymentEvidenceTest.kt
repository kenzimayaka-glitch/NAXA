package cm.naxa.bootik
import org.junit.Test
import org.junit.Assert.*

class BootikPaymentEvidenceTest {
 private fun payer(amount:String,date:String="2026-12-20",suffix:String="") = SmsPaymentParser.parsePayer(
  "Your payment of $amount XAF to Fixture (600000000) was successful at $date 13:04:55. Financial transaction ID: ABCD100$suffix","mtn_momo")
 @Test fun englishFrenchAmounts(){
  assertEquals(5000,payer("5,000.00")?.amount)
  assertEquals(5000,payer("5 000,00")?.amount)
  for (bad in listOf("5,98","9 9","0","3.001 239","9999999999999")) assertNull(payer(bad))
 }
 @Test fun invalidDateAndAmbiguousEvidence(){
  assertNull(payer("5000","2026-02-30"))
  assertNull(payer("5000",suffix=" PIN 0000"))
  assertNull(payer("5000",suffix=" Financial transaction ID: 123456789"))
 }
 @Test fun refuseMixedOrdersAndPrivateCodes(){
  for(s in listOf(" ID transaction : ABCD23", " Financial Transaction ID: TEST234", " Code de sécurité 1234", " O.T.P. 1234", " one-time password 1234", " vous avez reçu 200 XAF"))assertNull(payer("5000",suffix=s))
 }
}
