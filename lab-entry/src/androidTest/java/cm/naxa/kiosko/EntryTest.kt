package cm.naxa.kiosko
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class EntryTest {
    @get:Rule val compose=createAndroidComposeRule<ComponentActivity>()
    @Test fun digitsAndBoundaries() {
        assertEquals("2025-02-19",FormDigits.read("٢٠٢٥-۰۲-١٩"))
        assertEquals("abc 123-9", FormDigits.read("abc 123-9"))
        assertEquals("01234567890123456789",FormDigits.read("٠١٢٣٤٥٦٧٨٩۰۱۲۳۴۵۶۷۸۹"))
        assertTrue(FormDigits.isPhone("+12345678"))
        assertTrue(FormDigits.isPhone("+123456789012345"))
        listOf("+02345678","12345678","+1234567","+1234567890123456","+1234 5678","+1234567x").forEach {
            assertFalse(FormDigits.isPhone(it))
        }
        assertTrue(FormDigits.isReference("A_2-456"))
        assertFalse(FormDigits.isReference("-abcdef"))
        assertFalse(FormDigits.isReference("abc def"))
    }
    private fun input(phone:Boolean, label:String, hint:String, direction:LayoutDirection) {
        var typed by mutableStateOf("")
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction,LocalDensity provides Density(LocalDensity.current.density,2f)) {
                MaterialTheme(colorScheme=if(phone)darkColorScheme() else lightColorScheme()) {
                    Column(Modifier.widthIn(max=300.dp).verticalScroll(rememberScrollState())) {
                        ContactInput(typed,{ typed=it },true,phone,label,hint,"edit")
                    }
                }
            }
        }
        val bad=if(phone)"+١٢٣٤٥٦٧٨٩٠١٢٣٤٥٦" else "a".repeat(65)
        val good=if(phone)"+١٢٣٤٥٦٧٨٩٠١٢٣٤٥" else "B-1_٢۳4"
        val edit=compose.onNodeWithTag("edit")
        edit.performScrollTo().assertIsDisplayed().assert(hasContentDescription(label)).performTextReplacement(bad)
        compose.runOnIdle { assertEquals(FormDigits.read(bad),typed) }
        compose.onNodeWithTag("edit-hint").performScrollTo().assertIsDisplayed().assertTextEquals(hint)
        edit.performScrollTo().performTextReplacement(good)
        compose.runOnIdle { assertEquals(FormDigits.read(good),typed) }
        compose.onNodeWithTag("edit-hint").assertDoesNotExist()
    }
    @Test fun rightToLeftContact() =input(true,"رقم الهاتف","تحقق من رقم الهاتف",LayoutDirection.Rtl)
    @Test fun leftToRightIdentifier() =input(false,"Référence du compte","Vérifiez la référence",LayoutDirection.Ltr)
    @Test fun busyDirtyAndReady() {
        var ready by mutableStateOf(false)
        var exits=0
        compose.setContent { MaterialTheme { Column { EditorExit(ready,"Back","Finish editing") { exits++ } } } }
        val back=compose.onNodeWithTag("editor-return")
        back.assertIsNotEnabled()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag("editor-return-reason").assertTextEquals("Finish editing")
        compose.runOnIdle { assertEquals(0,exits); ready=true }
        compose.onNodeWithTag("editor-return-reason").assertDoesNotExist()
        back.assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(1,exits); compose.activity.onBackPressedDispatcher.onBackPressed(); assertEquals(2,exits) }
    }
}
