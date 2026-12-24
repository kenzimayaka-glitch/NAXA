package cm.naxa.naxaservices

import org.junit.Assert.assertEquals
import org.junit.Test

class Bulk1NativeAccessContractTest {
    @Test fun promoterOnlyRoutesAreNeverGrantedToAnotherLocalRole() {
        val activities = listOf(null, "pressing", "coiffure", "parfumerie", "nettoyage")
        val roles = listOf("promoter", "network_manager", "site_manager", "cashier", "receptionist",
            "hair_stylist", "pressing_operator", "stock_manager", "accountant", "workstation_manager", "unknown", "")
        for (route in listOf(AppRoute.CHARGES, AppRoute.CUSTOMER_PROMOTIONS, AppRoute.SUBSCRIPTIONS)) {
            for (role in roles) for (activity in activities) {
                assertEquals("$route/$role/$activity", role == "promoter",
                    canAccessConfiguredRoute(route, role, activity))
            }
        }
    }

    @Test fun existingRoleAndActivityBothConstrainDirectModuleAccess() {
        assertEquals(true, canAccessConfiguredRoute(AppRoute.PRESSING, "pressing_operator", "pressing"))
        assertEquals(false, canAccessConfiguredRoute(AppRoute.PRESSING, "pressing_operator", "coiffure"))
        assertEquals(false, canAccessConfiguredRoute(AppRoute.PRESSING, "cashier", "pressing"))
        assertEquals(true, canAccessConfiguredRoute(AppRoute.PURCHASES, "stock_manager", "parfumerie"))
        assertEquals(false, canAccessConfiguredRoute(AppRoute.PURCHASES, "cashier", "parfumerie"))
        assertEquals(true, canAccessConfiguredRoute(AppRoute.WORK_ORDERS, "receptionist", "coiffure"))
        assertEquals(false, canAccessConfiguredRoute(AppRoute.WORK_ORDERS, "receptionist", "pressing"))
    }
}
