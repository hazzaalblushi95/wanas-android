package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import app.wanas.ui.pkg_c.GuestFlags
import app.wanas.ui.pkg_c.LiveCommentRow
import app.wanas.ui.pkg_c.LiveOverlayBar
import app.wanas.ui.pkg_c.LiveOverlayRules
import app.wanas.ui.pkg_c.LivePing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٥٦ — live-overlay: عدّاد المشاهدين والقلوب، مفاتيح المضيف، أزرار التفاعل،
 * وتجميع التعليقات بلا تكرار وبسقف ٨٠. المكافئ لـ`components/live-overlay.tsx`.
 */
@RunWith(AndroidJUnit4::class)
class LiveOverlayTest {

    private val tag = "WanasLiveOverlayTest"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun thePingParsesTheReactNativeShape() {
        val p = LiveOverlayRules.parsePing(
            """{"status":"live","viewers":12,"likes":40,"comments":true,"reactions":false,"guests":true}""",
        )
        val ended = LiveOverlayRules.parsePing("""{"status":"ended","viewers":0}""")
        val gone = LiveOverlayRules.parsePing("""{"status":"gone"}""")
        val broken = LiveOverlayRules.parsePing("مش جيسون")
        val ok = p?.viewers == 12 && p.likes == 40 && p.comments == true && p.reactions == false &&
            p.guests == true && !LiveOverlayRules.ended(p) &&
            LiveOverlayRules.ended(ended) && LiveOverlayRules.ended(gone) && broken == null
        Log.i(tag, "LIVE_OVERLAY_PING ok=$ok viewers=${p?.viewers} likes=${p?.likes} ended=${LiveOverlayRules.ended(ended)}")
        assertEquals(12, p?.viewers)
        assertEquals(false, p?.reactions)
        assertTrue(LiveOverlayRules.ended(gone))
        assertNull(broken)
    }

    @Test
    fun theCommentsMergeWithoutDuplicatesAndStopAtEighty() {
        val seen = HashSet<String>()
        val first = (1..50).map { LiveCommentRow("c$it", "u$it", "comment", "نص $it") }
        var rows = LiveOverlayRules.mergeRows(emptyList(), first, seen)
        val again = LiveOverlayRules.mergeRows(rows, first, seen)
        val more = (51..100).map { LiveCommentRow("c$it", "u$it", "comment", "نص $it") }
        rows = LiveOverlayRules.mergeRows(rows, more, seen)
        val ok = again.size == 50 && rows.size == LiveOverlayRules.MAX_ROWS &&
            rows.first().id == "c21" && rows.last().id == "c100" && LiveOverlayRules.MAX_ROWS == 80
        Log.i(tag, "LIVE_OVERLAY_MERGE ok=$ok first=${rows.first().id} last=${rows.last().id} size=${rows.size} dup_kept=${again.size}")
        assertEquals(50, again.size)
        assertEquals(80, rows.size)
        assertEquals("c100", rows.last().id)
    }

    @Test
    fun theSystemLinesMatchTheReactNativeWords() {
        val join = LiveOverlayRules.systemLine("join", "سالم")
        val leave = LiveOverlayRules.systemLine("leave", "منى")
        val comment = LiveOverlayRules.systemLine("comment", "سالم")
        val ok = join == "سالم دخل البث" && leave == "منى خرج من البث" && comment == null &&
            LiveOverlayRules.isComment("comment") && !LiveOverlayRules.isComment("join")
        Log.i(tag, "LIVE_OVERLAY_SYS ok=$ok join='$join' leave='$leave'")
        assertEquals("سالم دخل البث", join)
        assertEquals("منى خرج من البث", leave)
        assertNull(comment)
    }

    @Test
    fun theViewerSeesCountsAndTheFourReactionButtons() {
        var reacted: String? = null
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        LiveOverlayBar(
                            viewers = 12,
                            likes = 40,
                            host = false,
                            flags = GuestFlags(reactions = true),
                            onReact = { reacted = it },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val viewers = rule.onAllNodesWithTag("lo-viewers").fetchSemanticsNodes().size
        val likes = rule.onAllNodesWithTag("lo-likes").fetchSemanticsNodes().size
        val buttons = listOf("heart", "fire", "star", "bolt").map {
            rule.onAllNodesWithTag("lo-react-" + it).fetchSemanticsNodes().size
        }
        rule.onAllNodesWithTag("lo-react-star")[0].performClick()
        rule.waitForIdle()
        val hostTools = rule.onAllNodesWithTag("lo-comments").fetchSemanticsNodes().size
        val ok = viewers == 1 && likes == 1 && buttons.all { it == 1 } && reacted == "star" && hostTools == 0
        Log.i(tag, "LIVE_OVERLAY_VIEWER ok=$ok viewers=$viewers likes=$likes buttons=$buttons reacted=$reacted")
        assertEquals(1, viewers)
        assertTrue(buttons.all { it == 1 })
        assertEquals("star", reacted)
        assertEquals(0, hostTools)
    }

    @Test
    fun theHostSeesTheTwoSwitchesAndNoReactionButtons() {
        var comments = 0
        var reactions = 0
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        LiveOverlayBar(
                            viewers = 3,
                            likes = 9,
                            host = true,
                            flags = GuestFlags(comments = false, reactions = true),
                            onToggleComments = { comments++ },
                            onToggleReactions = { reactions++ },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val commentsChip = rule.onAllNodesWithTag("lo-comments").fetchSemanticsNodes().size
        val reactionsChip = rule.onAllNodesWithTag("lo-reactions").fetchSemanticsNodes().size
        val heart = rule.onAllNodesWithTag("lo-react-heart").fetchSemanticsNodes().size
        rule.onAllNodesWithTag("lo-comments")[0].performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("lo-reactions")[0].performClick()
        rule.waitForIdle()
        val ok = commentsChip == 1 && reactionsChip == 1 && heart == 0 && comments == 1 && reactions == 1
        Log.i(tag, "LIVE_OVERLAY_HOST ok=$ok comments=$commentsChip reactions=$reactionsChip heart=$heart toggled=$comments/$reactions")
        assertEquals(1, commentsChip)
        assertEquals(0, heart)
        assertEquals(1, comments)
        assertEquals(1, reactions)
    }

    @Test
    fun aClosedReactionsSwitchHidesTheButtons() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        LiveOverlayBar(viewers = 1, likes = 1, host = false, flags = GuestFlags(reactions = false))
                    }
                }
            }
        }
        rule.waitForIdle()
        val buttons = rule.onAllNodesWithTag("lo-react-heart").fetchSemanticsNodes().size
        val viewers = rule.onAllNodesWithTag("lo-viewers").fetchSemanticsNodes().size
        val ok = buttons == 0 && viewers == 1 && !LiveOverlayRules.canReact(GuestFlags(reactions = false))
        Log.i(tag, "LIVE_OVERLAY_CLOSED ok=$ok buttons=$buttons viewers=$viewers")
        assertEquals(0, buttons)
        assertEquals(1, viewers)
        assertFalse(LiveOverlayRules.canReact(GuestFlags(reactions = false)))
        assertTrue(LiveOverlayRules.canReact(GuestFlags(reactions = true)))
    }
}
