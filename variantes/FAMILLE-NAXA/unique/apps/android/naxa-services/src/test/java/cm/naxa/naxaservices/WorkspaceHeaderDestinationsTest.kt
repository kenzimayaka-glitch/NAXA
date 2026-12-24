package cm.naxa.naxaservices

import org.junit.Assert.assertEquals
import org.junit.Test

class WorkspaceHeaderDestinationsTest {
    @Test
    fun placesAuthorizedContextualDestinationBeforeGlobalActions() {
        assertEquals(
            listOf(AppRoute.PURCHASES, AppRoute.NOTIFICATIONS, AppRoute.PROFILE),
            workspaceHeaderDestinations(
                AppRoute.STOCK,
                setOf(AppRoute.STOCK, AppRoute.PURCHASES, AppRoute.NOTIFICATIONS, AppRoute.PROFILE)
            )
        )
    }

    @Test
    fun omitsUnauthorizedContextualAndGlobalDestinations() {
        assertEquals(
            emptyList<AppRoute>(),
            workspaceHeaderDestinations(AppRoute.CUSTOMERS, setOf(AppRoute.CUSTOMERS))
        )
        assertEquals(
            listOf(AppRoute.PROFILE),
            workspaceHeaderDestinations(
                AppRoute.BILLING,
                setOf(AppRoute.BILLING, AppRoute.PROFILE)
            )
        )
    }

    @Test
    fun neverOffersCurrentDestinationAgain() {
        assertEquals(
            listOf(AppRoute.NOTIFICATIONS),
            workspaceHeaderDestinations(
                AppRoute.PROFILE,
                setOf(AppRoute.PROFILE, AppRoute.NOTIFICATIONS)
            )
        )
    }
}
