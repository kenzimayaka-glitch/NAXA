package cm.naxa.loyable

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class BillingPresentationTest {
 @Test fun rendersDoualaExpiryAcrossUtcMidnight() {
  assertEquals(billingExpiryLabel("2026-12-12","fr"),billingExpiryLabel("2026-12-11T23:30:00Z","fr"))
  assertNotEquals(billingExpiryLabel("2026-12-11","fr"),billingExpiryLabel("2026-12-11T23:30:00Z","fr"))
 }

 @Test fun omitsUnparseableAndMissingDates() {
  assertEquals("—",billingExpiryLabel(null,"fr"))
  assertEquals("—",billingExpiryLabel("not-an-instant","fr"))
 }
 @Test fun usesDoualaDeadlineAcrossDecemberRolloverAndUsesTheSameLocalDayInEachLanguage() {
  for (language in listOf("fr", "en", "ff-CM")) {
   val january = billingExpiryLabel("2027-01-01",language)
   val december = billingExpiryLabel("2026-12-31",language)
   assertEquals(january,billingExpiryLabel("2026-12-31T23:00:00Z",language))
   assertEquals(december,billingExpiryLabel("2026-12-31T22:59:59Z",language))
   assertEquals(january,billingExpiryLabel("2027-01-01T04:30:00+05:30",language))
   assertNotEquals(december,january)
  }
 }
}
