package cm.naxa.kultiva

import android.content.Intent
import android.graphics.Bitmap
import java.io.File
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Android accessibility-tree smoke test. This does not certify TalkBack speech or all business forms. */
@RunWith(AndroidJUnit4::class)
class LargeTextNavigationTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val automation get() = instrumentation.uiAutomation
    private fun shell(command:String):String =
        ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand(command)).bufferedReader().use { it.readText().trim() }
    private fun normalized(s:CharSequence?) = s?.toString()?.replace(Regex("\\s+")," ")?.trim()
    private fun find(node:AccessibilityNodeInfo?, label:String):AccessibilityNodeInfo? {
        if(node==null)return null
        if(node.isVisibleToUser && (normalized(node.text)==label || normalized(node.contentDescription)==label))return node
        for(i in 0 until node.childCount) {
            val child=find(node.getChild(i),label)
            if(child!=null)return child
        }
        return null
    }
    private fun waitFor(label:String):AccessibilityNodeInfo {
        val until=SystemClock.elapsedRealtime()+20000
        while(SystemClock.elapsedRealtime()<until){
            val node=find(automation.rootInActiveWindow,label)
            if(node!=null)return node
            SystemClock.sleep(250)
        }
        throw AssertionError("Accessible visible node absent: "+label)
    }
    private fun activate(label:String){
        // Compose can replace the semantics owner during a tab transition.
        // Fetch a fresh tree if a label becomes detached before reaching its action.
        val deadline = SystemClock.elapsedRealtime() + 20000
        do {
            var node = find(automation.rootInActiveWindow, label)
            while (node != null) {
                val current = node
                if (current.isClickable && current.isEnabled && current.isVisibleToUser) {
                    assertTrue("Cannot activate "+label, current.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                    return
                }
                node = current.parent
            }
            SystemClock.sleep(200)
        } while (SystemClock.elapsedRealtime() < deadline)
        throw AssertionError("No accessible activation for "+label)
    }
    @Test fun navigationAt200PercentThroughAccessibilityTree(){
        val original=shell("settings get system font_scale")
        val ctx=instrumentation.targetContext
        // Isolated test APK/emulator: no account or production data.
        try{
            shell("settings put system font_scale 2.0")
            assertEquals(2.0f,shell("settings get system font_scale").toFloat(),0.01f)
            val activity=instrumentation.startActivitySync(Intent(ctx,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            try{
                val limit=SystemClock.elapsedRealtime()+10000
                while(activity.resources.configuration.fontScale<1.99f && SystemClock.elapsedRealtime()<limit)SystemClock.sleep(200)
                assertTrue("Activity did not receive 200% font setting",activity.resources.configuration.fontScale>=1.99f)
                waitFor("Onglet Accueil")
                waitFor("Onglet Exploitation")
                waitFor("Onglet Marché")
                waitFor("Onglet Assistant")
                activate("Onglet Tâches"); waitFor("Tâches locales")
                activate("Onglet Accueil")
                activate("Onglet Exploitation");waitFor("Mon exploitation")
                activate("Onglet Marché");waitFor("Marché agricole")
                activate("Onglet Assistant");waitFor("Assistant agricole")
                activate("Onglet Accueil");waitFor("Mon agriculture, mon avenir.")
            }finally{instrumentation.runOnMainSync{activity.finish()}}
        }finally{
            val scale=original.toFloatOrNull()
            if(scale!=null && scale.isFinite() && scale>0f)shell("settings put system font_scale "+scale)
            else shell("settings delete system font_scale")
        }
    }
    @Test fun englishNavigationUsesEnglishAccessibilityLabelsAt200Percent() {
        val originalScale = shell("settings get system font_scale")
        val ctx = instrumentation.targetContext
        val settings = ctx.getSharedPreferences("agricolte-ui", 0)
        val hadLanguage = settings.contains("shellEnglish")
        val originalLanguage = settings.getBoolean("shellEnglish", false)
        try {
            assertTrue(settings.edit().putBoolean("shellEnglish", true).commit())
            shell("settings put system font_scale 2.0")
            assertEquals(2.0f, shell("settings get system font_scale").toFloat(), 0.01f)
            val activity = instrumentation.startActivitySync(
                Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            try {
                waitFor("Tab Today")
                assertTrue("Large font should reach the activity", activity.resources.configuration.fontScale >= 1.99f)
                waitFor("Tab Farm")
                waitFor("Tab Market")
                waitFor("Tab Assistant")
                activate("Tab Tasks"); waitFor("Local tasks")
                activate("Tab Farm")
                waitFor("My farm")
                waitFor("Open Plots and crops")
                activate("Tab Market")
                waitFor("Farm market")
                waitFor("Open Sell")
                activate("Tab Today")
                waitFor("My farm, my future.")
            } finally {
                instrumentation.runOnMainSync { activity.finish() }
            }
        } finally {
            val edit = settings.edit()
            if (hadLanguage) edit.putBoolean("shellEnglish", originalLanguage) else edit.remove("shellEnglish")
            assertTrue(edit.commit())
            val scale = originalScale.toFloatOrNull()
            if (scale != null && scale.isFinite() && scale > 0f) shell("settings put system font_scale " + scale)
            else shell("settings delete system font_scale")
        }
    }
    private fun screenshot(name:String){
        val bitmap=automation.takeScreenshot()?:throw AssertionError("Screenshot unavailable")
        val ctx=instrumentation.targetContext
        File(ctx.filesDir,name+".png").outputStream().use{assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,it))}
        bitmap.recycle()
    }
    @Test fun visualMenusAndBackNavigation(){
        val original=shell("settings get system font_scale")
        val ctx=instrumentation.targetContext
        try{
            shell("settings put system font_scale 1.0")
            val activity=instrumentation.startActivitySync(Intent(ctx,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            try{
                waitFor("Mon agriculture, mon avenir.")
                // The packaged asset must be decodable, not a decorative placeholder.
                ctx.assets.open("agricolte_hero.jpg").use{input->
                    val o=android.graphics.BitmapFactory.Options().apply{inJustDecodeBounds=true}
                    android.graphics.BitmapFactory.decodeStream(input,null,o)
                    assertTrue("HD hero required",o.outWidth>=1280&&o.outHeight>=720)
                }
                waitFor("Photo agricole")
                screenshot("agricolte-home")
                activate("Onglet Assistant");waitFor("Assistant agricole")
                activate("Ouvrir Doctor IA");waitFor("Ouvrir Observations")
                screenshot("agricolte-doctor-menu")
                activate("Ouvrir Observations");waitFor("Choisir le cycle")
                activate("Retour");waitFor("Ouvrir Observations")
                activate("Retour");waitFor("Assistant agricole")
                activate("Onglet Exploitation");waitFor("Mon exploitation")
                activate("Ouvrir Parcelles & cultures");waitFor("Créer une exploitation")
                activate("Retour");waitFor("Mon exploitation")
                activate("Onglet Marché");waitFor("Marché agricole")
                activate("Ouvrir Vendre");waitFor("Lots disponibles")
                activate("Retour");waitFor("Marché agricole")
                activate("Onglet Accueil");waitFor("Mon agriculture, mon avenir.")
            }finally{instrumentation.runOnMainSync{activity.finish()}}
        }finally{
            val scale=original.toFloatOrNull()
            if(scale!=null&&scale.isFinite()&&scale>0f)shell("settings put system font_scale "+scale)
            else shell("settings delete system font_scale")
        }
    }


    @Test fun taskJournalKeepsFilterAcrossTabs() {
        val ctx = instrumentation.targetContext
        val prefs = ctx.getSharedPreferences("agricolte-ui",0)
        val en = prefs.getBoolean("shellEnglish",false)
        val activity = instrumentation.startActivitySync(Intent(ctx,MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        try {
            val tasksTab = if(en) "Tab Tasks" else "Onglet Tâches"
            activate(tasksTab)
            activate(if(en) "Pending only" else "À faire uniquement")
            activate(if(en) "Tab Market" else "Onglet Marché")
            waitFor(if(en) "Farm market" else "Marché agricole")
            activate(tasksTab)
            waitFor(if(en) "Local tasks" else "Tâches locales")
            val filter = waitFor(if(en) "Pending only" else "À faire uniquement")
            assertTrue(filter.isChecked || filter.isSelected || filter.parent?.isChecked == true || filter.parent?.isSelected == true)
        } finally { instrumentation.runOnMainSync { activity.finish() } }
    }

    @Test fun undoCompletionRestoresPendingTaskAndStorage() {
        val ctx = instrumentation.targetContext
        val store = DemoTasks(ctx)
        val original = store.load()
        val en = ctx.getSharedPreferences("agricolte-ui",0).getBoolean("shellEnglish",false)
        val sample = DemoTask("qa-undo", "QA irrigation", createdAt = "2026-12-25T10:00:00Z")
        try {
            store.save(listOf(sample))
            val activity = instrumentation.startActivitySync(Intent(ctx,MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            try {
                activate(if(en) "Tab Tasks" else "Onglet Tâches")
                activate(if(en) "Pending only" else "À faire uniquement")
                activate(sample.title)
                waitFor(if(en) "All tasks completed." else "Toutes les tâches sont terminées.")
                assertTrue(store.load().single().completed)
                activate(if(en) "Undo completion" else "Annuler la clôture")
                waitFor(sample.title)
                assertEquals(sample,store.load().single())
            } finally { instrumentation.runOnMainSync { activity.finish() } }
        } finally { store.save(original) }
    }

    @Test fun profileStackResumesAfterTabSwitchAndPopsOnSystemBack() {
        val ctx=instrumentation.targetContext
        val preferences=ctx.getSharedPreferences("agricolte-ui",0)
        val had=preferences.contains("shellEnglish")
        val before=preferences.getBoolean("shellEnglish",false)
        assertTrue(preferences.edit().putBoolean("shellEnglish",false).commit())
        val activity=instrumentation.startActivitySync(Intent(ctx,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        try {
            waitFor("Mon agriculture, mon avenir.")
            activate("Profil")
            waitFor("Espace de démonstration — aucun compte connecté.")
            screenshot("agricolte-bulk2-profile")
            activate("Onglet Marché")
            waitFor("Marché agricole")
            screenshot("agricolte-bulk2-market")
            activate("Onglet Accueil")
            waitFor("Espace de démonstration — aucun compte connecté.")
            shell("input keyevent KEYCODE_BACK")
            waitFor("Mon agriculture, mon avenir.")
            screenshot("agricolte-bulk2-home-restored")
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
            val editor=preferences.edit()
            if(had) editor.putBoolean("shellEnglish",before) else editor.remove("shellEnglish")
            assertTrue(editor.commit())
        }
    }

    @Test fun fieldScreenClearsHerdWhenRoleChanges() {
        val ctx=instrumentation.targetContext
        val app=ctx.applicationContext as FieldApplication
        fun id(n:Int)="80000000-0000-4000-8000-"+n.toString().padStart(12,'0')
        fun connect(token:String) = app.connect(FinanceScope(id(1),id(2)),id(3),
            System.currentTimeMillis()+120000,"http://127.0.0.1:17863") { token }
        val en=ctx.resources.configuration.locales[0].language=="en"
        try {
            connect("android-isolated-fixture")
            val activity=instrumentation.startActivitySync(Intent(ctx,MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            try {
                waitFor("Herd QA")
                screenshot("field-approved")
                connect("denied-role")
                waitFor(if(en)"Session or site unavailable. Verify access and retry."
                    else "Session ou site indisponible. Vérifiez votre accès puis réessayez.")
                assertNull(find(automation.rootInActiveWindow,"Herd QA"))
                screenshot("field-denied")
                activate(if(en)"Sign out" else "Déconnexion")
                val limit=SystemClock.elapsedRealtime()+10000
                while(app.account.value!=null && SystemClock.elapsedRealtime()<limit) SystemClock.sleep(100)
                assertNull(app.account.value)
            } finally { instrumentation.runOnMainSync { activity.finish() } }
        } finally { app.disconnect() }
    }
}
