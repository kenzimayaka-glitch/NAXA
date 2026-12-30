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

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.LiveRegionMode
class PilotSwitchTest {
    @get:Rule val compose=createAndroidComposeRule<ComponentActivity>()
    @Test fun serviceReference()=exercise(false)
    @Test fun contactField()=exercise(true)
    private fun exercise(phone:Boolean) {
        var typed by mutableStateOf("")
        var index by mutableStateOf(0)
        var editable by mutableStateOf(true)
        val labels=if(phone) listOf("Contact","جهة الاتصال","Contact client")
            else listOf("Service reference","مرجع الخدمة","Référence du service")
        val hints=listOf("Check the value","تحقق من القيمة","Vérifiez la valeur")
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides if(index==1)LayoutDirection.Rtl else LayoutDirection.Ltr,
                LocalDensity provides Density(LocalDensity.current.density,2f)) {
                MaterialTheme(colorScheme=if(index==1)lightColorScheme() else darkColorScheme()) {
                    Column(Modifier.widthIn(max=288.dp).verticalScroll(rememberScrollState())) {
                        ContactInput(typed,{typed=it},editable,phone,labels[index],hints[index],"pilot")
                    }
                }
            }
        }
        val field=compose.onNodeWithTag("pilot")
        val hint=compose.onNodeWithTag("pilot-hint")
        val bad=if(phone)"+٠۰١۲٣٤۵٦" else "S ١٢۳٤۵"
        val original=if(phone)"+00123456" else "S 12345"
        field.performScrollTo().performTextReplacement(bad)
        for(i in labels.indices) {
            compose.runOnIdle { index=i; editable=i!=1 }
            field.performScrollTo().assertIsDisplayed().assert(hasContentDescription(labels[i]))
            if(i==1)field.assertIsNotEnabled() else field.assertIsEnabled()
            hint.performScrollTo().assertIsDisplayed().assertTextEquals(hints[i])
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion,LiveRegionMode.Polite))
            compose.runOnIdle { assertEquals(original,typed) }
        }
        field.performScrollTo().performTextReplacement(if(phone)"+١۲۳٤٥۶٧٨" else "S-١٢۳٤۵")
        hint.assertDoesNotExist()
        val fixed=if(phone)"+12345678" else "S-12345"
        compose.runOnIdle { assertEquals(fixed,typed);editable=false;index=1 }
        field.assertIsNotEnabled().assert(hasContentDescription(labels[1]))
        hint.assertDoesNotExist()
        compose.runOnIdle { assertEquals(fixed,typed) }
    }
}
