package cm.naxa.app

import org.junit.Test
import org.junit.Assert.*
import java.util.UUID

class CashDeltaR9Test {
    private val uid = "20000000-0000-4000-8000-000000000001"
    private val other = "20000000-0000-4000-8000-000000000002"
    private val office = "20000000-0000-4000-8000-000000000003"
    private val account = "20000000-0000-4000-8000-000000000004"
    private val current = NaxaProfile(uid,"caisse",true,activePharmacyId=office,activeWorkspace="pharmacy")
    @Test fun cashierHasAccessOnlyInActiveVerifiedPharmacy() {
        assertTrue(cashSectionAccess(current))
        for (invalid in listOf(current.copy(ageVerified=false), current.copy(activeWorkspace="partner"),
            current.copy(activeRole="client"), current.copy(activeRole="promoteur"),
            current.copy(activePharmacyId=null), current.copy(activePharmacyId="bad"), current.copy(userId="bad")))
            assertFalse(cashSectionAccess(invalid))
    }
    @Test fun sameVersionSameRefundKeyAcrossRetries() {
        val key = cashRefundKey(uid,office,account,500,"v1")
        assertEquals(key,UUID.fromString(key).toString())
        repeat(12){ assertEquals(key,cashRefundKey(uid,office,account,500,"v1")) }
    }
    @Test fun cashOperationsAreScopedToActorOfficeCreditAndRevision(){
        val keys=setOf(cashRefundKey(uid,office,account,500,"v1"),cashRefundKey(other,office,account,500,"v1"),
            cashRefundKey(uid,other,account,500,"v1"),cashRefundKey(uid,office,other,500,"v1"),
            cashRefundKey(uid,office,account,500,"v2"),cashRefundKey(uid,office,account,499,"v1"))
        assertEquals(6,keys.size)
    }
    @Test fun malformedScopeOrEmptyBalanceIsRejected(){
        assertTrue(runCatching{cashRefundKey(uid,office,"",500,"v2")}.isFailure)
        assertTrue(runCatching{cashRefundKey(uid,office,account,0,"v2")}.isFailure)
        assertTrue(runCatching{cashRefundKey(uid,office,account,500," ")}.isFailure)
    }
}
