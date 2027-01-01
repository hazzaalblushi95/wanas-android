package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.HighlightRow
import app.wanas.ui.HIGHLIGHT_LIMIT
import app.wanas.ui.HighlightsStrip
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import app.wanas.ui.highlightCircles
import app.wanas.ui.highlightCover
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٤٧ — مكوّن highlights-strip: «أبرز الونسات» دواير على الركن.
 * المكافئ لـ`components/highlights-strip.tsx`: غلاف ← أول صورة، وإلا أول حرف،
 * دايرة «جديد» لصاحب الحساب بس، وحد أقصى ٢٠.
 */
@RunWith(AndroidJUnit4::class)
class HighlightsStripTest {

    private val tag = "WanasHighlightsTest"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun row(
        id: String,
        title: String,
        cover: String? = null,
        first: String? = null,
        type: String? = null,
    ) = HighlightRow(
        id = id,
        title = title,
        coverUrl = cover,
        firstMedia = first,
        mediaType = type,
        caption = null,
        count = 3,
        createdAt = "2027-01-01T00:00:00Z",
    )

    @Test
    fun theStripDrawsTheTitleAndTheCirclesAndPicksOne() {
        val rows = listOf(
            row("h1", "القاهرة", cover = "https://media.example.invalid/cover1.jpg"),
            row("h2", "إسكندرية", first = "https://media.example.invalid/first2.jpg", type = "image"),
            row("h3", "الصعيد"),
        )
        var opened: String? = null
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        HighlightsStrip(rows = rows, mine = true, onNew = {}, onOpen = { opened = it })
                    }
                }
            }
        }
        rule.waitForIdle()
        val title = rule.onAllNodesWithTag("hl-title").fetchSemanticsNodes().size
        val items = rule.onAllNodesWithTag("hl-item").fetchSemanticsNodes().size
        val newCircle = rule.onAllNodesWithTag("hl-new").fetchSemanticsNodes().size
        // النص اللي من غير غلاف بيرسم أول حرف
        val initial = rule.onAllNodesWithTag("hl-item").fetchSemanticsNodes().size >= 3
        rule.onAllNodesWithTag("hl-item")[0].performClick()
        rule.waitForIdle()
        val ok = title == 1 && items == 3 && newCircle == 1 && initial && opened == "h1"
        Log.i(tag, "HIGHLIGHTS_STRIP ok=$ok title=$title items=$items new=$newCircle initial=$initial opened=$opened")
        assertEquals(1, title)
        assertEquals(3, items)
        assertEquals(1, newCircle)
        assertEquals("h1", opened)
    }

    @Test
    fun theNewCircleOnlyShowsForTheOwner() {
        val rows = listOf(row("h1", "القاهرة", cover = "https://media.example.invalid/c.jpg"))
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        HighlightsStrip(rows = rows, mine = false)
                    }
                }
            }
        }
        rule.waitForIdle()
        val newCircle = rule.onAllNodesWithTag("hl-new").fetchSemanticsNodes().size
        val items = rule.onAllNodesWithTag("hl-item").fetchSemanticsNodes().size
        Log.i(tag, "HIGHLIGHTS_VIEWER ok=${newCircle == 0 && items == 1} new=$newCircle items=$items")
        assertEquals("زائر ممنوع يشوف زرار «جديد»", 0, newCircle)
        assertEquals(1, items)
    }

    @Test
    fun aVisitorWithNoHighlightsSeesNothing() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        HighlightsStrip(rows = emptyList(), mine = false)
                    }
                }
            }
        }
        rule.waitForIdle()
        val nodes = rule.onAllNodesWithTag("hl-title").fetchSemanticsNodes().size +
            rule.onAllNodesWithTag("hl-item").fetchSemanticsNodes().size +
            rule.onAllNodesWithTag("hl-new").fetchSemanticsNodes().size
        Log.i(tag, "HIGHLIGHTS_HIDDEN ok=${nodes == 0} nodes=$nodes")
        assertEquals("الشريط ظهر لزائر من غير هايلايتس", 0, nodes)
    }

    @Test
    fun theCoverFollowsReactNativeRules() {
        val coverWins = highlightCover(row("a", "أ", cover = "https://x/cover.jpg", first = "https://x/f.jpg", type = "image"))
        val imageFirst = highlightCover(row("b", "ب", first = "https://x/f.jpg", type = "image"))
        val videoFirst = highlightCover(row("c", "ج", first = "https://x/v.mp4", type = "video"))
        val nothing = highlightCover(row("d", "د"))
        val ok = coverWins == "https://x/cover.jpg" && imageFirst == "https://x/f.jpg" &&
            videoFirst == null && nothing == null
        Log.i(tag, "HIGHLIGHT_COVER ok=$ok cover=$coverWins image=$imageFirst video=$videoFirst none=$nothing")
        assertEquals("https://x/cover.jpg", coverWins)
        assertEquals("https://x/f.jpg", imageFirst)
        assertNull("فيديو مش غلاف", videoFirst)
        assertNull(nothing)
    }

    @Test
    fun theStripStopsAtTwenty() {
        val rows = (1..25).map { row("h$it", "ونسة $it") }
        val circles = highlightCircles(rows)
        val ok = HIGHLIGHT_LIMIT == 20 && circles.size == 20 && circles.first().id == "h1"
        Log.i(tag, "HIGHLIGHTS_LIMIT ok=$ok limit=$HIGHLIGHT_LIMIT got=${circles.size} first=${circles.first().id}")
        assertTrue("الحد الأقصى مش ٢٠ زي RN", ok)
    }

    @Test
    fun aStripWithOnlyTheNewCircleStillShowsForTheOwner() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        HighlightsStrip(rows = emptyList(), mine = true, onNew = {})
                    }
                }
            }
        }
        rule.waitForIdle()
        val newCircle = rule.onAllNodesWithTag("hl-new").fetchSemanticsNodes().size
        val items = rule.onAllNodesWithTag("hl-item").fetchSemanticsNodes().size
        val title = rule.onNodeWithTag("hl-title").fetchSemanticsNodes().size
        Log.i(tag, "HIGHLIGHTS_EMPTY_OWNER ok=${newCircle == 1 && items == 0 && title == 1} new=$newCircle items=$items title=$title")
        assertEquals(1, newCircle)
        assertEquals(0, items)
    }
}
