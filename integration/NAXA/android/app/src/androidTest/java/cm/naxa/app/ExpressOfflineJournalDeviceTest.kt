package cm.naxa.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExpressOfflineJournalDeviceTest {
    @Test fun encryptedQueueSurvivesStoreRecreationAndNeverCrossesScope() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val owner = "04f08750-a99b-4ebd-88f0-08889f290d93"
        val office = "14f08750-a99b-4ebd-88f0-08889f290d93"
        val till = "24f08750-a99b-4ebd-88f0-08889f290d93"
        val other = "34f08750-a99b-4ebd-88f0-08889f290d93"
        val session = "44f08750-a99b-4ebd-88f0-08889f290d93"
        val sale = "54f08750-a99b-4ebd-88f0-08889f290d93"
        val code = "5901234123457"
        fun store(o: String = owner, p: String = office, t: String = till) =
            ExpressOfflineStore(context, o, p, t)
        val location = expressOfflinePreference(owner, office, till)
        try {
            val pending = ExpressOfflineJournal(ExpressOfflineCheckpoint(session, sale, "a".repeat(64), 950))
                .append(code).append(code).begin()
            store().save(pending)
            val raw = context.getSharedPreferences("naxa_secure_session", Context.MODE_PRIVATE)
                .getString("pref.$location", null)
            assertNotNull(raw)
            assertFalse(raw!!.contains(code))
            val restored = requireNotNull(store().load())
            assertEquals(pending, restored)
            assertTrue(restored.attempted)
            assertTrue(runCatching { restored.begin() }.isFailure)
            assertNull(store(o=other).load())
            assertNull(store(p=other).load())
            assertNull(store(t=other).load())
        } finally { store().save(null) }
        assertNull(store().load())
    }
}