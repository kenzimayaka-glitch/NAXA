package cm.naxa.loyable

import org.junit.Assert.*
import org.junit.Test

class ReceiptExactnessTest {
    @Test fun amountsMustStayExactAcrossArchiveReload() {
        assertEquals(15000L,exactReceiptXaf("15000"))
        assertEquals(15000L,exactReceiptXaf(15000))
        assertEquals(9007199254740993L,exactReceiptXaf("9007199254740993"))
        for(v in listOf(null,-1,"15000.50",15000.9,"2e3","9223372036854775808",true))
            assertTrue(runCatching { exactReceiptXaf(v) }.isFailure)
    }
    @Test fun depositAdvanceAndRefundMustBalanceWithoutWraparound() {
        verifyReceiptBalance(1000,500,1500,true)
        verifyReceiptBalance(1500,500,1000,false)
        assertTrue(runCatching { verifyReceiptBalance(1000,500,1499,true) }.isFailure)
        assertTrue(runCatching { verifyReceiptBalance(500,501,-1,false) }.isFailure)
        assertTrue(runCatching { verifyReceiptBalance(Long.MAX_VALUE,1,0,true) }.isFailure)
    }
}
