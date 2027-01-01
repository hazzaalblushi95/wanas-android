package app.wanas

import android.graphics.Color as AndroidColor
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.ui.LAUNCH_AUTHOR
import app.wanas.ui.LAUNCH_WORDMARK
import app.wanas.ui.LaunchSplash
import app.wanas.ui.SPLASH_CAP_MS
import app.wanas.ui.SPLASH_FADE_MS
import app.wanas.ui.SPLASH_MIN_MS
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import app.wanas.ui.splashBackground
import app.wanas.ui.splashForeground
import app.wanas.ui.splashShouldFade
import app.wanas.ui.splashWaitMs
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٥٣ — مكوّن launch-splash: ١٫٨ث على الأقل، سقف ٣٫٥ث لو الخط ما جاش، Fade ٢٨٠ مللي،
 * واختفاء فوري لو المستخدم قافل الحركة. الدارك #000/#FFF واللايت #FFF/#000.
 */
@RunWith(AndroidJUnit4::class)
class LaunchSplashTest {

    private val tag = "WanasSplashTest"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun theTimingMatchesReactNative() {
        val waitAt0 = splashWaitMs(0)
        val waitAt1000 = splashWaitMs(1000)
        val waitAt2000 = splashWaitMs(2000)
        val fadeEarly = splashShouldFade(1200, fontsReady = true, reducedMotion = false)
        val fadeAtMin = splashShouldFade(1800, fontsReady = true, reducedMotion = false)
        val capNotYet = splashShouldFade(1800, fontsReady = false, reducedMotion = false)
        val capReached = splashShouldFade(3500, fontsReady = false, reducedMotion = false)
        val reduced = splashShouldFade(100, fontsReady = false, reducedMotion = true)
        val ok = waitAt0 == 1800L && waitAt1000 == 800L && waitAt2000 == 0L &&
            !fadeEarly && fadeAtMin && !capNotYet && capReached && reduced &&
            SPLASH_MIN_MS == 1800L && SPLASH_CAP_MS == 3500L && SPLASH_FADE_MS == 280
        Log.i(tag, "SPLASH_TIMING ok=$ok wait0=$waitAt0 wait1000=$waitAt1000 at_min=$fadeAtMin cap=$capReached reduced=$reduced")
        assertEquals(1800L, waitAt0)
        assertEquals(800L, waitAt1000)
        assertEquals(0L, waitAt2000)
        assertTrue("الانتظار الأول مش ١٫٨ث", fadeAtMin)
        assertTrue("السقف مش ٣٫٥ث", capReached)
        assertTrue("قافل الحركة لازم يختفي فورًا", reduced)
    }

    @Test
    fun theColorsFollowTheSystemTheme() {
        val darkBg = splashBackground(true).toArgb()
        val darkFg = splashForeground(true).toArgb()
        val lightBg = splashBackground(false).toArgb()
        val lightFg = splashForeground(false).toArgb()
        val ok = darkBg == 0xFF000000.toInt() && darkFg == 0xFFFFFFFF.toInt() &&
            lightBg == 0xFFFFFFFF.toInt() && lightFg == 0xFF000000.toInt()
        Log.i(tag, "SPLASH_COLORS ok=$ok dark=${Integer.toHexString(darkBg)} light=${Integer.toHexString(lightBg)}")
        assertEquals(0xFF000000.toInt(), darkBg)
        assertEquals(0xFFFFFFFF.toInt(), lightBg)
        assertEquals(0xFF000000.toInt(), lightFg)
    }

    @Test
    fun theSplashShowsTheIdentityAndThenGoesAway() {
        var gone = false
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    LaunchSplash(
                        fontsReady = true,
                        dark = true,
                        reducedMotion = false,
                        onGone = { gone = true },
                        minMs = 0L,
                        fadeMs = 0,
                    )
                }
            }
        }
        rule.waitUntil(10_000) { gone }
        val nodes = rule.onAllNodesWithTag("launch-splash").fetchSemanticsNodes().size
        val ok = gone && nodes == 0
        Log.i(tag, "SPLASH_GONE ok=$ok on_gone=$gone nodes=$nodes")
        assertTrue("الشاشة ماختفتش بعد الـFade", ok)
    }

    @Test
    fun theIdentityTextsAndLogoAreThere() {
        rule.mainClock.autoAdvance = false
        var gone = false
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    LaunchSplash(
                        fontsReady = true,
                        dark = false,
                        onGone = { gone = true },
                        minMs = 60_000L,
                        fadeMs = 0,
                    )
                }
            }
        }
        rule.waitForIdle()
        val root = rule.onAllNodesWithTag("launch-splash").fetchSemanticsNodes().size
        val author = rule.onAllNodesWithTag("splash-author").fetchSemanticsNodes()
        val wordmark = rule.onAllNodesWithTag("splash-wordmark").fetchSemanticsNodes()
        val logo = rule.onAllNodesWithTag("splash-logo").fetchSemanticsNodes()
        val density = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
            .targetContext.resources.displayMetrics.density
        val logoPx = if (logo.isEmpty()) 0 else logo[0].size.width
        val logoDp = logoPx / density
        val authorOk = runCatching {
            rule.onAllNodesWithTag("splash-author")[0].assertTextEquals(LAUNCH_AUTHOR)
            true
        }.getOrDefault(false)
        val wordmarkOk = runCatching {
            rule.onAllNodesWithTag("splash-wordmark")[0].assertTextEquals(LAUNCH_WORDMARK)
            true
        }.getOrDefault(false)
        val ok = root == 1 && author.size == 1 && wordmark.size == 1 && logo.size == 1 &&
            Math.abs(logoDp - 120f) < 2f && authorOk && wordmarkOk && !gone
        Log.i(tag, "SPLASH_IDENTITY ok=$ok root=$root author_ok=$authorOk wordmark_ok=$wordmarkOk logo_dp=${"%.1f".format(logoDp)}")
        assertEquals(1, root)
        assertEquals(1, logo.size)
        assertEquals(true, authorOk)
        assertEquals(true, wordmarkOk)
        assertEquals(LAUNCH_WORDMARK, "WANAS")
    }

    @Test
    fun theReducedMotionSkipsTheFade() {
        var gone = false
        val started = System.currentTimeMillis()
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    LaunchSplash(
                        fontsReady = false,
                        dark = true,
                        reducedMotion = true,
                        onGone = { gone = true },
                        minMs = 60_000L,
                        fadeMs = 5_000,
                    )
                }
            }
        }
        rule.waitUntil(10_000) { gone }
        val took = System.currentTimeMillis() - started
        val ok = gone && took < 3_000
        Log.i(tag, "SPLASH_REDUCED ok=$ok took_ms=$took")
        assertTrue("قافل الحركة استنى الـFade", ok)
    }

    @Test
    fun theLightSplashUsesABlackLogoOnWhite() {
        // اللايت: خلفية بيضا ونص أسود — بيتأكد من الدالة نفسها اللي الشاشة بتستخدمها
        val bg = splashBackground(false)
        val fg = splashForeground(false)
        val ok = bg.toArgb() == 0xFFFFFFFF.toInt() && fg.toArgb() == 0xFF000000.toInt() &&
            AndroidColor.alpha(0xFF000000.toInt()) == 255
        Log.i(tag, "SPLASH_LIGHT ok=$ok bg=${Integer.toHexString(bg.toArgb())}")
        assertTrue(ok)
    }
}
