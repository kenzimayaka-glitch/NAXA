package cm.naxa.naxaservices

import cm.naxa.naxaservices.auth.AuthApiException
import cm.naxa.naxaservices.auth.messageForLocale
import org.junit.Assert.assertEquals
import org.junit.Test

class AuthLocalCopyTest {
    @Test fun localCopyUsesOnlyAnExplicitEnglishTranslation() {
        val local = AuthApiException("Service indisponible.", localEnglish = "Service unavailable.")
        assertEquals("Service unavailable.", local.messageForLocale("en"))
        assertEquals("Service indisponible.", local.messageForLocale("fr"))
        assertEquals("Service indisponible.", local.messageForLocale("ff-CM"))
    }

    @Test fun serverAndOtherMessagesAreNotTranslated() {
        assertEquals("Server detail", AuthApiException("Server detail", 503).messageForLocale("en"))
        assertEquals("Transport detail", IllegalStateException("Transport detail").messageForLocale("en"))
    }
}
