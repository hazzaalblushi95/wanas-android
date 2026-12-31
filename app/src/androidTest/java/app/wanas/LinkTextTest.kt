package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.ui.LinkTarget
import app.wanas.ui.Nav
import app.wanas.ui.SEE_MORE_GUESS_CHARS
import app.wanas.ui.SEE_MORE_LINES
import app.wanas.ui.SeeMoreText
import app.wanas.ui.URL_RE
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import app.wanas.ui.linkParts
import app.wanas.ui.openAnyLink
import app.wanas.ui.resolveLink
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٥٤ (link-text) + بند ٩٧ (see-more-text) — الفيكستشر `rn_link_text.json` مولّد من
 * `rn/components/link-text.tsx` و`rn/components/see-more-text.tsx` بـ`scripts/gen_link_fixtures.py`،
 * فالريجيكس وعدد السطور وحد «عرض المزيد» كلهم من RN مش مكتوبين بإيد.
 */
@RunWith(AndroidJUnit4::class)
class LinkTextTest {

    private val tag = "WanasLinkText"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @After
    fun clearNav() {
        Nav.open = null
    }

    private fun rn(): JSONObject = JSONObject(
        InstrumentationRegistry.getInstrumentation().context.assets
            .open("rn_link_text.json").bufferedReader().use { it.readText() },
    )

    @Test
    fun theRegexIsTheRnOne() {
        val rn = rn()
        assertEquals("نفس ريجيكس RN", rn.getString("url_regex_kotlin"), URL_RE.pattern)
        val samples = rn.getJSONArray("samples")
        var ok = 0
        for (i in 0 until samples.length()) {
            val s = samples.getJSONObject(i)
            val arr = s.getJSONArray("links")
            val want = (0 until arr.length()).map { arr.getString(it) }
            assertEquals("روابط العينة $i", want, linkParts(s.getString("text")))
            ok++
        }
        Log.i(tag, "LINK_TEXT ok=true regex=1 samples=$ok")
    }

    @Test
    fun linksOpenLikeRn() {
        val opened = mutableListOf<String>()
        Nav.open = { opened.add(it) }
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("wanas:// راوت داخلي", LinkTarget.Route("/post/abc"), resolveLink("wanas://post/abc"))
        assertEquals("www تتحوّل https", LinkTarget.External("https://www.wanas.app/x"), resolveLink("www.wanas.app/x"))
        assertEquals("رابط ويب ونس بـp", LinkTarget.Route("/user/x"), resolveLink("https://wanas.surge.sh/?p=/user/x"))
        assertEquals("أي رابط تاني برّه", LinkTarget.External("https://example.com/a"), resolveLink("https://example.com/a"))
        openAnyLink(ctx, "wanas://post/abc")
        assertEquals("الفتح الداخلي بيمر على Nav", listOf("/post/abc"), opened)
        Log.i(tag, "LINK_TEXT_OPEN ok=true wanas=1 www=1 web_p=1 external=1")
    }

    @Test
    fun seeMoreMatchesRn() {
        val rn = rn().getJSONObject("see_more")
        assertEquals("عدد السطور زي RN", rn.getInt("lines"), SEE_MORE_LINES)
        assertEquals("حد التقدير زي RN", rn.getInt("guess_chars"), SEE_MORE_GUESS_CHARS)
        val label = rn.getString("label")
        val long = "ونس في ونس على طول. ".repeat(20).trim()
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Column {
                        SeeMoreText(text = "نص قصير")
                        SeeMoreText(text = long)
                    }
                }
            }
        }
        rule.waitForIdle()
        val before = rule.onAllNodesWithContentDescription(label).fetchSemanticsNodes().size
        assertEquals("زرار واحد للنص الطويل بس", 1, before)
        rule.onNodeWithContentDescription(label).performClick()
        rule.waitForIdle()
        val after = rule.onAllNodesWithContentDescription(label).fetchSemanticsNodes().size
        assertEquals("بعد الضغط النص اتفتح والزرار اختفى", 0, after)
        Log.i(tag, "SEE_MORE ok=true lines=${SEE_MORE_LINES} guess=${SEE_MORE_GUESS_CHARS} more=1 expand=1")
    }
}
