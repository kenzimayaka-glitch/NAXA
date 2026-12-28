package cm.naxa.naxa360

import org.junit.Assert.*
import org.junit.Test

class OrganizationProfileTest {
    private val project="a".repeat(20)
    private val publishable="sb_publishable_"+"x".repeat(25)
    private val site="00000000-0000-4000-8000-000000000002"

    @Test fun organizationProfileRequiresAnExplicitTargetAndOnlyAPublicKey(){
        assertTrue(organizationProfile(project,publishable,site,""))
        assertTrue(organizationProfile(project,publishable,"",""))
        for(key in listOf("","sb_secret_"+"x".repeat(25),"old-jwt"))
            assertFalse(organizationProfile(project,key,site,""))
        for(host in listOf("","host.invalid","https://host.invalid","a".repeat(19)+"_"))
            assertFalse(organizationProfile(host,publishable,site,""))
        assertFalse(organizationProfile(project,publishable,"all",""))
        assertFalse(organizationProfile(project,publishable,"00000000-0000-0000-0000-000000000000",""))
    }

    @Test fun managedDevicesCannotFallBackToPasswordAuthentication(){
        assertFalse(organizationProfile(project,publishable,site,"https://managed.invalid"))
        assertFalse(organizationProfile(project,publishable,"","https://managed.invalid"))
    }
}
