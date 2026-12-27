package cm.naxa.services.beneficiary

import android.content.pm.PackageManager
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test

class DualSimDeviceTest {
    private val app = InstrumentationRegistry.getInstrumentation().targetContext
    private val registry = enrollments(app)
    private val orange = UUID.randomUUID().toString()
    private val mtn = UUID.randomUUID().toString()

    private fun isolated(block: () -> Unit) {
        check(app.packageName == "cm.naxa.services.beneficiary.dualtest")
        for (permission in listOf("android.permission.RECEIVE_SMS", "android.permission.INTERNET")) {
            assertEquals(PackageManager.PERMISSION_DENIED, app.checkSelfPermission(permission))
        }
        registry.clear()
        try {
            registry.enroll("orange_money", orange)
            registry.enroll("mtn_momo", mtn)
            block()
        } finally {
            registry.clear()
        }
    }

    @Test fun twoOperatorsShareEncryptedStorageWithoutSharingConsent() = isolated {
        registry.consent("orange_money", orange, true)
        registry.consent("mtn_momo", mtn, true)
        val reopened = enrollments(app)
        assertEquals(orange, reopened.route("OrangeMoney", true)?.device)
        assertEquals(mtn, reopened.route("MobileMoney", true)?.device)
        assertNull(reopened.route("MobileMoney", false))
        assertNull(reopened.route("unknown", true))
        registry.consent("mtn_momo", mtn, false)
        assertNull(reopened.route("MobileMoney", true))
        assertEquals(orange, reopened.route("OrangeMoney", true)?.device)
        registry.clear()
        assertNull(reopened.route("OrangeMoney", true))
        assertNull(reopened.route("MobileMoney", true))
    }

    private fun controls(view: View): List<CheckBox> = when (view) {
        is CheckBox -> listOf(view)
        is ViewGroup -> (0 until view.childCount).flatMap { controls(view.getChildAt(it)) }
        else -> emptyList()
    }

    @Test fun showsSeparateControlsAndClearsConsentWithoutAndroidPermission() = isolated {
        registry.consent("orange_money", orange, true)
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            repeat(2) { pass ->
                if (pass > 0) scenario.recreate()
                scenario.onActivity { activity ->
                    val boxes = controls(activity.window.decorView)
                    assertEquals(2, boxes.size)
                    assertTrue(boxes.all { it.isEnabled && !it.isChecked })
                    assertTrue(boxes.any { it.text.contains("Orange Money") })
                    assertTrue(boxes.any { it.text.contains("MTN MoMo") })
                    assertNull(registry.route("OrangeMoney", true))
                }
            }
        } finally {
            scenario.close()
        }
    }
}
