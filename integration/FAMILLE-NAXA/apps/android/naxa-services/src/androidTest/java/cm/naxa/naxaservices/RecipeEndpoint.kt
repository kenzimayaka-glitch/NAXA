package cm.naxa.naxaservices

import androidx.test.platform.app.InstrumentationRegistry

internal fun isolatedRecipe() =
    InstrumentationRegistry.getArguments().getString("nsIsolated") == "true"

internal fun requireRecipeEndpoint() {
    val expected = if (isolatedRecipe()) {
        check(BuildConfig.DEBUG)
        "https://127.0.0.1:18443/functions/v1/naxa-services-auth"
    } else "https://idupfjbkwjcavyisxteo.supabase.co/functions/v1/naxa-services-auth"
    check(BuildConfig.AUTH_FUNCTION_URL == expected) { "Unexpected recipe environment" }
}
