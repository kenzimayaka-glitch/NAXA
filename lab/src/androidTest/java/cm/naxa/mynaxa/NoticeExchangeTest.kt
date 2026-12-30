package cm.naxa.mynaxa

import android.app.NotificationManager
import android.os.Bundle
import androidx.test.platform.app.InstrumentationRegistry
import com.google.firebase.messaging.RemoteMessage
import java.net.Socket
import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject

class NoticeExchangeTest {
    private fun fixture(input:JSONObject):JSONObject = Socket("127.0.0.1",18714).use { socket ->
        socket.soTimeout=4500
        socket.getOutputStream().bufferedWriter().apply { write(input.toString()); newLine(); flush() }
        JSONObject(socket.getInputStream().bufferedReader().readLine())
    }

    @Test fun exchange() {
        val app=InstrumentationRegistry.getInstrumentation().targetContext
        val manager=app.getSystemService(NotificationManager::class.java)
        val c=StaffNotices(app,android.os.SystemClock.elapsedRealtime()+60000,"12340001",::fixture,"ar")
        StaffNotices.current.set(c)
        fun event(code:String):String {
            val data=fixture(JSONObject().put("bench","event").put("code",code))
            val id=data.getString("notice")
            StaffFirebaseService().onMessageReceived(RemoteMessage(Bundle().apply {
                putString("from",c.sender); putString("v",data.getString("v")); putString("notice",id)
            }))
            return id
        }
        try {
            val fake=fixture(JSONObject().put("bench","setup").put("installation",c.installation)).getString("token")
            assertTrue(c.register(fake,setOf("support")))
            val id=event("ticket_attribue")
            repeat(25) { if (manager.activeNotifications.none { it.tag==StaffNotices.tag }) Thread.sleep(90) }
            val note=manager.activeNotifications.single { it.tag==StaffNotices.tag }.notification
            assertEquals("الدعم",manager.getNotificationChannel(note.channelId).name.toString())
            assertEquals("فتح المساحة الآمنة",note.extras.getCharSequence("android.text").toString())
            assertTrue(c.queue(id,c.installation))
            assertEquals(DeskPage.TICKETS,noticePage(c.open(id),listOf(DeskPage.TICKETS)))
            assertNull(c.open(id))
            val second=event("reponse_recue")
            assertNotEquals(id,second)
            assertTrue(c.queue(second,c.installation))
            assertTrue(fixture(JSONObject().put("bench","withdraw")).getBoolean("ok"))
            assertNull(c.open(second))
            c.revoke()
            val report=fixture(JSONObject().put("bench","finish"))
            assertTrue(report.getBoolean("empty"))
            assertEquals(2,report.getInt("submissions"))
        } finally { c.close() }
    }
}
