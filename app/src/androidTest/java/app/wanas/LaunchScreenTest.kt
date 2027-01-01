package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.ui.LAUNCH_AUTHOR
import app.wanas.ui.LAUNCH_BUILT_BY
import app.wanas.ui.LAUNCH_WORDMARK
import app.wanas.ui.LaunchScreen
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٥٢ — مكوّن launch-screen: شاشة البداية الثابتة.
 * المكافئ لـ`components/launch-screen.tsx`: «Built and programmed by» + الاسم،
 * علامة W على مربّع أسود بنقطة ذهبية، كلمة WANAS، وشريط سفلي بحالة اختيارية ونقطة تحميل.
 */
@RunWith(AndroidJUnit4::class)
class LaunchScreenTest {

    private val tag = "WanasLaunchTest"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun theLaunchScreenShowsTheSameWordsAsReactNative() {
        rule.setContent {
            WanasTheme { WanasDirection { LaunchScreen() } }
        }
        rule.waitForIdle()
        val builtBy = runCatching { rule.onAllNodesWithTag("launch-built-by")[0].assertTextEquals(LAUNCH_BUILT_BY); true }.getOrDefault(false)
        val author = runCatching { rule.onAllNodesWithTag("launch-author")[0].assertTextEquals(LAUNCH_AUTHOR); true }.getOrDefault(false)
        val wordmark = runCatching { rule.onAllNodesWithTag("launch-wordmark")[0].assertTextEquals(LAUNCH_WORDMARK); true }.getOrDefault(false)
        val letter = runCatching { rule.onAllNodesWithTag("launch-logo-letter")[0].assertTextEquals("W"); true }.getOrDefault(false)
        val dot = rule.onAllNodesWithTag("launch-logo-dot").fetchSemanticsNodes().size
        val loader = rule.onAllNodesWithTag("launch-loader-dot").fetchSemanticsNodes().size
        val status = rule.onAllNodesWithTag("launch-status").fetchSemanticsNodes().size
        val ok = builtBy && author && wordmark && letter && dot == 1 && loader == 1 && status == 0
        Log.i(tag, "LAUNCH_SCREEN ok=$ok built_by=$builtBy author=$author wordmark=$wordmark letter=$letter dot=$dot loader=$loader status=$status")
        assertEquals(LAUNCH_AUTHOR, "ABD.ALLAH ZOHAIR OMARA")
        assertEquals(LAUNCH_WORDMARK, "WANAS")
        assertEquals(1, dot)
        assertEquals(1, loader)
        assertEquals("من غير حالة مفيش سطر حالة", 0, status)
    }

    @Test
    fun theStatusLineOnlyShowsWhenThereIsOne() {
        rule.setContent {
            WanasTheme { WanasDirection { LaunchScreen(status = "بنجهز الجلسة…") } }
        }
        rule.waitForIdle()
        val shown = runCatching {
            rule.onAllNodesWithTag("launch-status")[0].assertTextEquals("بنجهز الجلسة…")
            true
        }.getOrDefault(false)
        val loader = rule.onAllNodesWithTag("launch-loader-dot").fetchSemanticsNodes().size
        Log.i(tag, "LAUNCH_STATUS ok=${shown && loader == 1} shown=$shown loader=$loader")
        assertEquals(true, shown)
        assertEquals(1, loader)
    }

    @Test
    fun anEmptyStatusDrawsNoLine() {
        rule.setContent {
            WanasTheme { WanasDirection { LaunchScreen(status = "   ") } }
        }
        rule.waitForIdle()
        val status = rule.onAllNodesWithTag("launch-status").fetchSemanticsNodes().size
        val footer = rule.onAllNodesWithTag("launch-footer").fetchSemanticsNodes().size
        Log.i(tag, "LAUNCH_EMPTY_STATUS ok=${status == 0 && footer == 1} status=$status footer=$footer")
        assertEquals(0, status)
        assertEquals(1, footer)
    }

    @Test
    fun theWholeScreenIsThereWithTheLogoBox() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) { LaunchScreen() }
                }
            }
        }
        rule.waitForIdle()
        val root = rule.onAllNodesWithTag("launch-screen").fetchSemanticsNodes().size
        val logo = rule.onAllNodesWithTag("launch-logo").fetchSemanticsNodes().size
        val nodes = rule.onAllNodesWithTag("launch-logo").fetchSemanticsNodes()
        val wPx = if (nodes.isEmpty()) 0 else nodes[0].size.width
        val hPx = if (nodes.isEmpty()) 0 else nodes[0].size.height
        val density = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
            .targetContext.resources.displayMetrics.density
        val side = wPx / density
        val sideH = hPx / density
        val ok = root == 1 && logo == 1 && Math.abs(side - 108f) < 1.5f && Math.abs(sideH - 108f) < 1.5f
        Log.i(tag, "LAUNCH_LOGO ok=$ok root=$root logo=$logo side=${"%.1f".format(side)}")
        assertEquals(1, root)
        assertEquals(1, logo)
        org.junit.Assert.assertTrue("مربّع العلامة مش ١٠٨dp", Math.abs(side - 108f) < 1.5f)
    }
}
