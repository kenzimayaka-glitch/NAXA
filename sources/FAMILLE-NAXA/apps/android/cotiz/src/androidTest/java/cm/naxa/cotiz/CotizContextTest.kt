package cm.naxa.cotiz
class CotizContextTest {
 @org.junit.Test fun importsAndRoutes() {
    val imports = FinanceImports()
    val debit = "b2_sms_debit"
    val credit = "b2_sms_credit"
    val first = imports.begin("g","c",debit,"sms_text")
    check(imports.current(first,"g","c",debit))
    check(!imports.current(first,"g","c",credit))
    check(!imports.current(first,"other","c",debit))
    check(!imports.current(first,"g","other",debit))
    val next = imports.begin("g","c",debit,"sms_text")
    check(!imports.current(first,"g","c",debit))
    imports.invalidate()
    check(!imports.current(next,"g","c",debit))
    check(runCatching { imports.begin("g","c",credit,"entries") }.isFailure)
    val action = "b2_statement_import"
    val preview = imports.begin("g","c",action,"entries")
    imports.begin("g","c",action,"entries")
    check(!imports.current(preview,"g","c",action))
    val basic = listOf("Accueil","Découvrir","Communautés","COTIZ ID","Profil")
    check(cotizTabs(basic)==basic)
    check(cotizTabs(basic+listOf("Finance","Tontines","Administration"))==listOf("Accueil","Découvrir","Tontines","Finance","Profil"))
    check(effectiveCotizPage("Finance",basic)=="Accueil")
    check(effectiveCotizPage("Administration",basic)=="Accueil")
 }
}
