package cm.naxa.btp

import android.content.ContentValues
import android.provider.MediaStore
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class FilePickerTest {
    @get:Rule val ui = createComposeRule()
    @Test fun systemCsvSelectionAndConfirmation() {
        org.junit.Assume.assumeTrue(android.os.Build.VERSION.SDK_INT >= 29)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val resolver = instrumentation.targetContext.contentResolver
        val automation = instrumentation.uiAutomation
        val file = "btp" + System.nanoTime().toString().takeLast(6) + ".csv"
        val content = (statementHeader + "\nS1,2028-01-31,C1,1000,0,100,400\n").toByteArray()
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME,file)
            put(MediaStore.MediaColumns.MIME_TYPE,"text/csv")
            put(MediaStore.MediaColumns.RELATIVE_PATH,"Download/")
            put(MediaStore.MediaColumns.IS_PENDING,1)
        }
        val uri = checkNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values))
        try {
            checkNotNull(resolver.openOutputStream(uri)).use { it.write(content) }
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING,0)
            check(resolver.update(uri,values,null,null)==1)
            var result:List<String>? = null
            ui.setContent {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    StatementDesk(true,emptyList()) { result=it }
                }
            }
            ui.onNodeWithText("Open CSV").performScrollTo().performClick()
            fun click(label:String):Boolean {
                val root = automation.rootInActiveWindow ?: return false
                if (!root.packageName.toString().endsWith("documentsui")) return false
                var target:AccessibilityNodeInfo? = root.findAccessibilityNodeInfosByText(label)
                    .firstOrNull { it.text?.toString()==label || it.contentDescription?.toString()==label }
                while(target != null) {
                    if(target.isClickable && target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
                    target=target.parent
                }
                return false
            }
            var selected = false
            for (i in 0..49) {
                if (click(file)) { selected=true; break }
                if(i==12) click("Show roots")
                if(i==18) click("Downloads")
                android.os.SystemClock.sleep(250)
            }
            assertTrue("CSV not visible in system picker",selected)
            ui.waitUntil(12000) { ui.onAllNodesWithText("Import locally").fetchSemanticsNodes().isNotEmpty() }
            ui.runOnIdle { assertNull(result) }
            ui.onNodeWithText("Import locally").performScrollTo().performClick()
            ui.runOnIdle { assertEquals(statementImport(content),result) }
        } finally { resolver.delete(uri,null,null) }
    }
}
