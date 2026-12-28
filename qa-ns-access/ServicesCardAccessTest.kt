package cm.naxa.naxaservices
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.*
import androidx.compose.ui.semantics.SemanticsProperties
import kotlinx.coroutines.CompletableDeferred
import org.junit.*
import androidx.compose.ui.platform.LocalConfiguration
import cm.naxa.naxaservices.auth.*
import cm.naxa.naxaservices.data.*
import androidx.compose.ui.Modifier
import android.content.res.Configuration
import java.util.Locale
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[26,35],application=android.app.Application::class,qualifiers="fr-rFR-w360dp-h740dp")
class ServicesCardAccessTest {
 @get:Rule val screen=createComposeRule()

 @Test fun arabicLarge()=runScreen("ar",2f)
 @Test fun frenchCompact()=runScreen("fr",1f)
 private fun runScreen(lang:String, zoom:Float){
    val db=androidx.room.Room.inMemoryDatabaseBuilder(org.robolectric.RuntimeEnvironment.getApplication(),NsServicesDatabase::class.java).allowMainThreadQueries().build()
    val repo=NaxaServicesLocalRepository(db,LocalQueueOwner("org","member","device"))
    val user=AuthAccount("member","Test","promoter","org","Test","team",lang,listOf("s","t"),listOf(AuthSite("s","S","Alpha","",""),AuthSite("t","T","Beta","","")),"pressing")
    val auth=AuthSession("","",0,false,user)
    val ar=lang=="ar"
    val label=if(ar)"بطاقة الولاء" else "Carte de fidélité"
    val scan=if(ar)"مسح رمز البطاقة" else "Scanner la carte QR"
    var visible by mutableStateOf(true)
    screen.setContent {
        val cfg=Configuration(LocalConfiguration.current).apply{setLocale(Locale.forLanguageTag(lang))}
        CompositionLocalProvider(LocalConfiguration provides cfg,LocalDensity provides Density(LocalDensity.current.density,zoom),LocalLayoutDirection provides if(ar) LayoutDirection.Rtl else LayoutDirection.Ltr){
            NaxaServicesTheme(light=!ar){
                if(visible) androidx.compose.foundation.layout.Column {
                    DirectCard(repo,auth,"org","outside","")
                    DirectCard(repo,auth,"other","s","")
                    DirectCard(repo,auth.copy(account=user.copy(roleCode="employee")),"org","s","")
                    DirectCard(repo,auth,"org","s","")
                    CardCamera(true){}
                }
            }
        }
    }
    screen.onAllNodesWithText(label).assertCountEquals(1)
    screen.onNodeWithText(label).assertHasClickAction().assertHeightIsAtLeast(48.dp).assertIsDisplayed()
    screen.onNodeWithText(scan).assertHasClickAction().assertHeightIsAtLeast(48.dp).assertIsDisplayed()
    screen.runOnIdle {visible=false}
    screen.waitForIdle()
    db.close()
 }
}
