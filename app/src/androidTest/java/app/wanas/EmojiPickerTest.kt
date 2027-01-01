package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.ui.EMOJI_LIST
import app.wanas.ui.EmojiPicker
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٣٤ — مكوّن emoji-picker: ٦٤ إيموجي، بحث، والضغط بياخد الإيموجي ويقفل.
 * المكافئ لـ`components/emoji-picker.tsx`.
 */
@RunWith(AndroidJUnit4::class)
class EmojiPickerTest {

    private val tag = "WanasEmojiTest"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun thePickerShowsAllEmojisAndPicksOne() {
        var picked: String? = null
        var closed = false
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    EmojiPicker(visible = true, onClose = { closed = true }, onPick = { picked = it })
                }
            }
        }
        rule.waitForIdle()
        val cells = rule.onAllNodesWithTag("emoji-cell").fetchSemanticsNodes().size
        // القايمة lazy: بنتأكد إن آخر إيموجي موجود بالسكرول (مش بس أول شاشة)
        rule.onNodeWithTag("emoji-grid").performScrollToIndex(EMOJI_LIST.lastIndex)
        rule.waitForIdle()
        val lastSeen = rule.onAllNodesWithTag("emoji-cell").fetchSemanticsNodes().isNotEmpty()
        // اختيار أول إيموجي
        rule.onAllNodesWithTag("emoji-cell")[0].performClick()
        rule.waitForIdle()
        val ok = EMOJI_LIST.size == 64 && cells >= 40 && lastSeen && picked == EMOJI_LIST.first() && closed
        Log.i(tag, "EMOJI_PICKER ok=$ok list=${EMOJI_LIST.size} visible=$cells last_seen=$lastSeen picked_len=${picked?.length} closed=$closed")
        assertEquals(64, EMOJI_LIST.size)
        assertEquals(EMOJI_LIST.first(), picked)
        assertTrue("المنتقي ماقفلش بعد الاختيار", closed)
    }

    @Test
    fun theSearchFiltersTheGrid() {
        rule.setContent {
            WanasTheme { WanasDirection { EmojiPicker(visible = true, onClose = {}, onPick = {}) } }
        }
        rule.waitForIdle()
        val all = rule.onAllNodesWithTag("emoji-cell").fetchSemanticsNodes().size
        rule.onAllNodesWithTag("emoji-search")[0].performTextInput(EMOJI_LIST.first())
        rule.waitForIdle()
        val filtered = rule.onAllNodesWithTag("emoji-cell").fetchSemanticsNodes().size
        Log.i(tag, "EMOJI_SEARCH ok=${all >= 40 && filtered == 1} visible=$all filtered=$filtered")
        assertTrue("الشبكة مارسمتش", all >= 40)
        assertEquals(1, filtered)
    }
}
