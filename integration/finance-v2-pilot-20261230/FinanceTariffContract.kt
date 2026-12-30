package cm.naxa.finance

/** Explicit wire selection. Legacy is retained until the cumulative client is admitted. */
internal enum class FinanceInstitutionContract(
    val scopeRoute:String,val dossierRoute:String,val navigationRoute:String
) {
    LEGACY("scope","dossier","navigation"),
    V2("scope_v2","dossier_v2","navigation_v2")
}

/** Fixed monthly tariff data; no role or right is inferred from an offer. */
internal enum class FinanceTariffV2(val monthly:Int,val allowance:Int,val unit:String) {
    ACCESS(5000,2,"users_per_file"),
    PREMIUM(10000,5,"users_per_file"),
    PRO(25000,5,"independent_files");

    companion object {
        fun checked(name:String,monthly:Int,allowance:Int,unit:String,starting:Boolean,pricingRevision:Int):FinanceTariffV2 {
            val result=valueOf(name)
            require(pricingRevision==2 && !starting && result.monthly==monthly &&
                result.allowance==allowance && result.unit==unit)
            return result
        }
    }
}

/** Business is quoted separately; it is never a zero-cost fixed plan. */
internal const val FINANCE_BUSINESS_REQUIRES_QUOTE=true
