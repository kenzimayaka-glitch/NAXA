package cm.naxa.kultiva

import android.content.Intent
import android.view.InputDevice
import android.view.MotionEvent
import android.window.BackEvent
import android.window.OnBackAnimationCallback
import android.window.OnBackInvokedDispatcher
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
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
        var n:AccessibilityNodeInfo?=waitFor(label)
        while(n!=null){
            val current=n
            if(current.isClickable && current.isEnabled){
                assertTrue("Cannot activate "+label,current.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                return
            }
            n=current.parent
        }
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
                activate("Tab Farm")
                waitFor("Mon exploitation")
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

    @Test fun cancelledAndCommittedSystemEdgeBackAffectExactlyOneNativeEntry() {
        val ctx=instrumentation.targetContext
        val preferences=ctx.getSharedPreferences("agricolte-ui",0)
        val had=preferences.contains("shellEnglish")
        val before=preferences.getBoolean("shellEnglish",false)
        assertTrue(preferences.edit().putBoolean("shellEnglish", false).commit())
        val activity=instrumentation.startActivitySync(Intent(ctx,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        try {
            waitFor("Mon agriculture, mon avenir.")
            val image=requireNotNull(automation.takeScreenshot())
            val drag=EdgeDrag(image.width,image.height)
            image.recycle()
            val progress=AtomicReference(0f)
            val committed=AtomicBoolean(false)
            val dispatcher=activity.onBackInvokedDispatcher
            val witness=object:OnBackAnimationCallback {
                override fun onBackProgressed(backEvent:BackEvent){progress.set(backEvent.progress)}
                override fun onBackInvoked(){committed.set(true)}
            }
            instrumentation.runOnMainSync{dispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT,witness)}
            try{
                drag.start()
                try{waitUntil(2000){progress.get()>.05f}}finally{drag.finish(MotionEvent.ACTION_UP)}
                waitUntil(2000){committed.get()}
                android.util.Log.i("AgrEdgeQA","System witness progress="+progress.get()+", committed="+committed.get())
            } finally {
                instrumentation.runOnMainSync{dispatcher.unregisterOnBackInvokedCallback(witness)}
            }
            activate("Profil")
            waitFor("Espace de démonstration — aucun compte connecté.")
            activate("Sauvegarde locale")
            waitFor("Exporter le carnet vérifié")
            screenshot("agr-edge-before")
            drag.start()
            try{SystemClock.sleep(200);screenshot("agr-edge-held")}finally{drag.finish(MotionEvent.ACTION_CANCEL)}
            SystemClock.sleep(400)
            waitFor("Exporter le carnet vérifié")
            screenshot("agr-edge-cancelled")
            drag.start()
            drag.finish(MotionEvent.ACTION_UP)
            waitFor("Espace de démonstration — aucun compte connecté.")
            assertNull("Committed gesture did not pop exactly one entry",find(automation.rootInActiveWindow,"Exporter le carnet vérifié"))
            screenshot("agr-edge-return")
            android.util.Log.i("AgrEdgeQA","AGR_EDGE_CANCEL_AND_SINGLE_POP_PASS")
        } finally {
            instrumentation.runOnMainSync{activity.finish()}
            val editor=preferences.edit()
            if(had)editor.putBoolean("shellEnglish",before) else editor.remove("shellEnglish")
            assertTrue(editor.commit())
        }
    }

    private fun waitUntil(timeout:Long,condition:()->Boolean) {
        val deadline=SystemClock.elapsedRealtime()+timeout
        while(!condition()&&SystemClock.elapsedRealtime()<deadline)SystemClock.sleep(20)
        assertTrue("System back witness did not receive expected callback",condition())
    }
    private inner class EdgeDrag(width:Int,height:Int) {
        private val end=width*.48f
        private val y=height*.54f
        private var x=1f
        private var down=0L
        fun start(){
            check(down==0L)
            down=SystemClock.uptimeMillis();x=1f;send(MotionEvent.ACTION_DOWN)
            for(step in 1..16){SystemClock.sleep(18);x=1f+(end-1f)*step/16f;send(MotionEvent.ACTION_MOVE)}
        }
        fun finish(action:Int){send(action);down=0L}
        private fun send(action:Int){
            val e=MotionEvent.obtain(down,SystemClock.uptimeMillis(),action,x,y,0)
            try{e.source=InputDevice.SOURCE_TOUCHSCREEN;assertTrue("Android rejected touch event",automation.injectInputEvent(e,true))}
            finally{e.recycle()}
        }
    }
}
