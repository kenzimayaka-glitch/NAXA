package cm.naxa.naxaservices

import android.content.res.Configuration
import android.net.ConnectivityManager
import android.view.KeyEvent
import android.app.UiAutomation
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cm.naxa.naxaservices.auth.AuthAccount
import cm.naxa.naxaservices.auth.AuthApi
import cm.naxa.naxaservices.auth.AuthSession
import cm.naxa.naxaservices.auth.AuthSite
import cm.naxa.naxaservices.data.LocalQueueOwner
import cm.naxa.naxaservices.data.NaxaServicesLocalRepository
import cm.naxa.naxaservices.data.NsServicesDatabase
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Attempts an OS-intercepted edge gesture using touchscreen MotionEvents, not dispatcher callbacks. */
@RunWith(AndroidJUnit4::class)
class WorkspaceSystemGestureTest {
    @get:Rule val screen = createAndroidComposeRule<MainActivity>()

    @Test fun osEdgeBackProgressCancelsThenCommits() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        assumeTrue(InstrumentationRegistry.getArguments().getString("nsWorkspaceSystemGestureProof") == "true")
        val activity = screen.activity
        check(BuildConfig.AUTH_FUNCTION_URL.isBlank() && BuildConfig.SUPABASE_ANON_KEY.isBlank())
        check(activity.getSystemService(ConnectivityManager::class.java)?.activeNetwork == null)
        val db = Room.inMemoryDatabaseBuilder(activity, NsServicesDatabase::class.java).build()
        val site = AuthSite("nav-site", "A", "Atelier Akwa", "", "")
        val account = AuthAccount("nav-member", "Compte de recette", "promoter", "nav-org",
            "Atelier de recette", "single_site_multi_workstation", "fr", listOf(site.id), listOf(site), "pressing")
        val session = AuthSession("", "", 3600, false, account, "nav-test-device")
        val repository = NaxaServicesLocalRepository(db, LocalQueueOwner(account.organizationId, account.memberId, session.deviceId))
        val config = Configuration(activity.resources.configuration).apply { setLocale(Locale.FRENCH) }
        val scale = checkNotNull(InstrumentationRegistry.getArguments().getString("nsWorkspaceFontScale"))
        assertTrue("System font scale not applied", kotlin.math.abs(config.fontScale - scale.toFloat()) < .03f)
        val context = workspaceContext(activity, config)
        val api = AuthApi(activity)
        val prefs = NaxaServicesPreferences(activity)
        val current = mutableStateOf(AppRoute.DASHBOARD)
        val visits = mutableListOf<AppRoute>()
        val taggedTabs = SemanticsMatcher("workspace tab") {
            it.config.contains(SemanticsProperties.TestTag) && it.config[SemanticsProperties.TestTag].startsWith("ns-nav-")
        }

