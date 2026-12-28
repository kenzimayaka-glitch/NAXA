package cm.naxa.campus237

import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.setContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class CampusAuthLiquidTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    private val device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    private fun tag(key:String)=ui.onNodeWithTag(key)
    private fun open(){
        ui.onNodeWithText(ui.activity.getString(R.string.edu_school_sign_in)).performClick()
        tag("school-phone").assertExists()
        tag("auth-logo").assertIsDisplayed()
        tag("auth-language").assertIsDisplayed()
        tag("auth-theme").assertIsDisplayed()
        tag("auth-talkback").assertHasClickAction()
        tag("school-terms").assertExists()
    }
    private fun save(key:String):Bitmap{
        val b=ui.onRoot().captureToImage().asAndroidBitmap()
        val dir=File(ui.activity.filesDir,"proof").apply {mkdirs()}
        File(dir,key+".png").outputStream().use{check(b.compress(Bitmap.CompressFormat.PNG,100,it))}
        return b
    }
    @Test fun fixedShell(){
        open()
        tag("auth-language").assertTextContains("FR")
        val keys=listOf("auth-controls","auth-logo","auth-photo","auth-panel")
        fun bounds()=keys.map {tag(it).getUnclippedBoundsInRoot()}
        val initial=bounds()
        val top=tag("auth-panel").fetchSemanticsNode().boundsInRoot.top.toInt()
        ui.mainClock.autoAdvance=false
        try {
            val a=save("before")
            tag("auth-forgot").performClick()
            ui.mainClock.advanceTimeBy(144)
            assertEquals(initial,bounds())
            val b=save("during")
            ui.mainClock.advanceTimeBy(650)
            tag("auth-hint").assertIsDisplayed()
            val c=save("after")
            assertEquals(initial,bounds())
            assertTrue(top>80)
            for(frame in listOf(b,c)){
                assertTrue(Bitmap.createBitmap(a,0,0,a.width,top-2).sameAs(Bitmap.createBitmap(frame,0,0,a.width,top-2)))
            }
            assertFalse(a.sameAs(b));assertFalse(c.sameAs(b))
            var blue=0
            for(y in top until b.height step 6)for(x in 0 until b.width step 6){
                val pixel=b.getPixel(x,y)
                if(android.graphics.Color.blue(pixel)-android.graphics.Color.red(pixel)>60)blue++
            }
            assertTrue("liquid coverage "+blue,blue>250)
            tag("auth-return").performClick()
            ui.mainClock.advanceTimeBy(154)
            save("reverse")
            assertEquals(initial,bounds())
            ui.mainClock.advanceTimeBy(700)
            tag("school-phone").assertExists()
            assertEquals(initial,bounds())
        } finally {ui.mainClock.autoAdvance=true}
    }
    @Test fun savedAppearanceAndAccessibleMenu(){
        val prefs=ui.activity.getSharedPreferences("edu_auth_display",0)
        try {
            open()
            tag("auth-theme").performClick()
            for(code in listOf("ff","ar","en","fr")){
                tag("auth-language").performClick()
                tag("auth-lang-"+code).performClick()
                tag("auth-language").assertTextContains(code.uppercase())
                assertEquals(code,prefs.getString("lang",""))
                tag("school-login").performScrollTo().assertIsDisplayed()
                if(code=="ar")save("arabic")
            }
            ui.activityRule.scenario.recreate()
            tag("auth-language").assertTextContains("FR")
            assertTrue(prefs.contains("dark"))
            save("theme")
        }finally{prefs.edit().clear().commit()}
    }
    private fun keyboardHeight():Int{
        var h=0
        ui.runOnUiThread {
            h=ViewCompat.getRootWindowInsets(ui.activity.window.decorView)?.getInsets(WindowInsetsCompat.Type.ime())?.bottom?:0
        }
        return h
    }
    @Test fun helpKeepsFormAndDenial(){
        val client=CampusSchoolClient("ui-lab",SchoolTransport {_,_,_->checkSchoolStatus(403);error("unexpected")})
        ui.runOnIdle {ui.activity.setContent {CampusTheme {CampusSchoolEntry(CampusPortalSession.campusPortal,client){}}}}
        val phone=tag("school-phone")
        phone.performScrollTo().performClick()
        ui.waitUntil(7000){keyboardHeight()>0}
        phone.performTextInput("+237000000000")
        device.pressBack()
        ui.waitUntil(7000){keyboardHeight()==0}
        phone.assertTextContains("237",substring=true)
        val field=tag("school-password")
        field.performScrollTo().performTextReplacement("synthetic")
        if(keyboardHeight()>0) {device.pressBack();ui.waitUntil(7000){keyboardHeight()==0}}
        tag("school-eye").performScrollTo().performClick()
        tag("auth-forgot").performScrollTo().performClick()
        tag("auth-hint").assertExists()
        device.pressBack()
        field.assertExists()
        val key=SemanticsProperties.EditableText
        assertEquals(9,field.fetchSemanticsNode().config[key].length)
        assertTrue(field.fetchSemanticsNode().config.contains(SemanticsProperties.Password))
        tag("school-login").performScrollTo().performClick()
        ui.waitUntil(5000){client.state.value.failed}
        tag("school-guidance").assertTextContains("Connexion refusée",substring=true)
        assertEquals(9,field.fetchSemanticsNode().config[key].length)
        field.performTextClearance()
        tag("school-login").assertIsNotEnabled()
    }
}
