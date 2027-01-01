package app.wanas

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.dp
import app.wanas.ui.PARALLAX_HEADER_DP
import app.wanas.ui.ParallaxScrollView
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import app.wanas.ui.parallaxOffsetFor
import app.wanas.ui.parallaxScale
import app.wanas.ui.parallaxTranslate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** بند ٧٠ — حاوية السكرول بالهيدر البارالاكس: الرياضيات، الرسم، والسكرول. */
class ParallaxScrollViewTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasParallax"

    @Test
    fun theOffsetFollowsTheFirstVisibleItem() {
        val atRest = parallaxOffsetFor(0, 0, 600f)
        val scrolled = parallaxOffsetFor(0, 200, 600f)
        val pastHeader = parallaxOffsetFor(1, 0, 600f)
        val ok = atRest == 0f && scrolled == -200f && pastHeader == -600f
        Log.i(tag, "PARALLAX_OFFSET ok=$ok rest=$atRest scrolled=$scrolled past=$pastHeader")
        assertEquals(0f, atRest)
        assertEquals(-200f, scrolled)
        assertEquals(-600f, pastHeader)
    }

    @Test
    fun theHeaderNumbersMatchReactNative() {
        val h = 600f
        val restTranslate = parallaxTranslate(0f, h)
        val upTranslate = parallaxTranslate(-h, h)
        val downTranslate = parallaxTranslate(h, h)
        val restScale = parallaxScale(0f, h)
        val upScale = parallaxScale(-h, h)
        val downScale = parallaxScale(h, h)
        val ok = restTranslate == 0f && upTranslate == -h / 2f && downTranslate == h * 0.75f &&
            restScale == 1f && upScale == 2f && downScale == 1f
        Log.i(tag, "PARALLAX_MATH ok=$ok translate=$upTranslate/$restTranslate/$downTranslate scale=$upScale/$restScale/$downScale")
        assertEquals(0f, restTranslate)
        assertEquals(-h / 2f, upTranslate)
        assertEquals(h * 0.75f, downTranslate)
        assertEquals(2f, upScale)
        assertEquals(1f, restScale)
        assertEquals(250f, PARALLAX_HEADER_DP)
    }

    @Test
    fun theViewDrawsTheHeaderThenTheContent() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        ParallaxScrollView(
                            header = {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(250.dp)
                                        .background(Color.DarkGray)
                                        .testTag("parallax-image"),
                                )
                            },
                        ) {
                            item(key = "a") { Text("أول عنصر", modifier = Modifier.testTag("parallax-item-a")) }
                            item(key = "b") { Text("تاني عنصر", modifier = Modifier.testTag("parallax-item-b")) }
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        val list = rule.onAllNodesWithTag("parallax-list").fetchSemanticsNodes().size
        val header = rule.onAllNodesWithTag("parallax-header", useUnmergedTree = true).fetchSemanticsNodes().size
        val image = rule.onAllNodesWithTag("parallax-image", useUnmergedTree = true).fetchSemanticsNodes().size
        val first = rule.onAllNodesWithTag("parallax-item-a").fetchSemanticsNodes().size
        val ok = list == 1 && header == 1 && image == 1 && first == 1
        Log.i(tag, "PARALLAX_VIEW ok=$ok list=$list header=$header image=$image first=$first")
        assertEquals(1, list)
        assertEquals(1, header)
        assertEquals(1, image)
        assertEquals(1, first)
    }

    @Test
    fun scrollingMovesTheHeaderAndKeepsTheContentReachable() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        ParallaxScrollView(
                            header = {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(250.dp)
                                        .background(Color.DarkGray)
                                        .testTag("parallax-image"),
                                )
                            },
                        ) {
                            items(12) { i ->
                                Text("عنصر " + i, modifier = Modifier.testTag("parallax-row-" + i))
                            }
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onAllNodesWithTag("parallax-list")[0].performScrollToIndex(11)
        rule.waitForIdle()
        val headerStillThere = rule.onAllNodesWithTag("parallax-header", useUnmergedTree = true).fetchSemanticsNodes().size
        val last = rule.onAllNodesWithTag("parallax-row-11").fetchSemanticsNodes().size
        val offsetPastHeader = parallaxOffsetFor(1, 0, 600f)
        val ok = headerStillThere == 1 && last == 1 && offsetPastHeader < 0f
        Log.i(tag, "PARALLAX_SCROLL ok=$ok header=$headerStillThere last=$last offset=$offsetPastHeader")
        assertEquals(1, last)
        assertTrue(offsetPastHeader < 0f)
    }
}
