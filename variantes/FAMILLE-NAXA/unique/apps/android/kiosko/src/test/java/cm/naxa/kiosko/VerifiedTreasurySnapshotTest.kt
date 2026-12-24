package cm.naxa.kiosko

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class VerifiedTreasurySnapshotTest {
 @Test fun confirmedReceiptRefreshReadsOnlyOnce() = runBlocking {
  var reads=0
  assertTrue(refreshVerifiedTreasurySnapshot { reads++ })
  assertEquals(1,reads)
 }
 @Test fun failedSnapshotDoesNotRequireRetryingTheWrite() = runBlocking {
  var reads=0
  assertFalse(refreshVerifiedTreasurySnapshot { reads++; throw IOException("synthetic offline read") })
  assertEquals(1,reads)
 }
 @Test(expected=CancellationException::class) fun cancellingTheReadIsNotAnOfflineResult() {
  runBlocking { refreshVerifiedTreasurySnapshot { throw CancellationException("synthetic cancelled read") } }
 }
}
