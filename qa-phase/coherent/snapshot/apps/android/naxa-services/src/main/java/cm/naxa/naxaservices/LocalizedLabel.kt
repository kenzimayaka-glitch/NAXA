package cm.naxa.naxaservices

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

/** A label is localized explicitly at the display boundary, never by translating business data. */
@Composable
internal fun localizedLabel(fr: String, en: String, ff: String): String =
    when (LocalConfiguration.current.locales[0].language) {
        "en" -> en
        "ff" -> ff
        else -> fr
    }

// Never render a transport exception, path, server response or SQL message in a notice.
internal enum class UiFailure(private val fr: String, private val en: String, private val ff: String) {
    LOGIN("Connexion impossible. Vérifiez vos identifiants.", "Could not sign in. Check your credentials.", "Naatgol waawataa. Ƴeew humpito naatgol maa."),
    CONNECT("Connexion indisponible. Vérifiez le réseau.", "Unable to connect. Check your connection.", "Ceŋol heɓotaako. Ƴeew laylaytol."),
    EXPIRED("Session expirée. Reconnectez-vous.", "Session expired. Sign in again.", "Sahaa naatgol gasii. Naat kadi."),
    FORBIDDEN("Accès refusé. Vérifiez vos droits.", "Access denied. Check your permissions.", "Yamiroore alaa. Ƴeew yamiroore maa."),
    CONFLICT("Les données ont changé. Actualisez avant de continuer.", "Data changed. Refresh before continuing.", "Humpito waylii. Hesɗitin hade maa jokkude."),
    WAIT("Trop de demandes. Réessayez plus tard.", "Too many requests. Try again later.", "Ɗaɓɓitaaji keewii. Enndit yeeso."),
    SAVE("Enregistrement impossible. Vérifiez les informations saisies.", "Could not save. Check the information entered.", "Danndugol waawataa. Ƴeew ko naatnu-ɗaa."),
    CHANGE("Modification impossible. Vérifiez l’état actuel.", "Could not update. Check the current status.", "Waylugol waawataa. Ƴeew ngonka jooni."),
    LOAD("Chargement impossible. Réessayez.", "Could not load. Try again.", "Hollugol waawataa. Enndit."),
    REQUEST("Envoi non confirmé. Vérifiez le statut avant de réessayer.", "Submission unconfirmed. Check the status before retrying.", "Neldagol tabbitaaka. Ƴeew ngonka hade maa ennditde."),
    SYNC("Synchronisation non confirmée. Vérifiez la connexion.", "Sync unconfirmed. Check your connection.", "Ceŋondiral tabbitaaka. Ƴeew ceŋol."),
    EXPORT("Impossible de créer le fichier. Vérifiez l’espace disponible.", "Could not create the file. Check available space.", "Sosugol fiilde waawataa. Ƴeew boowal ngol."),
    IMPORT("Import impossible. Vérifiez le format et les données du fichier.", "Could not import. Check the file format and data.", "Naatnugol fiilde waawataa. Ƴeew fiilde ndee."),
    CLOSE("Vérifiez le comptage et justifiez tout écart avant de clôturer.", "Check the count and explain any difference before closing.", "Ƴeew limooje, haal ko waɗi ceertugol hade maa uddude."),
    ALERTS("Activation des notifications non confirmée. Vérifiez la connexion.", "Notification setup unconfirmed. Check your connection.", "Tintine tabbitaaka. Ƴeew ceŋol."),
    REVOKE("Désactivation non confirmée. Vérifiez l’état actuel.", "Deactivation unconfirmed. Check the current status.", "Dartingol tabbitaaka. Ƴeew ngonka jooni."),
    APPROVAL("Validation impossible. Vérifiez l’état de la demande.", "Could not approve. Check the request status.", "Tabbitingol waawataa. Ƴeew ngonka ɗaɓɓitaare."),
    DECLINE("Refus non confirmé. Vérifiez l’état de la demande.", "Rejection unconfirmed. Check the request status.", "Salagol tabbitaaka. Ƴeew ngonka ɗaɓɓitaare."),
    PROMOTER("Le promoteur doit enregistrer l’activité de l’organisation.", "The promoter must register the organization’s activity.", "Jom golle foti winndude golle fedde ndee.");

    fun text(locale: String): String = when (locale.substringBefore('-')) {
        "en" -> en
        "ff" -> ff
        else -> fr
    }
}

internal fun Throwable.uiFailure(locale: String, fallback: UiFailure): String {
    val auth = this as? cm.naxa.naxaservices.auth.AuthApiException
    val reason = when (auth?.statusCode) {
        401 -> if (fallback == UiFailure.LOGIN) UiFailure.LOGIN else UiFailure.EXPIRED
        403 -> UiFailure.FORBIDDEN
        409 -> UiFailure.CONFLICT
        429 -> UiFailure.WAIT
        else -> if (auth?.transportFailure == true) UiFailure.CONNECT else fallback
    }
    return reason.text(locale)
}
