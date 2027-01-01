package app.wanas

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import app.wanas.data.OnThisDayCardRules
import app.wanas.ui.OnThisDayCard
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** بند ٦٩ — كارت «في مثل هذا اليوم»: الظهور، العدّاد، والنقر. */
class OnThisDayCardTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasOnThisDay"

    @Test
    fun theCardHidesWithoutMemoriesAndCountsThemLikeReactNative() {
        val hidden = OnThisDayCardRules.visible(0)
        val shown = OnThisDayCardRules.visible(3)
        val one = OnThisDayCardRules.countLine(1)
        val many = OnThisDayCardRules.countLine(3)
        val capped = OnThisDayCardRules.capped(44)
        val ok = !hidden && shown &&
            one == "عندك 1 ذكرى من السنين اللي فاتت" &&
            many == "عندك 3 ذكريات من السنين اللي فاتت" &&
            capped == 20
        Log.i(tag, "ONTHISDAY_RULES ok=$ok one=$one many=$many capped=$capped")
        assertFalse(hidden)
        assertTrue(shown)
        assertEquals("عندك 1 ذكرى من السنين اللي فاتت", one)
        assertEquals(20, capped)
    }

    @Test
    fun onlyTheSameMonthAndDayCount() {
        val dates = listOf(
            "2020-03-07T10:00:00Z",
            "2021-03-07T10:00:00Z",
            "2022-03-08T10:00:00Z",
            "2019-04-07T10:00:00Z",
            "2023-03-07",
        )
        val count = OnThisDayCardRules.countToday(dates, 3, 7)
        val padded = OnThisDayCardRules.isToday("2024-01-05T00:00:00Z", 1, 5)
        val ok = count == 3 && padded && !OnThisDayCardRules.isToday("2024-01-06T00:00:00Z", 1, 5)
        Log.i(tag, "ONTHISDAY_MATCH ok=$ok count=$count padded=$padded")
        assertEquals(3, count)
        assertTrue(padded)
    }

    @Test
    fun theCardRendersAndOpensTheScreen() {
        var opened = 0
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        OnThisDayCard(count = 2, onOpen = { opened++ })
                    }
                }
            }
        }
        rule.waitForIdle()
        val card = rule.onAllNodesWithTag("onthisday-card").fetchSemanticsNodes().size
        val title = rule.onAllNodesWithTag("onthisday-title", useUnmergedTree = true).fetchSemanticsNodes().size
        val count = rule.onAllNodesWithTag("onthisday-count", useUnmergedTree = true).fetchSemanticsNodes().size
        rule.onAllNodesWithTag("onthisday-card")[0].performClick()
        rule.waitForIdle()
        val ok = card == 1 && title == 1 && count == 1 && opened == 1
        Log.i(tag, "ONTHISDAY_CARD ok=$ok card=$card title=$title count=$count opened=$opened")
        assertEquals(1, card)
        assertEquals(1, count)
        assertEquals(1, opened)
    }

    @Test
    fun theCardDrawsNothingWhenThereAreNoMemories() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        OnThisDayCard(count = 0, onOpen = {})
                    }
                }
            }
        }
        rule.waitForIdle()
        val card = rule.onAllNodesWithTag("onthisday-card").fetchSemanticsNodes().size
        val ok = card == 0
        Log.i(tag, "ONTHISDAY_HIDDEN ok=$ok card=$card")
        assertEquals(0, card)
    }
}
