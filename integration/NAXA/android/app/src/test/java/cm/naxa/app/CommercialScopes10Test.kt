package cm.naxa.app
import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject

class CommercialScopes10Test {
 private val user="30000000-0000-4000-8000-000000000001"
 private val site="40000000-0000-4000-8000-000000000002"
 private val owner=NaxaProfile(user,"client",true)
 private fun line()=JSONObject().put("client_id",user).put("reservation_id",site)
    .put("pharmacie","Pilote").put("statut","payee").put("quantite",2).put("medicament","Article")
    .put("total_transaction",5000).put("total_ligne","2500.00")
 @Test fun oneTotalPerReservation() {
    val v=parsePaidLines(user,listOf(line(),line())).single()
    assertEquals(5000L,v.total)
    assertEquals(2,v.items.size)
 }
 @Test fun neverMixOwnersAmountsAndStatuses() {
    for((name,value) in listOf("client_id" to site,"statut" to "annulee","pharmacie" to "Autre","total_ligne" to "1.01","total_transaction" to "300","quantite" to "0")){
       assertTrue(name,runCatching {parsePaidLines(user,listOf(line(),line().put(name,value)))}.isFailure)
    }
 }
 @Test fun ratingScaleAndComment() {
    for(n in 0..6) {
        assertEquals(n in 4..5,validPersonalRating(n," "))
        assertEquals(n in 1..5,validPersonalRating(n,"a".repeat(500)))
        assertFalse(validPersonalRating(n,"a".repeat(501)))
    }
 }
 @Test fun deletionHasThreeIndependentChecks() {
    for(c in listOf("SUPPRIMER","supprimer","","SUPPRIMER ")) for(p in listOf("","fictif")) for(ok in listOf(false,true)){
        assertEquals(c=="SUPPRIMER"&&p.isNotEmpty()&&ok,allowAccountClosure(c,p,ok))
    }
 }
 @Test fun noAccountSwitchOrMissingScope() {
    val menus=setOf("my-account","cash-sections","dispensing-sections")
    for(role in listOf("client","pharmacien","caisse","responsable","admin","promoteur","livreur","comptable","inconnu")){
        val p=NaxaProfile(user,role,true,activePharmacyId=if(role=="client") null else site)
        val want=when(role){"client"->setOf("my-account");"caisse"->setOf("cash-sections");"pharmacien"->setOf("dispensing-sections");else->emptySet()}
        assertEquals(want,availableModules(p).keys.intersect(menus))
        assertEquals(emptySet<String>(),availableModules(p.copy(ageVerified=false)).keys.intersect(menus))
        for(m in menus) assertFalse(canOpenModule(p,ModuleRoute(m,"foreign")))
        if(role!="client") assertTrue(availableModules(p.copy(activePharmacyId=null)).keys.intersect(menus).isEmpty())
    }
    assertFalse(canManagePersonalAccount(owner.copy(role="promoteur")))
    assertFalse(canManagePersonalAccount(owner.copy(activeWorkspace="pharmacy")))
    assertFalse(canManagePersonalAccount(owner.copy(userId="")))
 }
}