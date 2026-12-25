package cm.naxa.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI

/** Route selection inside the signed variant's source. No live identity, device or sale. */
class DeltaAppLink9Test {
    private val office="10000000-0000-4000-8000-000000000001"
    private val item="30000000-0000-4000-8000-000000000002"
    private val offer="/offre/$office/$item"

    private fun checkLink(path:String, expected:NaxaNativeDeepLink){
        val origin=URI(BuildConfig.NAXA_BASE_URL)
        assertEquals("naxa-plus.naxa-home.workers.dev",origin.host)
        val input=NativeAccessInvitationPolicy.inboundMarketPath("https",origin.host,origin.host,path,null,null)
        assertEquals(path,input)
        assertEquals(expected,NaxaNativeDeepLinks.resolve(input,"client"))
        for(space in listOf("guest","admin","medical_exams","partner","pharmacy","livreur")){
            val target=NaxaNativeDeepLinks.resolve(input,space)
            assertTrue("$space should not route $path",target is NaxaNativeDeepLink.Unsupported)
            if(space=="guest"){
                assertEquals("Cette destination n’est pas encore disponible dans l’application Android.",
                    (target as NaxaNativeDeepLink.Unsupported).reason)
            }
        }
        println("ROUTAGE $path client -> ${expected.javaClass.simpleName}, 6 espaces non client écartés")
    }
    @Test fun eligibleClientGetsExactProductAndOffice(){
        checkLink(offer,NaxaNativeDeepLink.Product(item,office))
    }
    @Test fun eligibleClientGetsConnectedHealth(){
        checkLink("/suivi",NaxaNativeDeepLink.ClientPage(ConnectedHealthRoute))
    }
    @Test fun reservationReceiptRequiresOrderDetail(){
        checkLink("/reservation/$item/recu",NaxaNativeDeepLink.ClientPage(PatientOrderRoute(item)))
    }
    @Test fun invalidOfferDoesNotBecomeCatalogFallback(){
        for(path in listOf("/offre/invalide/$item","/offre/$office/","/offre/$office/incorrect","/offre/$office/$item/extra")){
            assertTrue(NaxaNativeDeepLinks.resolve(path,"client") is NaxaNativeDeepLink.Unsupported)
        }
        println("OFFRES_INCOMPLETES 4 refus")
    }
}