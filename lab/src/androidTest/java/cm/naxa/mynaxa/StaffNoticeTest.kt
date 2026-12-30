package cm.naxa.mynaxa

import android.app.*
import android.os.*
import androidx.test.platform.app.InstrumentationRegistry
import com.google.firebase.messaging.RemoteMessage
import org.junit.*
import org.junit.Assert.*
import org.json.JSONObject

class StaffNoticeTest {
    val app = InstrumentationRegistry.getInstrumentation().targetContext
    val manager = app.getSystemService(NotificationManager::class.java)
    val category = "support"
    val id = "d".repeat(32)
    val sender = "12340001"
    var linked = true
    var ttl = 20
    var opens = 0
    val call: NoticeCall = { request ->
        val action = request.getString("action")
        if (action=="open") opens++
        if (action=="revoke") linked=false
        JSONObject().put("ok",linked).put("category",category).put("screen","tickets").put("remaining",ttl)
    }
    private fun fresh(): StaffNotices {
        val ch = StaffNotices(app,SystemClock.elapsedRealtime()+60000,sender,call,"fr")
        StaffNotices.current.set(ch)
        return ch
    }
    private fun envelope(key:String) = mapOf("v" to "1","notice" to key)
    private fun active() = manager.activeNotifications.filter { it.tag==StaffNotices.tag }
    @After fun end() { StaffNotices.current.get()?.close() }
    @Test fun permissionDenied() {
        assertFalse(manager.areNotificationsEnabled())
        val ch = fresh()
        assertFalse(ch.register("t".repeat(70),setOf(category)))
        assertFalse(ch.receive(sender,envelope(id)))
        assertTrue(active().isEmpty())
    }
    @Test fun session() {
        assertEquals("cm.naxa.mynaxa.nativeqa",app.packageName)
        assertEquals("My NAXA",app.applicationInfo.loadLabel(app.packageManager).toString())
        assertEquals(R.mipmap.my_naxa,app.applicationInfo.icon)
        assertFalse(BuildConfig.MN_SENDER.isNotEmpty())
        val ch = fresh()
        assertFalse(ch.receive(sender,envelope(id)))
        assertTrue(ch.register("t".repeat(70),setOf(category)))
        assertFalse(ch.receive("other",envelope(id)))
        assertFalse(ch.receive(sender,envelope(id)+("screen" to "tickets")))
        ttl = 0
        assertFalse(ch.receive(sender,envelope(id)))
        ttl = 20
        linked = false
        assertFalse(ch.receive(sender,envelope(id)))
        linked = true
        StaffFirebaseService().onMessageReceived(RemoteMessage(Bundle().apply {
            putString("from",sender); putString("v","1"); putString("notice",id)
        }))
        repeat(25) { if (active().isEmpty()) Thread.sleep(80) }
        val entry = active().single()
        val n = entry.notification
        assertEquals(app.packageName,entry.packageName)
        assertEquals("staff.v1.support",n.channelId)
        assertEquals(R.drawable.ic_staff_notice,n.smallIcon.resId)
        assertNotNull(n.getLargeIcon())
        assertEquals(Notification.VISIBILITY_PRIVATE,n.visibility)
        assertEquals("My NAXA",n.publicVersion.extras.getString(Notification.EXTRA_TITLE))
        assertFalse(n.publicVersion.extras.getCharSequence(Notification.EXTRA_TEXT).toString().contains(id))
        assertFalse(ch.receive(sender,envelope(id)))
        assertFalse(ch.queue(id,"other"))
        n.contentIntent.send()
        repeat(30) { if(ch.pending.value==null) Thread.sleep(100) }
        assertEquals(id,ch.pending.value)
        assertEquals("tickets",ch.open(id))
        assertNull(ch.open(id))
        assertEquals(1,opens)
        assertEquals(DeskPage.TICKETS, noticePage("tickets",staffPages("support")))
        assertNull(noticePage("tickets",staffPages("finance")))
        assertNull(noticePage("https://example.invalid",staffPages("administrator")))
        val other = "a".repeat(32)
        assertTrue(ch.receive(sender,envelope(other)))
        linked=false
        assertNull(ch.open(other))
        ch.revoke()
        assertFalse(ch.ready())
        val next=fresh()
        assertFalse(next.queue(id,ch.installation))
        assertFalse(next.receive(sender,envelope(id)))
        repeat(25) { if (active().isNotEmpty()) Thread.sleep(80) }
        assertTrue(active().isEmpty())
    }
    @Test fun disabledChannel() {
        val ch=fresh()
        manager.createNotificationChannel(NotificationChannel("staff.v1.support","Support",NotificationManager.IMPORTANCE_NONE))
        assertFalse(ch.register("t".repeat(70),setOf(category)))
        assertFalse(ch.receive(sender,envelope(id)))
    }
}
