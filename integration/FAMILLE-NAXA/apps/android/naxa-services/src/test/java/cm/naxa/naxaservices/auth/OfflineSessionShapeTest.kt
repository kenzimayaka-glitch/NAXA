package cm.naxa.naxaservices.auth

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import org.json.JSONArray

class OfflineSessionShapeTest {
    private val account=AuthAccount("m","Test","promoter","o","Org","multi_site_network","fr",listOf("1","2"),emptyList(),"pressing",setOf("terms:2026-11-v1","privacy:2026-11-v1"),true,true)
    private fun proof()=JSONObject().put("version",1).put("level","organization")
        .put("member_id","m").put("organization_id","o").put("role_code","promoter")
        .put("business_mode","multi_site_network").put("session_id","session")
        .put("site_ids",JSONArray(listOf("2","1")))
    @Test fun reloadedSitesMustMatchWithoutCoercion(){
        assertTrue(OfflineSessionPolicy.scopeAllowed(account,proof(),"session"))
        for(values in listOf(listOf(1,"2"),listOf("1","1"),listOf("1",JSONObject.NULL),listOf("2","1","3"))){
            assertFalse(OfflineSessionPolicy.scopeAllowed(account,proof().put("site_ids",JSONArray(values)),"session"))
        }
    }
    @Test fun wrongVersionOrInvalidSiteCannotBeRestored(){
        for(version in listOf(1.9,"1",0,2)) assertFalse(OfflineSessionPolicy.scopeAllowed(account,proof().put("version",version),"session"))
        for(site in listOf("null"," 1","1 ","")) {
            val solo=account.copy(businessMode="solo",activeSiteIds=listOf(site))
            assertFalse(OfflineSessionPolicy.scopeAllowed(solo,null,null))
        }
    }
}
