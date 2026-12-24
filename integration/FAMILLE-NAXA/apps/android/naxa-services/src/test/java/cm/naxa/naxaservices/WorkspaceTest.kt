package cm.naxa.naxaservices

import org.junit.Assert.*
import org.junit.Test

class WorkspaceTest {
    @Test fun noSalesAndMissingHistoryDiffer() {
        val series=listOf(0L,40L,0L).mapIndexed { i,v -> PerformancePoint("2026-12-1$i",v,0L,v,null) }
        assertEquals(listOf(null,40L,0L),coveredSales(series,2))
        assertTrue(coveredSales(series,0).all { it==null })
        assertEquals(listOf(0L,40L,0L),coveredSales(series,30))
    }
    @Test fun paymentEvidenceFollowsActualStatus() {
        assertEquals("Vente annulée.", paymentEvidence("cancelled","cash",false))
        assertEquals("Mobile Money recorded as received. No operator verification.",paymentEvidence("confirmed","mobile_money",true))
        assertEquals("Paiement en espèces enregistré.",paymentEvidence("confirmed","cash",false))
        assertTrue(paymentEvidence("pending","mobile_money",false).contains("ne confirme pas"))
        assertEquals("Payment requires verification.",paymentEvidence("","cash",true))
    }

    @Test fun gaugeUsesFractionsAndNeverInventsAGoal() {
        assertNull(goalFraction(125,0))
        assertEquals(0.01f,goalFraction(1,100)!!,0.0001f)
        assertEquals(0.75f,goalFraction(18,24)!!,0.0001f)
        assertEquals(1f,goalFraction(25,24)!!,0.0001f)
    }
    @Test fun tabsRespectAllAccessCombinations() {
        val roles = "promoter network_manager site_manager cashier receptionist hair_stylist pressing_operator stock_manager accountant workstation_manager unknown".split(" ")
        val profiles = "autre pressing coiffure beaute parfumerie couture reparation menuiserie garage nettoyage domicile impression photo_evenementiel".split(" ") + null
        for (role in roles) for (profile in profiles) for (offline in listOf(true,false)) {
            val allowed = AppRoute.values().filter {
                canAccessConfiguredRoute(it,role,profile) && if (offline) it in offlineLocalRoutes
                    else it !in setOf(AppRoute.LOCAL_SITES,AppRoute.LOCAL_ACCOUNT)
            }.toSet()
            val tabs = workspaceTabs(allowed)
            assertEquals("$role $profile $offline",5,tabs.size)
            assertEquals(5,tabs.distinct().size)
            assertTrue(allowed.containsAll(tabs))
            assertEquals(AppRoute.DASHBOARD,tabs.first())
            assertEquals(AppRoute.MENU,tabs.last())
        }
    }
}
