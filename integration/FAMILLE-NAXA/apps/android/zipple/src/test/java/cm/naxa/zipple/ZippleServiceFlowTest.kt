package cm.naxa.zipple

import org.junit.Assert.*
import org.junit.Test

class ZippleServiceFlowTest {
    @Test fun pickupIsOnlyCreatedInSnackBarAndRemainsDistinctFromTable() {
        assertEquals("table_create", ZippleServiceFlow.pointAction("restaurant", true))
        assertEquals("table_create", ZippleServiceFlow.pointAction("snack_bar", false))
        assertEquals("pickup_create", ZippleServiceFlow.pointAction("snack_bar", true))
    }
    @Test fun progressionUsesSuccessiveReadbackStatesAndStopsAfterHandover() {
        fun step(s: String) = ZippleServiceFlow.nextLine(s,"open","order","line",true,false)
        assertEquals("preparing",step("received"))
        assertEquals("ready",step("preparing"))
        assertEquals("served",step("ready"))
        assertNull(step("served"))
        assertNull(step("unknown"))
    }
    @Test fun serviceRoleCannotPrepareAndCancelledOrMalformedTicketCannotAdvance() {
        fun step(s: String, status: String = "open", item: String = "line", canServe: Boolean = true) =
            ZippleServiceFlow.nextLine(s,status,"order",item,false,canServe)
        assertNull(step("received"))
        assertNull(step("preparing"))
        assertEquals("served",step("ready"))
        assertNull(step("ready",status="cancelled"))
        assertNull(step("ready",item=""))
        assertNull(step("ready",canServe=false))
    }
}
