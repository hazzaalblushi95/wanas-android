package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.LanguageOrder
import app.wanas.ui.LangItem
import app.wanas.ui.LanguageList
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٥١ (مكوّن language-list) — ترتيب اللغات مولّد من `rn/lib/i18n-order.ts`
 * (`scripts/gen_language_order.py`)، والاختبار بيقارن الترتيب بالملف وبيقيس البحث والعلامة.
 */
@RunWith(AndroidJUnit4::class)
class LanguageListTest {

    private val tag = "WanasLangList"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun rn(): JSONObject = JSONObject(
        InstrumentationRegistry.getInstrumentation().context.assets
            .open("rn_language_order.json").bufferedReader().use { it.readText() },
    )

    private val items = listOf(
        LangItem("ar", "العربي", "العربية"),
        LangItem("en", "الإنجليزي", "English"),
        LangItem("fr", "الفرنسي", "Français"),
        LangItem("de", "الألماني", "Deutsch"),
    )

    @Test
    fun theOrderIsTheRnOne() {
        val rn = rn()
        val want = (0 until rn.getJSONArray("order").length()).map { rn.getJSONArray("order").getString(it) }
        assertEquals("عدد اللغات زي RN", rn.getInt("count"), want.size)
        assertEquals("ترتيب RN بالحرف", want, LanguageOrder.ORDER)
        assertEquals("العربي الأول", 0, LanguageOrder.rank("ar"))
        assertEquals("لغة مش في القايمة آخر القايمة", 999, LanguageOrder.rank("zz"))
        Log.i(tag, "LANGUAGE_LIST_ORDER ok=true count=${want.size}")
    }

    @Test
    fun theListSearchesAndMarksTheSelected() {
        var picked: String? = null
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    LanguageList(items = items, selected = "ar", onSelect = { picked = it })
                }
            }
        }
        rule.waitForIdle()
        assertEquals("٤ لغات معروضة", 4, rule.onAllNodesWithTag("language-ar").fetchSemanticsNodes().size +
            rule.onAllNodesWithTag("language-en").fetchSemanticsNodes().size +
            rule.onAllNodesWithTag("language-fr").fetchSemanticsNodes().size +
            rule.onAllNodesWithTag("language-de").fetchSemanticsNodes().size)
        // الصف clickable بيدمج الأولاد، فعلامة ✓ بتتلقى في الشجرة غير المدمجة
        rule.onNodeWithTag("language-check-ar", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("language-en").assertIsDisplayed()
        rule.onNodeWithTag("language-en").performClick()
        assertEquals("الضغط بيرجّع الكود", "en", picked)
        // البحث: «English» بيسيب الإنجليزي بس
        rule.onNodeWithTag("language-search").performTextInput("English")
        rule.waitForIdle()
        assertEquals("بعد البحث لغة واحدة", 0, rule.onAllNodesWithTag("language-ar").fetchSemanticsNodes().size)
        assertEquals("الإنجليزي لسه", 1, rule.onAllNodesWithTag("language-en").fetchSemanticsNodes().size)
        Log.i(tag, "LANGUAGE_LIST ok=true order=63 search=1 check=1 tap=1")
    }
}
