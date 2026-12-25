package cm.naxa.paymentcompanion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SmsPaymentParserTest {
    @Test fun parsesOrangePayerSmsAndAmountReferencePhone() {
        val sms = "Paiement de NAXA reussi par 237690001122 sur le compte marchand. ID transaction: ABC123456, montant: 5 000 FCFA"
        val result = SmsPaymentParser.parsePayer(sms, "orange_money")
        assertEquals("payer_debit", result?.direction)
        assertEquals(5000, result?.amount)
        assertEquals("ABC123456", result?.reference)
        assertEquals("237690001122", result?.payerNumber)
        assertNull(result?.occurredAt)
    }

    @Test fun parsesMtnPayerSmsAndProviderDate() {
        val sms = "Votre paiement de 5000 XAF a NAXA (237650123456) a ete finalise a 2026-11-13 15:12:10. Identifiant de transaction financiere: MTN123456"
        val result = SmsPaymentParser.parsePayer(sms, "mtn_momo")
        assertEquals("payer_debit", result?.direction)
        assertEquals(5000, result?.amount)
        assertEquals("MTN123456", result?.reference)
        assertEquals("237650123456", result?.merchantNumber)
        assertEquals("2026-11-13T14:12:10Z", result?.occurredAt)
    }

    @Test fun rejectsUnrecognizedOrWrongChannelMessages() {
        assertNull(SmsPaymentParser.parsePayer("Bonjour, votre compte a ete consulte.", "orange_money"))
        assertNull(SmsPaymentParser.parsePayer("Paiement de NAXA reussi par 237690001122 ID transaction: ABC123456, montant: 5 000 FCFA", "mtn_momo"))
    }

    @Test fun parsesManualLocalDateUsingCameroonOffset() {
        assertEquals("2026-11-13T14:00:00Z", SmsPaymentParser.toIsoDateTime("2026-11-13 15:00"))
    }

    @Test fun previewDoesNotInflateAmountsOrNormalizeImpossibleDates() {
        fun preview(amount: String, date: String = "2026-12-25") = SmsPaymentParser.parsePayer(
            "Your payment of $amount XAF to Test (237650123456) was successful at $date 15:12:10. Financial Transaction ID: TEST0001", "mtn_momo")
        for (amount in listOf("5,000.00", "5 000", "5000,00", "5 000")) assertEquals(5000,preview(amount)?.amount)
        for (amount in listOf("0","5,05","2.50","2 44","1,000.000","2147483648")) assertNull(preview(amount))
        assertNull(preview("1000", "2026-02-30"))
    }
    @Test fun requireSingleReferenceAndNoCodes(){
        val msg="Your payment of 5000 XAF to Test (237650123456) was successful at 2026-12-25 15:12:10."
        assertNull(SmsPaymentParser.parsePayer(msg,"mtn_momo"))
        val sms=msg+" Financial Transaction ID: SINGLE1"
        assertEquals(5000,SmsPaymentParser.parsePayer(sms,"mtn_momo")?.amount)
        for(s in listOf(" ID transaction : ABCD23", " Financial Transaction ID: TEST234", " Code de sécurité 1234", " O.T.P. 1234", " one-time password 1234", " vous avez reçu 200 XAF"))assertNull(SmsPaymentParser.parsePayer(sms+s,"mtn_momo"))
    }
}