        try {
            screen.runOnUiThread {
                activity.setContent {
                    CompositionLocalProvider(LocalConfiguration provides config, LocalContext provides context) {
                        NaxaServicesTheme(light = true) {
                            Box(Modifier.safeDrawingPadding()) {
                                ErpScreen(false, current.value, api, session, repository, account.displayName, account.roleCode, true,
                                    {}, { visits += it; current.value = it }, {}, null, {}, prefs, "fr", {}, {},
                                    account.activityProfile, {}, false, 0, {}, {})
                            }
                        }
                    }
                }
            }
            val home = screen.onNodeWithTag("ns-nav-DASHBOARD")
            val drawer = screen.onNodeWithTag("ns-header-drawer")
            val menu = screen.onNodeWithTag("ns-header-actions")
            drawer.assertIsDisplayed().assertHasClickAction().assertContentDescriptionEquals("Ouvrir le menu")
            menu.assertIsDisplayed().assertHasClickAction().assertContentDescriptionEquals("Actions de l’écran")

            val tabs = screen.onAllNodes(taggedTabs)
            tabs.assertCountEquals(5)
            home.assertIsSelected()
            val branchTag = tabs.fetchSemanticsNodes()
                .map { it.config[SemanticsProperties.TestTag] }
                .first { it != "ns-nav-DASHBOARD" }
            val branchTab = screen.onNodeWithTag(branchTag)
            for (i in 0 until 5) {
                tabs[i].assertIsDisplayed().assertHasClickAction()
                assertMinimumTouchSize(tabs[i])
            }
            assertMinimumTouchSize(drawer)
            assertMinimumTouchSize(menu)

            // Compose's M3 IconButton may draw 40 dp while accepting touch across 48 dp.
            // Prove the expanded area with pointer input rather than the semantics click action.
            fun visibleDrawerNames(): Int {
                val names = screen.onAllNodesWithText(account.displayName)
                return names.fetchSemanticsNodes().indices.count { names[it].isDisplayed() }
            }
            val visibleBeforeDrawer = visibleDrawerNames()
            tapVerifiedTouchArea(drawer)
            assertEquals(visibleBeforeDrawer + 1, visibleDrawerNames())
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            screen.waitForIdle()
            assertEquals(visibleBeforeDrawer, visibleDrawerNames())

            tapVerifiedTouchArea(menu)
            screen.onNodeWithTag("ns-header-theme").assertIsDisplayed()
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            screen.waitForIdle()
            screen.onNodeWithTag("ns-header-theme").assertDoesNotExist()

            branchTab.performClick()
            branchTab.assertIsSelected()
            val branchRoot = screen.runOnIdle { current.value }
            assertTrue(branchRoot != AppRoute.DASHBOARD && branchRoot != AppRoute.PROFILE)
            assertTrue("The fixture promoter must already be allowed to access PROFILE",
                canAccessConfiguredRoute(AppRoute.PROFILE, account.roleCode, account.activityProfile))
            screen.onNodeWithTag("ns-nav-PROFILE").assertDoesNotExist()
            menu.performClick()
            screen.onNodeWithTag("ns-header-theme").assertIsDisplayed()
            val profileAction = screen.onNodeWithTag("ns-header-action-PROFILE")
            // Popups attach to the Activity, unlike the workspace's test-local FR context.
            val popupLanguage = activity.resources.configuration.locales[0].language
            val expectedProfile = when (popupLanguage) {
                "fr" -> "Profil"
                "en" -> "Profile"
                else -> error("Unexpected popup locale on the QA emulator: $popupLanguage")
            }
            profileAction.assertIsDisplayed().assertHasClickAction().assertTextEquals(expectedProfile)
            profileAction.performSemanticsAction(SemanticsActions.OnClick) { click ->
                assertTrue("The popup Profile action was not handled", click())
            }
            assertRoute(current, AppRoute.PROFILE)

            home.performClick()
            assertRoute(current, AppRoute.DASHBOARD)
            branchTab.performClick()
            assertRoute(current, AppRoute.PROFILE)
            branchTab.assertIsSelected()

            val before = screen.runOnIdle { visits.toList() }
            val automation = instrumentation.uiAutomation
            fun saveFrame(name: String, bitmap: Bitmap) {
                activity.openFileOutput("back-$name.png", 0).use {
                    check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
                }
            }
            // The system compositor and the Compose test clock run independently.
            automation.waitForIdle(250, 5_000)
            screen.waitForIdle()
            val baseline = checkNotNull(automation.takeScreenshot())
            try {
                saveFrame("baseline", baseline)
                val gesture = EdgeGesture(automation, baseline.width, baseline.height)
                gesture.dragFromLeft()
                val centralSamples = try {
                    // Scene entry and the first visible frame can trail the final input event.
                    // Keep the original gesture held, and require two consecutive stable frames.
                    val holdStart = SystemClock.uptimeMillis()
                    var prior: Bitmap? = null
                    var priorCentral = 0
                    var acceptedCentral = 0
                    var maxCentral = 0
                    try {
                        for (index in 1..8) {
                            SystemClock.sleep(170)
                            // UiAutomation samples the Android surface but does not advance the
                            // Compose instrumentation rule's virtual frame clock. Pump rendering
                            // while the physical gesture is still held, before sending CANCEL/UP.
                            val composeBefore = screen.mainClock.currentTime
                            screen.mainClock.advanceTimeByFrame()
                            screen.mainClock.advanceTimeByFrame()
                            instrumentation.waitForIdleSync()
                            val composeAfter = screen.mainClock.currentTime
                            assertTrue("Compose frame clock did not advance", composeAfter > composeBefore)
                            assertEquals("A held gesture must not commit navigation", AppRoute.PROFILE, current.value)
                            val capturedAt = SystemClock.uptimeMillis()
                            val frame = checkNotNull(automation.takeScreenshot())
                            val central = changedGridSamples(baseline, frame)
                            val previous = prior
                            val variation = previous?.let { changedGridSamples(it, frame) }
                            maxCentral = maxOf(maxCentral, central)
                            println("NS_BACK_FRAME=$index held_ms=${capturedAt - holdStart} central=$central variation=$variation compose_before=$composeBefore compose_after=$composeAfter")
                            if (previous != null && priorCentral >= 6 && central >= 6 && variation != null && variation < 6) {
                                saveFrame("held-first", previous)
                                saveFrame("held", frame)
                                frame.recycle()
                                acceptedCentral = minOf(priorCentral, central)
                                break
                            }
                            previous?.recycle()
                            prior = frame
                            priorCentral = central
                        }
                        if (acceptedCentral == 0) prior?.let { saveFrame("held", it) }
                    } finally { prior?.recycle() }
                    println("NS_BACK_MAX_CENTRAL_SAMPLES=$maxCentral")
                    acceptedCentral
                } finally { gesture.cancel() }
                println("NS_BACK_CENTRAL_SAMPLES=$centralSamples")
                // SystemUI completes the rollback asynchronously. Wait for actual
                // restored pixels on consecutive frames, without issuing another input.
                val rollbackStart = SystemClock.uptimeMillis()
                var restoredFrames = 0
                var lastChange = 0
                while (restoredFrames < 2 && SystemClock.uptimeMillis() - rollbackStart < 5_000L) {
                    SystemClock.sleep(120)
                    screen.mainClock.advanceTimeBy(100)
                    instrumentation.waitForIdleSync()
                    assertEquals("The OS cancellation must keep the profile", AppRoute.PROFILE, current.value)
                    val restored = checkNotNull(automation.takeScreenshot())
                    try {
                        lastChange = changedGridSamples(baseline,restored)
                        restoredFrames = if(lastChange < 6) restoredFrames+1 else 0
                        if (restoredFrames == 2) saveFrame("restored",restored)
                    } finally { restored.recycle() }
                }
                println("NS_BACK_RESTORED_FRAMES=$restoredFrames delta=$lastChange")
                assertEquals("Cancelled gesture did not restore the visible profile",2,restoredFrames)
                assertRoute(current, AppRoute.PROFILE)
                assertEquals("The OS cancellation must not navigate", before, screen.runOnIdle { visits.toList() })
                println("NS_BACK_CANCEL_KEPT_PROFILE=true")

                gesture.dragFromLeft()
                gesture.commit()
                // Wait for the OS callback and the renderer. No injected fallback.
                screen.waitUntil(5_000L) { current.value == branchRoot }
                assertRoute(current, branchRoot)
                assertEquals("The committed OS gesture must pop once", before + branchRoot, screen.runOnIdle { visits.toList() })
                automation.waitForIdle(250, 5_000)
                val after = checkNotNull(automation.takeScreenshot())
                try { saveFrame("committed",after) } finally { after.recycle() }
                println("NS_BACK_COMMIT_POPPED_ONCE=true")
                // Do not confuse a system arrow or a successful discrete pop with a native preview.
                assertTrue("No two stable frames with measurable central change while the OS gesture was held: $centralSamples",
                    centralSamples >= 6)
                activity.openFileOutput("workspace-system-gesture-proof.txt", 0).bufferedWriter().use {
                    it.write("os_edge_touch_progress_cancel_commit_verified\n")
                }
            } finally { baseline.recycle() }
        } finally {
            screen.runOnUiThread { activity.setContent {} }
            screen.waitForIdle()
            db.close()
        }
    }

    private fun changedGridSamples(a: Bitmap, b: Bitmap): Int {
        assertEquals(a.width, b.width)
        assertEquals(a.height, b.height)
        // Exclude the status, navigation and back-arrow zones; sample actual application pixels.
        return (3..21).sumOf { row ->
            (4..18).count { col ->
                val x = col * a.width / 24
                val y = row * a.height / 24
                val p = a.getPixel(x, y)
                val q = b.getPixel(x, y)
                listOf(0, 8, 16).any { shift -> kotlin.math.abs(((p shr shift) and 255) - ((q shr shift) and 255)) > 16 }
            }
        }
    }

    private class EdgeGesture(val automation: UiAutomation, width: Int, height: Int) {
        private val start = 3f
        private val finish = width * .48f
        private val y = height * .54f
        private var down = 0L
        private var x = start

        fun dragFromLeft() {
            check(down == 0L)
            down = SystemClock.uptimeMillis()
            x = start
            send(MotionEvent.ACTION_DOWN)
            for (step in 1..16) {
                SystemClock.sleep(18)
                x = start + (finish - start) * step / 16f
                send(MotionEvent.ACTION_MOVE)
            }
        }

        fun cancel() {
            send(MotionEvent.ACTION_CANCEL)
            down = 0L
        }

        fun commit() {
            send(MotionEvent.ACTION_UP)
            down = 0L
        }

        private fun send(action: Int) {
            val finger=MotionEvent.PointerProperties().apply {
                id=0
                toolType=MotionEvent.TOOL_TYPE_FINGER
            }
            val position=MotionEvent.PointerCoords().apply {
                x=this@EdgeGesture.x
                y=this@EdgeGesture.y
                pressure=if(action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_CANCEL) 0f else 1f
                size=.06f
            }
            val evt=MotionEvent.obtain(down,SystemClock.uptimeMillis(),action,1,
                arrayOf(finger),arrayOf(position),0,0,1f,1f,0,0,InputDevice.SOURCE_TOUCHSCREEN,0)
            try {
                assertTrue("Android did not accept input action $action", automation.injectInputEvent(evt, false))
            } finally { evt.recycle() }
        }
    }

    private fun assertRoute(current: androidx.compose.runtime.State<AppRoute>, route: AppRoute) {
        screen.waitForIdle()
        assertEquals(route, screen.runOnIdle { current.value })
    }

    private fun assertMinimumTouchSize(node: SemanticsNodeInteraction) {
        val semantics = node.fetchSemanticsNode()
        val touch = semantics.touchBoundsInRoot
        val drawing = semantics.boundsInRoot
        val density = screen.activity.resources.displayMetrics.density
        assertTrue("Touch target is smaller than 48 dp: ${touch.width} x ${touch.height}, drawing ${drawing.width} x ${drawing.height}, density $density",
            touch.width >= 48 * density - 1 && touch.height >= 48 * density - 1)
    }

    private fun tapVerifiedTouchArea(node: SemanticsNodeInteraction) {
        val semantics = node.fetchSemanticsNode()
        val expansionAbove = semantics.boundsInRoot.top - semantics.touchBoundsInRoot.top
        node.performTouchInput {
            // TouchInputScope coordinates are relative to the node, not the window.
            val y = if (expansionAbove >= 2f) -expansionAbove / 2f else center.y
            click(Offset(center.x, y))
        }
    }
}
