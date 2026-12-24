package cm.naxa.app

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class MarketplaceHomeTest {
    @Test fun exampleIsNeverMatchedToAnotherPresentation() {
        val sample = requireNotNull(medicineExample("Paracétamol"))
        assertEquals("JIP", sample.author)
        assertTrue(sample.source.startsWith("https://commons.wikimedia.org/"))
        assertNull(medicineExample("Paracétamol 500 mg"))
        assertNull(medicineExample("Paracétamol + caféine"))
        assertNull(medicineExample("Amoxicilline"))
        assertEquals("إلغاء", storeText("Annuler", "ar"))
        assertEquals("Close", storeText("Fermer", "en"))
    }
    @Test fun dutyNeedsVerifiedSourceAndActivePeriod() {
        val now=Instant.parse("2026-12-24T10:00:00Z")
        val row=JSONObject().put("source","https://example.org").put("gardeVerifieeLe",now.toString())
            .put("start",now.toString()).put("end",now.plusSeconds(60).toString())
        assertTrue(currentDuty(row,now))
        assertFalse(currentDuty(row,now.plusSeconds(60)))
        assertFalse(currentDuty(row,now.minusSeconds(1)))
        assertFalse(currentDuty(row.put("source",""),now))
        assertFalse(currentDuty(row.put("source","s").put("gardeVerifieeLe",now.minusSeconds(86400).toString()),now))
    }
    @Test fun cataloguesAndLanguages() {
        assertEquals(setOf("fr","en","ar"),storeLanguages.keys)
        assertEquals("Pharmacy",storeText("Pharmacie","en"))
        assertEquals("الصيدلية",storeText("Pharmacie","ar"))
        assertEquals("Nom exact",storeText("Nom exact","ar"))
        assertEquals(8,publicMarketUniverses.flatMap(::shelves).map{it.second}.distinct().size)
    }
    @Test fun medicalFieldsAreRetained() {
        val item=CatalogueRepository().parseMedicines(JSONObject("""{"results":[{"id":"1","name":"A","indications":"notice","imageUrl":"photo","dosage":"test"}]}""")).single()
        assertEquals("notice",item.indications)
        assertEquals("photo",item.imageUrl)
        assertEquals("test",item.dosage)
        assertEquals("non_verifiee",item.availability)
    }
}
