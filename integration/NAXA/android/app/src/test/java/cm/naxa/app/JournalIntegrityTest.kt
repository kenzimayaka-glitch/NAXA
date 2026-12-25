package cm.naxa.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class JournalIntegrityTest {
    private val owner = "a9811160-5514-47b3-8b57-9130ae14d988"
    private val other = "cf3606d1-0eb0-4c3a-bcbd-eec2797e9cb3"
    private val pharmacy = "4b73d5fd-9f67-4235-8b1b-55492ab8f9b2"
    private val till = "60e60698-af7c-43e4-afa7-cf5d17c7a433"
    private val session = "56e60698-af7c-43e4-afa7-cf5d17c7a433"
    private val sale = "76e60698-af7c-43e4-afa7-cf5d17c7a433"
    private val product = "86e60698-af7c-43e4-afa7-cf5d17c7a433"
    private val product2 = "96e60698-af7c-43e4-afa7-cf5d17c7a433"

    private fun state(qty: Int = 1, price: Long = 500, id: String = sale, reverse: Boolean = false): CounterState {
        val rows = listOf(JSONObject().put("produit_id", product).put("quantite", qty).put("total_ligne", qty * price),
            JSONObject().put("produit_id", product2).put("quantite", 1).put("total_ligne", 200))
        return CounterState(JSONObject().put("id", session), JSONObject().put("id", id)
            .put("total_net", qty * price + 200).put("vente_lignes", JSONArray(if (reverse) rows.reversed() else rows)))
    }
    private fun fresh() = ExpressOfflineJournal(requireNotNull(ExpressOfflineCheckpoint.of(state())))

    @Test fun rejectsCorruptCountersBeforeCreatingReplayableState() {
        for (n in listOf<Any>(0.5, 1.25, -1, "9223372036854775808", "1e9999999", true)) {
            val s = state()
            s.draft!!.put("total_net", n)
            assertTrue(runCatching { ExpressOfflineCheckpoint.of(s) }.isFailure)
            for (k in listOf("quantite","total_ligne")) {
                val raw = state()
                raw.draft!!.getJSONArray("vente_lignes").getJSONObject(0).put(k, n)
                assertTrue(runCatching { ExpressOfflineCheckpoint.of(raw) }.isFailure)
            }
        }
    }
    @Test fun quantityCannotWrapToOriginalQuantity() {
        val s = state()
        s.draft!!.getJSONArray("vente_lignes").getJSONObject(0).put("quantite", 4294967297L)
        assertTrue(runCatching { fresh().matches(s) }.isFailure)
    }
    @Test fun unconfirmedScanStaysLockedAfterRestart() {
        val j = fresh().append("00053").begin()
        val read = ExpressOfflineJournal.decode(j.encode())
        assertEquals(j, read)
        assertFalse(expressCounterReady(true,read))
        assertTrue(runCatching { read.begin() }.isFailure)
        val s = state(2)
        s.draft!!.put("total_net","1200.00")
        assertTrue(expressCounterReady(true,read.confirmed(requireNotNull(ExpressOfflineCheckpoint.of(s)))))
    }
    @Test fun corruptedJournalCannotResetAnUncertainWrite() {
        val j = fresh().append("00053").begin().encode()
        for ((k,v) in listOf("v" to 1.9,"total" to 700.8,"attempted" to "false","codes" to JSONArray().put(53)))
            assertTrue(runCatching { ExpressOfflineJournal.decode(JSONObject(j).put(k,v).toString()) }.isFailure)
    }
}
