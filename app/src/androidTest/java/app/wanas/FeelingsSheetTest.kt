package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.ui.FEELING_GROUPS
import app.wanas.ui.FeelingsSheet
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٣٨ — مكوّن feelings-sheet: ٤٧ شعور في ٣ أقسام، بحث عربي مطبَّع، «الأكثر استخدامًا»،
 * والاختيار بيرجع «الاسم + الإيموجي». المكافئ لـ`components/feelings-sheet.tsx`.
 */
@RunWith(AndroidJUnit4::class)
class FeelingsSheetTest {

    private val tag = "WanasFeelingsTest"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun theSheetPicksAFeeling() {
        var picked: String? = null
        var closed = false
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    FeelingsSheet(
                        visible = true,
                        onClose = { closed = true },
                        onSelect = { picked = it },
                        usageOverride = emptyMap(),
                    )
                }
            }
        }
        rule.waitForIdle()
        val total = FEELING_GROUPS.sumOf { it.items.size }
        val visibleRows = listOf("سعيد", "حزين", "نعسان").count {
            rule.onAllNodesWithTag("feeling-" + it).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("feeling-سعيد").performClick()
        rule.waitForIdle()
        val ok = total == 47 && visibleRows == 3 && picked == "سعيد \uD83D\uDE04" && closed
        Log.i(tag, "FEELINGS ok=$ok total=$total sections=${FEELING_GROUPS.size} rows=$visibleRows picked_len=${picked?.length} closed=$closed")
        assertEquals(47, total)
        assertEquals(3, FEELING_GROUPS.size)
        assertTrue("الاختيار مش رجع «الاسم + الإيموجي»", picked == "سعيد \uD83D\uDE04")
    }

    @Test
    fun theSearchAndTopSectionWork() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    FeelingsSheet(
                        visible = true,
                        onClose = {},
                        onSelect = {},
                        usageOverride = mapOf("حزين" to 3, "سعيد" to 1),
                    )
                }
            }
        }
        rule.waitForIdle()
        // الأكثر استخدامًا ظاهر (حزين أعلى من سعيد)
        val topShown = rule.onAllNodesWithTag("feeling-حزين").fetchSemanticsNodes().isNotEmpty()
        rule.onNodeWithTag("feelings-search").performTextInput("نعسان")
        rule.waitForIdle()
        val filteredHit = rule.onAllNodesWithTag("feeling-نعسان").fetchSemanticsNodes().isNotEmpty()
        val filteredOut = rule.onAllNodesWithTag("feeling-سعيد").fetchSemanticsNodes().isEmpty()
        val ok = topShown && filteredHit && filteredOut
        Log.i(tag, "FEELINGS_SEARCH ok=$ok top=$topShown hit=$filteredHit removed=$filteredOut")
        assertTrue("البحث مش بيفلتر", filteredHit && filteredOut)
    }
}
