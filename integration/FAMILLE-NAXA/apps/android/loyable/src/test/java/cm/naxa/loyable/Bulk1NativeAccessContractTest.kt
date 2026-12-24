package cm.naxa.loyable

import org.junit.Assert.assertEquals
import org.junit.Test

class Bulk1NativeAccessContractTest {
    @Test fun directStackMatchesThePublishedOwnerTenantBoundaryForEveryDestination() {
        val shared = setOf("notifications", "archive", "support", "faq")
        val ownerOnly = setOf("backup", "security", "subscription", "collaborators")
        assertEquals(shared + ownerOnly, LivingDirectDestination.entries.map { it.id }.toSet())
        for (role in listOf("owner", "tenant", "manager", "associate", "concierge", "publisher", "support", "")) {
            val origins = LivingRootDestination.entries.map { LivingRootNavigation().navigate(it.index) }
            val visible = when (role) {
                "owner" -> shared + ownerOnly
                "tenant" -> shared
                else -> emptySet()
            }
            assertEquals(visible, LivingDirectDestination.available(role).map { it.id }.toSet())
            for (origin in origins) for (destination in LivingDirectDestination.entries) {
                val result = origin.openDirect(destination, role)
                val expected = if (destination.id in visible) listOf(destination) else emptyList()
                assertEquals("$role/${origin.root}/${destination.id}", expected, result.directStack)
                if (expected.isEmpty()) assertEquals(origin, result)
            }
        }
    }

    @Test fun activationIdentifierAndPasswordKeepBoundaryAfterPastedInput() {
        assertEquals("LY-MEMBER-2", canonicalActivationLogin("  ly-member-2  "))
        assertEquals(null, canonicalActivationLogin("LY-MEMBER--2"))
        assertEquals(null, canonicalActivationLogin("LY-MEMBER 2"))
        assertEquals(null, canonicalActivationLogin("LY-" + "A".repeat(47)))
        assertEquals(false, validActivationPassword(" ".repeat(8)))
        assertEquals(false, validActivationPassword("x".repeat(7)))
        assertEquals(true, validActivationPassword("x".repeat(8)))
        assertEquals(true, validActivationPassword("é".repeat(36)))
        assertEquals(false, validActivationPassword("é".repeat(37)))
    }
}
