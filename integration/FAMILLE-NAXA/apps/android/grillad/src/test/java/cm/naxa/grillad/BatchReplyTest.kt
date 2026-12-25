package cm.naxa.grillad

import org.junit.Assert.*
import org.junit.Test

class BatchReplyTest {
    @Test fun preserveOutboxUntilEveryLineReturns(){
        assertTrue(grilladBatchAcknowledged("event",3,"event",3,3))
        for(n in listOf(0,1,2,4,31)) assertFalse(grilladBatchAcknowledged("event",3,"event",3,n))
        assertFalse(grilladBatchAcknowledged("event",3,"event",null,3))
        assertFalse(grilladBatchAcknowledged("event",3,"event","3",3))
    }
    @Test fun rejectWrongBatchAndOutOfContractSizes(){
        assertFalse(grilladBatchAcknowledged("event",2,"other",2,2))
        assertFalse(grilladBatchAcknowledged("event",0,"event",0,0))
        assertFalse(grilladBatchAcknowledged("event",31,"event",31,31))
        assertTrue(grilladBatchAcknowledged("event",30,"event",30,30))
    }
}
