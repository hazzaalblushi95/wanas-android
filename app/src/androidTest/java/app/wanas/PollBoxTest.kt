package app.wanas

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import app.wanas.data.PollBoxRules
import app.wanas.data.PostPoll
import app.wanas.ui.PollBox
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** بند ٧٢ — استطلاع المنشور: النسب، الظهور، والتصويت. */
class PollBoxTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasPoll"

    private fun poll(mine: Int? = null) = PostPoll(
        options = listOf("أيوه", "لأ", "مش متأكد"),
        counts = listOf(3, 1, 0),
        mine = mine,
    )

    @Test
    fun thePercentagesAndTotalsMatchReactNative() {
        val total = PollBoxRules.total(listOf(3, 1, 0))
        val first = PollBoxRules.pct(3, total)
        val second = PollBoxRules.pct(1, total)
        val zero = PollBoxRules.pct(0, 4)
        val empty = PollBoxRules.pct(0, 0)
        val missing = PollBoxRules.countAt(listOf(3), 2)
        val line = PollBoxRules.votesLine(4)
        val ok = total == 4 && first == 75 && second == 25 && zero == 0 && empty == 0 &&
            missing == 0 && line == "4 صوت"
        Log.i(tag, "POLL_RULES ok=$ok total=$total pct=$first/$second/$zero empty=$empty line=$line")
        assertEquals(4, total)
        assertEquals(75, first)
        assertEquals(25, second)
        assertEquals("4 صوت", line)
    }

    @Test
    fun theResultsShowOnlyAfterVoting() {
        val before = PollBoxRules.showPct(null)
        val after = PollBoxRules.showPct(1)
        val mineOne = PollBoxRules.isMine(1, 1)
        val mineOther = PollBoxRules.isMine(1, 2)
        val voted = PollBoxRules.afterVote(poll(), 2)
        val hidden = PollBoxRules.visible(null)
        val shown = PollBoxRules.visible(poll())
        val ok = !before && after && mineOne && !mineOther && voted.mine == 2 && !hidden && shown
        Log.i(tag, "POLL_STATE ok=$ok before=$before after=$after voted=$voted")
        assertFalse(before)
        assertTrue(after)
        assertEquals(2, voted.mine)
        assertFalse(hidden)
        assertTrue(shown)
    }

    @Test
    fun theBoxDrawsTheOptionsAndTheTotal() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        PollBox(poll = poll())
                    }
                }
            }
        }
        rule.waitForIdle()
        val box = rule.onAllNodesWithTag("poll-box").fetchSemanticsNodes().size
        val opt0 = rule.onAllNodesWithTag("poll-option-0").fetchSemanticsNodes().size
        val opt2 = rule.onAllNodesWithTag("poll-option-2").fetchSemanticsNodes().size
        val total = rule.onAllNodesWithTag("poll-total", useUnmergedTree = true).fetchSemanticsNodes().size
        val pctBefore = rule.onAllNodesWithTag("poll-pct-0", useUnmergedTree = true).fetchSemanticsNodes().size
        val ok = box == 1 && opt0 == 1 && opt2 == 1 && total == 1 && pctBefore == 0
        Log.i(tag, "POLL_VIEW ok=$ok box=$box opt0=$opt0 opt2=$opt2 total=$total pct=$pctBefore")
        assertEquals(1, box)
        assertEquals(1, opt2)
        assertEquals("النسب مخفية قبل التصويت", 0, pctBefore)
    }

    @Test
    fun votingReportsTheChoiceAndShowsTheBars() {
        val votes = mutableListOf<Int>()
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        PollBox(poll = poll(), onVote = { votes += it })
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onAllNodesWithTag("poll-option-0")[0].performClick()
        rule.waitForIdle()
        val pct = rule.onAllNodesWithTag("poll-pct-0", useUnmergedTree = true).fetchSemanticsNodes().size
        val fill = rule.onAllNodesWithTag("poll-fill-0", useUnmergedTree = true).fetchSemanticsNodes().size
        val ok = votes == listOf(0) && pct == 1 && fill == 1
        Log.i(tag, "POLL_VOTE ok=$ok votes=$votes pct=$pct fill=$fill")
        assertEquals(listOf(0), votes)
        assertEquals(1, pct)
        assertEquals(1, fill)
    }

    @Test
    fun aPostWithoutAPollDrawsNothing() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        PollBox(poll = null)
                    }
                }
            }
        }
        rule.waitForIdle()
        val box = rule.onAllNodesWithTag("poll-box").fetchSemanticsNodes().size
        val ok = box == 0
        Log.i(tag, "POLL_HIDDEN ok=$ok box=$box")
        assertEquals(0, box)
    }
}
