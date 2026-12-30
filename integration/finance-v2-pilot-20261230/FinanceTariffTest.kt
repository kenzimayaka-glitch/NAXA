package cm.naxa.finance

fun main(){
    data class Row(val code:String,val value:Int,val limit:Int,val unit:String,val start:Boolean,val version:Int,val expected:Boolean)
    val tests=listOf(
      Row("ACCESS",5000,2,"users_per_file",false,2,true),Row("PREMIUM",10000,5,"users_per_file",false,2,true),Row("PRO",25000,5,"independent_files",false,2,true),
      Row("ACCESS",7500,2,"users_per_file",false,2,false),Row("PREMIUM",15000,5,"users_per_file",false,2,false),Row("CABINET",35000,5,"independent_files",true,2,false),
      Row("BUSINESS",0,5,"independent_files",false,2,false),Row("PRO",25000,2,"independent_files",false,2,false),
      Row("PRO",25000,5,"users_per_file",false,2,false),Row("PRO",25000,5,"independent_files",true,2,false),
      Row("PRO",25000,5,"independent_files",false,1,false),Row("PREMIUM",10000,2,"users_per_file",false,2,false)
    )
    for (r in tests) check(runCatching {FinanceTariffV2.checked(r.code,r.value,r.limit,r.unit,r.start,r.version)}.isSuccess==r.expected)
    check(FinanceInstitutionContract.LEGACY.scopeRoute=="scope" && FinanceInstitutionContract.LEGACY.dossierRoute=="dossier" && FinanceInstitutionContract.LEGACY.navigationRoute=="navigation")
    check(FinanceInstitutionContract.V2.scopeRoute=="scope_v2" && FinanceInstitutionContract.V2.dossierRoute=="dossier_v2" && FinanceInstitutionContract.V2.navigationRoute=="navigation_v2")
    check(FINANCE_BUSINESS_REQUIRES_QUOTE)
    println("FINANCE_V2_MODEL_OK: 15 assertions")
}
