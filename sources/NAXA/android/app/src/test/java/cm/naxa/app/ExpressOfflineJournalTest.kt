package cm.naxa.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ExpressOfflineJournalTest {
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

    @Test fun sameCodeCanBeScannedTwiceWithoutCountingBeforeCommit() {
        val j = fresh().append("123456").append("123456")
        assertEquals(listOf("123456","123456"), j.codes)
        assertEquals(700L, j.checkpoint.confirmedTotal)
        val sent = ExpressOfflineJournal.decode(j.begin().encode())
        assertTrue(sent.attempted)
        assertTrue(runCatching { sent.begin() }.isFailure)
        assertTrue(runCatching { sent.append("123456") }.isFailure)
        val next = sent.confirmed(requireNotNull(ExpressOfflineCheckpoint.of(state(2))))
        assertFalse(next.attempted)
        assertEquals(listOf("123456"), next.codes)
        assertEquals(1200L, next.checkpoint.confirmedTotal)
    }
    @Test fun changedSalePriceQuantityOrMissingDraftIsNotReplayable() {
        val j = fresh().append("123456")
        assertTrue(j.matches(state(reverse = true)))
        assertFalse(j.matches(state(qty = 2)))
        assertFalse(j.matches(state(price = 600)))
        assertFalse(j.matches(state(id = other)))
        assertFalse(j.matches(CounterState(null, null)))
        assertTrue(runCatching { j.begin().confirmed(requireNotNull(ExpressOfflineCheckpoint.of(state(id = other)))) }.isFailure)
    }
    @Test fun rejectUnsentCodeButNeverDiscardAmbiguousAutomatically() {
        val j = fresh().append("123456").append("987654")
        assertEquals(listOf("987654"), j.reject().codes)
        assertTrue(runCatching { j.begin().reject() }.isFailure)
        assertTrue(runCatching { fresh().append(" ") }.isFailure)
        val full = (1..ExpressOfflineJournal.CAPACITY).fold(fresh()) { x, n -> x.append(n.toString()) }
        assertTrue(runCatching { full.append("overflow") }.isFailure)
    }
    @Test fun restoredJournalAndScopesRemainDistinct() {
        val map = mutableMapOf<String,String>()
        val prefs = object : ExpressOfflinePreferences {
            override fun read(name: String) = map[name]
            override fun write(name: String, value: String) { map[name] = value }
            override fun remove(name: String) { map.remove(name) }
        }
        fun store(o: String = owner, p: String = pharmacy, t: String = till) =
            ExpressOfflineStore(prefs, expressOfflinePreference(o, p, t))
        val j = fresh().append("123456").begin()
        store().save(j)
        assertEquals(j, store().load())
        assertNull(store(o = other).load())
        assertNull(store(p = other).load())
        assertNull(store(t = other).load())
        assertTrue(runCatching { expressOfflinePreference("", pharmacy, till) }.isFailure)
        store().save(null)
        assertNull(store().load())
    }
}