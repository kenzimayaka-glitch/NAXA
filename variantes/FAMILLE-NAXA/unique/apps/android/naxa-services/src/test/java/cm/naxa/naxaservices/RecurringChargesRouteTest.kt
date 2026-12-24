package cm.naxa.naxaservices

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecurringChargesRouteTest {
    @Test fun recurringChargesRestoreOnlyTheExistingPromoterRight() {
        val roles = listOf(
            "promoter", "network_manager", "site_manager", "cashier", "receptionist",
            "hair_stylist", "pressing_operator", "stock_manager", "accountant", "workstation_manager",
            "unknown", ""
        )
        val activities = listOf(
            "autre", "pressing", "coiffure", "beaute", "parfumerie", "couture", "reparation",
            "menuiserie", "garage", "nettoyage", "domicile", "impression", "photo_evenementiel"
        )
        for (activity in activities) for (role in roles) {
            assertEquals("$role / $activity", role == "promoter",
                canAccessConfiguredRoute(AppRoute.CHARGES, role, activity))
        }
    }

    @Test fun localRouteEligibilityDoesNotBypassTheRoleGateOrChangeTabCount() {
        assertTrue(AppRoute.CHARGES in offlineLocalRoutes)
        assertFalse(canAccessConfiguredRoute(AppRoute.CHARGES, "network_manager", "pressing"))
        val allowed = AppRoute.values().filter {
            it in offlineLocalRoutes && canAccessConfiguredRoute(it, "promoter", "pressing")
        }.toSet()
        assertEquals(5, workspaceTabs(allowed).size)
        assertFalse(AppRoute.CHARGES in workspaceTabs(allowed))
    }
}
