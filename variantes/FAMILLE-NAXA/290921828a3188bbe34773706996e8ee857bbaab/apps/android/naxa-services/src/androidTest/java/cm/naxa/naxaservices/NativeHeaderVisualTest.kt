package cm.naxa.naxaservices

import android.content.res.Configuration
import android.graphics.Bitmap
import android.view.KeyEvent
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cm.naxa.naxaservices.auth.*
import cm.naxa.naxaservices.data.*
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Demonstrates geometry on a real Android window, using an offline synthetic workspace. */
@RunWith(AndroidJUnit4::class)
class NativeHeaderVisualTest {
    @get:Rule val app = createAndroidComposeRule<MainActivity>()

    @Test fun nativeHeaderPinnedWhileViewportReachesStatusBar() {
        val activity = app.activity
        val i = InstrumentationRegistry.getInstrumentation()
        val scale = checkNotNull(InstrumentationRegistry.getArguments().getString("nsHeaderScale")).toFloat()
        val db = Room.inMemoryDatabaseBuilder(activity, NsServicesDatabase::class.java).build()
        val site = AuthSite("header-only", "A", "Akwa", "", "")
        val account = AuthAccount("header-member", "Atelier de recette", "promoter", "header-only-org",
            "Atelier de recette", "single_site_multi_workstation", "fr", listOf(site.id), listOf(site), "pressing")
        val session = AuthSession("", "", 3600, false, account, "header-local")
        val repo = NaxaServicesLocalRepository(db, LocalQueueOwner(account.organizationId, account.memberId, session.deviceId))
        val prefs = NaxaServicesPreferences(activity)
        val api = AuthApi(activity)
        val dark = mutableStateOf(false)
        val config = Configuration(activity.resources.configuration).apply { setLocale(Locale.FRENCH) }
        assertTrue("Real Android font scale was not applied: " + config.fontScale, kotlin.math.abs(config.fontScale - scale) < .03f)
        val localized = workspaceContext(activity, config)
        val geometry = mutableListOf("theme,phase,status_px,body_top_px,drawer_top_px,menu_top_px")
        fun capture(name: String, afterContentReplacement: Boolean = false) {
            app.waitForIdle()
            if (afterContentReplacement) {
                // Semantics can be current while full-display screenshot still sees the
                // Activity's previous surface buffer. Require two separately committed
                // workspace frames; invalidate on the frame clock, not with a sleep.
                repeat(2) { frame ->
                    val committed = CountDownLatch(1)
                    app.runOnUiThread {
                        val decor = activity.window.decorView
                        check(decor.isAttachedToWindow && decor.isHardwareAccelerated)
                        decor.viewTreeObserver.registerFrameCommitCallback { committed.countDown() }
                        decor.postInvalidateOnAnimation()
                    }
                    assertTrue("Workspace frame ${frame + 1} was not committed", committed.await(5, TimeUnit.SECONDS))
                }
            }
            val shot = checkNotNull(i.uiAutomation.takeScreenshot())
            try {
                activity.openFileOutput("header-$name.png", 0).use { check(shot.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            } finally { shot.recycle() }
        }
        fun status(): Int = app.runOnIdle {
            val ins = checkNotNull(ViewCompat.getRootWindowInsets(activity.window.decorView))
            assertTrue("Native status bar is hidden", ins.isVisible(WindowInsetsCompat.Type.statusBars()))
            ins.getInsets(WindowInsetsCompat.Type.statusBars()).top
        }
        val drawer = app.onNodeWithTag("ns-header-drawer")
        val menu = app.onNodeWithTag("ns-header-actions")
        val tab = app.onNodeWithTag("ns-nav-DASHBOARD")
        // The closed drawer stays composed, but its scrolling list ends off-screen at x=0.
        // Assert uniqueness of the on-screen viewport rather than picking the first match.
        val viewport = app.onNode(hasScrollAction() and SemanticsMatcher("on-screen workspace viewport") { node ->
            val bounds = node.boundsInRoot
            bounds.left >= 0f && bounds.right > 0f && bounds.width > 0f && bounds.height > 0f
        })
        fun bodyTop() = viewport.fetchSemanticsNode().boundsInRoot.top
        fun measure(theme: String, phase: String): Float {
            val h = status()
            val left = drawer.fetchSemanticsNode().boundsInRoot
            val right = menu.fetchSemanticsNode().boundsInRoot
            val y = bodyTop()
            assertTrue("Missing system status inset", h > 0)
            assertTrue("Header overlaps status bar: left=${left.top}, right=${right.top}, status=$h", left.top + 2 >= h && right.top + 2 >= h)
            assertTrue("Drawer must be on the left of context menu", left.right < right.left)
            assertTrue("Unexpected workspace tab", left.height > 0 && right.height > 0)
            geometry += "$theme,$phase,$h,$y,${left.top},${right.top}"
            return y
        }
        try {
            app.runOnUiThread {
                activity.setContent {
                    val light = !dark.value
                    var route by remember { mutableStateOf(AppRoute.DASHBOARD) }
                    SideEffect {
                        WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                            .isAppearanceLightStatusBars = light
                    }
                    CompositionLocalProvider(LocalConfiguration provides config, LocalContext provides localized) {
                        NaxaServicesTheme(light) {
                            Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))) {
                                ErpScreen(true,route,api,session,repo,account.displayName,account.roleCode,light,
                                    { dark.value = light },{ route = it },{},null,{},prefs,"fr",{},{},account.activityProfile,
                                    {},false,0,{},{})
                            }
                        }
                    }
                }
            }
            for (isDark in listOf(false, true)) {
                val theme = if (isDark) "dark" else "light"
                app.runOnIdle { assertTrue("Expected workspace theme: $theme", dark.value == isDark) }
                tab.assertIsSelected()
                drawer.assertIsDisplayed().assertHasClickAction()
                menu.assertIsDisplayed().assertHasClickAction()
                capture("$theme-rest", afterContentReplacement = !isDark)
                val before = measure(theme, "rest")
                assertTrue("Initial content is behind the native status bar", before >= status())
                viewport.performTouchInput {
                    swipe(Offset(center.x, height * .78f), Offset(center.x, height * .28f), durationMillis = 500)
                }
                capture("$theme-scrolled")
                val during = measure(theme, "scrolled")
                assertTrue("Viewport did not reveal under native status bar: $before -> $during", during < status() && during < before)
                // The list first consumes a downward drag to reach its start. Only the
                // remaining motion expands the header inset, so allow a bounded second drag.
                for (attempt in 1..2) {
                    if (bodyTop() >= before - 2) break
                    viewport.performTouchInput {
                        // Stay below the pinned app bar even while the list sits behind it.
                        swipe(Offset(center.x, height * .40f), Offset(center.x, height * .90f), durationMillis = 700)
                    }
                    app.waitForIdle()
                }
                capture("$theme-returned")
                val back = measure(theme, "returned")
                assertTrue("Reverse scroll did not restore safe viewport: $back vs $before", back >= before - 2)
                drawer.performClick()
                capture("$theme-drawer")
                // Deliver Android Back to the focused window. Calling the Activity
                // dispatcher directly bypasses a focusable Material popup and can finish
                // the Activity from the dashboard instead of dismissing its menu.
                i.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                app.waitForIdle()
                menu.performClick()
                val themeAction = app.onNodeWithTag("ns-header-theme")
                // The popup in this injected workspace resolves its resources from
                // the activity, not from the French context used by the fixture body.
                val expectedThemeAction = activity.getString(if (isDark) R.string.light_mode else R.string.dark_mode)
                themeAction.assertIsDisplayed().assertHasClickAction().assertTextEquals(expectedThemeAction)
                capture("$theme-menu")
                if (!isDark) {
                    // Exercise the existing action and keep the same workspace mounted.
                    themeAction.performClick()
                } else {
                    i.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                }
                app.waitForIdle()
                themeAction.assertDoesNotExist()
                tab.assertIsSelected()
            }
        } finally {
            activity.openFileOutput("header-geometry.csv", 0).bufferedWriter().use { it.write(geometry.joinToString("\n", postfix = "\n")) }
            app.runOnUiThread { activity.setContent {} }
            app.waitForIdle()
            db.close()
        }
    }
}
