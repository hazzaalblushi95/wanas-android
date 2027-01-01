package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.LiveReactions
import app.wanas.ui.LiveReactionBus
import app.wanas.ui.LiveReactionLayer
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٥٧ — live-room (الجزء اللي الغرفة نفسها بتملكه): تجميع التفاعلات (١٢٠٠ مللي)
 * وطبقة الفقاعات فوق الفيديو. المكافئ لـ`components/live-room.tsx` + `live_react` في RN.
 */
@RunWith(AndroidJUnit4::class)
class LiveRoomTest {

    private val tag = "WanasLiveRoomTest"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun resetBus() {
        LiveReactionBus.reset()
    }

    @Test
    fun theReactionBatchFollowsTheReactNativeWindow() {
        val b = LiveReactions.Batch()
        val started = b.add("heart", 1_000)
        val second = b.add("fire", 1_100)
        val third = b.add("heart", 1_200)
        val notReadyYet = b.ready(2_100)
        val ready = b.ready(2_200)
        val flushed = b.flush()
        val afterFlush = b.flush()
        val ok = started && !second && !third && !notReadyYet && ready &&
            flushed.size == 2 && flushed[0] == ("heart" to 2) && flushed[1] == ("fire" to 1) &&
            afterFlush.isEmpty() && !b.isOpen()
        Log.i(tag, "LIVE_REACT_BATCH ok=$ok kinds=${flushed.joinToString(",") { it.first + ":" + it.second }} window=${LiveReactions.BATCH_MS}")
        assertTrue("التجميع مش زي RN", ok)
        assertEquals(1200L, LiveReactions.BATCH_MS)
    }

    @Test
    fun theKindsAreOnlyTheFourReactNativeOnes() {
        val unknown = LiveReactions.normalize("dragon")
        val nullKind = LiveReactions.normalize(null)
        val body = LiveReactions.reactBody("star", 3)
        val glyphs = LiveReactions.KINDS.map { LiveReactions.glyph(it) }
        val ok = unknown == "heart" && nullKind == "heart" &&
            body["p_kind"] == "star" && body["p_n"] == 3 &&
            LiveReactions.KINDS == listOf("heart", "fire", "star", "bolt") &&
            glyphs.distinct().size == 4
        Log.i(tag, "LIVE_REACT_KINDS ok=$ok kinds=${LiveReactions.KINDS.joinToString(",")} unknown=$unknown")
        assertEquals("heart", unknown)
        assertEquals("star", body["p_kind"])
        assertEquals(4, glyphs.distinct().size)
    }

    @Test
    fun theReactionLayerDrawsABubbleForEachPush() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        LiveReactionLayer(sessionId = "s1", animated = false)
                    }
                }
            }
        }
        rule.waitForIdle()
        val before = rule.onAllNodesWithTag("live-reaction").fetchSemanticsNodes().size
        LiveReactionBus.push()
        rule.waitForIdle()
        val afterOne = rule.onAllNodesWithTag("live-reaction").fetchSemanticsNodes().size
        LiveReactionBus.push()
        rule.waitForIdle()
        val afterTwo = rule.onAllNodesWithTag("live-reaction").fetchSemanticsNodes().size
        val layer = rule.onAllNodesWithTag("live-reactions").fetchSemanticsNodes().size
        val ok = before == 0 && afterOne == 1 && afterTwo == 2 && layer == 1
        Log.i(tag, "LIVE_REACT_LAYER ok=$ok before=$before after1=$afterOne after2=$afterTwo layer=$layer")
        assertEquals(0, before)
        assertEquals(1, afterOne)
        assertEquals(2, afterTwo)
    }

    @Test
    fun theBubbleDisappearsAfterItsLife() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        LiveReactionLayer(sessionId = "s2", animated = true)
                    }
                }
            }
        }
        rule.waitForIdle()
        LiveReactionBus.push()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("live-reaction").fetchSemanticsNodes().size == 1 }
        val appeared = rule.onAllNodesWithTag("live-reaction").fetchSemanticsNodes().size
        rule.waitUntil(10_000) { rule.onAllNodesWithTag("live-reaction").fetchSemanticsNodes().isEmpty() }
        val gone = rule.onAllNodesWithTag("live-reaction").fetchSemanticsNodes().isEmpty()
        val ok = appeared == 1 && gone
        Log.i(tag, "LIVE_REACT_LIFE ok=$ok appeared=$appeared gone=$gone")
        assertEquals(1, appeared)
        assertTrue("الفقاعة ماختفتش", gone)
    }
}
