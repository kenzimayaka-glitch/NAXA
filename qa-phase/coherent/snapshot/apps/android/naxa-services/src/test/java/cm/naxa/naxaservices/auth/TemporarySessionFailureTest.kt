package cm.naxa.naxaservices.auth

import cm.naxa.naxaservices.UiFailure
import cm.naxa.naxaservices.uiFailure
import org.junit.Assert.*
import org.junit.Test

class TemporarySessionFailureTest {
    @Test fun onlyTransientFailuresCanResumeLocalSession() {
        listOf(408,429,500,502,503,504,599).forEach { assertTrue("status=$it",isTemporarySessionFailure(AuthApiException("test",it))) }
        listOf(200,400,401,403,404,409,422,499,600).forEach { assertFalse("status=$it",isTemporarySessionFailure(AuthApiException("test",it))) }
        assertTrue(isTemporarySessionFailure(AuthApiException("network",transportFailure=true)))
        assertFalse(isTemporarySessionFailure(AuthApiException("malformed Auth response")))
        assertFalse(isTemporarySessionFailure(IllegalStateException("local failure")))
        assertFalse(isTemporarySessionFailure(AuthApiException("denied",403,transportFailure=true)))
        val detail = "PRIVATE_TEST_DETAIL"
        for (locale in listOf("fr", "en", "ff-CM")) {
            for (kind in UiFailure.values()) {
                assertTrue(kind.text(locale).isNotBlank())
                assertEquals(kind.text(locale), IllegalStateException(detail).uiFailure(locale, kind))
            }
            for ((status, expected) in mapOf(401 to UiFailure.EXPIRED, 403 to UiFailure.FORBIDDEN,
                409 to UiFailure.CONFLICT, 429 to UiFailure.WAIT)) {
                val shown = AuthApiException(detail, status).uiFailure(locale, UiFailure.SAVE)
                assertEquals(expected.text(locale), shown)
                assertFalse(shown.contains(detail))
            }
            assertEquals(UiFailure.LOGIN.text(locale), AuthApiException(detail,401).uiFailure(locale,UiFailure.LOGIN))
            assertEquals(UiFailure.CONNECT.text(locale), AuthApiException(detail,transportFailure=true).uiFailure(locale,UiFailure.SAVE))
        }
        assertEquals("Access denied. Check your permissions.", UiFailure.FORBIDDEN.text("en-GB"))
        assertNotEquals(UiFailure.EXPIRED.text("fr"), UiFailure.EXPIRED.text("ff-CM"))
        assertTrue(discardRememberedSession(401))
        assertTrue(discardRememberedSession(403))
        assertFalse(discardRememberedSession(503))
    }
}
