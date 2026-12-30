package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.ui.AdhkarScreen
import app.wanas.ui.TasbihScreen
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * إعادة قياس بنود الأذكار بسلوك من كوتلن (مش صورة شاشة ومش وجود كلاس):
 *  • بند ٢٧٣ السبحة: العدّاد بيزيد بالضغط، بيصفّر، وكل ما يوصل الهدف بتتحسب دورة.
 *  • بند ٢٧٠ الأذكار: الشاشة بتعرض فصول `assets/adhkar.json` الحقيقية، وفتح فصل بيعرض نصّه.
 */
@RunWith(AndroidJUnit4::class)
class AdhkarBatchTest {

    private val tag = "WanasAdhkar"
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun shown(text: String) = rule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().size

    @Test
    fun theTasbihCountsResetsAndCompletesARound() {
        val prefs = ctx.getSharedPreferences("wanas_tasbih", android.content.Context.MODE_PRIVATE)
        val before = prefs.getInt("count", 0)
        val beforeRounds = prefs.getInt("rounds", 0)
        Log.i(tag, "TASBIH_START count=$before rounds=$beforeRounds")

        rule.setContent { WanasTheme { WanasDirection { TasbihScreen(onBack = {}) } } }
        rule.waitForIdle()

        // تصفير الأول عشان الفحص مايعتمدش على حالة الجهاز
        rule.onNode(hasText("تصفير")).performClick()
        rule.waitForIdle()
        Thread.sleep(300)
        val zero = shown("0 / ")
        Log.i(tag, "TASBIH_RESET zero=$zero")
        assertTrue("التصفير لازم يرجّع العدّاد صفر", zero >= 1)

        repeat(3) {
            rule.onNode(hasContentDescription("عدّ")).performClick()
            rule.waitForIdle()
        }
        val three = shown("3 / ")
        val storedThree = prefs.getInt("count", -1)
        Log.i(tag, "TASBIH_TAPS three=$three stored=$storedThree")
        assertTrue("٣ ضغطات لازم يبقوا ٣ (كان $three)", three >= 1)
        assertTrue("العدّاد لازم يتخزّن على الجهاز (كان $storedThree)", storedThree == 3)

        // نوصل للهدف (٣٣) ونتأكد إن الدورة اتحسبت والعدّاد رجع صفر
        repeat(30) {
            rule.onNode(hasContentDescription("عدّ")).performClick()
            rule.waitForIdle()
        }
        Thread.sleep(300)
        val roundsAfter = prefs.getInt("rounds", -1)
        val countAfter = prefs.getInt("count", -1)
        Log.i(tag, "TASBIH_ROUND rounds=$roundsAfter count=$countAfter before_rounds=$beforeRounds")
        assertTrue("لازم دورة تتزاد عند الوصول للهدف (كانت $beforeRounds صارت $roundsAfter)", roundsAfter == beforeRounds + 1)
        assertTrue("العدّاد لازم يرجع صفر بعد الدورة (كان $countAfter)", countAfter == 0)

        // نسيب الجهاز زي ما كان
        rule.onNode(hasText("تصفير")).performClick()
        rule.waitForIdle()
        prefs.edit().putInt("count", before).putInt("rounds", beforeRounds).apply()
        Log.i(tag, "TASBIH_CLEAN count=${prefs.getInt("count", -1)} rounds=${prefs.getInt("rounds", -1)}")
        Log.i(tag, "TASBIH ok=true")
    }

    @Test
    fun theAdhkarScreenShowsRealChaptersAndOpensOne() {
        val raw = ctx.assets.open("adhkar.json").bufferedReader().use { it.readText() }
        val chapters = JSONObject(raw).getJSONArray("chapters")
        assertTrue("ملف الأذكار لازم يكون فيه فصول (كان ${chapters.length()})", chapters.length() >= 1)
        val first = chapters.getJSONObject(0)
        val title = first.getString("title")
        val items = first.optJSONArray("items")
        val firstItemText = items?.optJSONObject(0)?.optString("text").orEmpty()
        Log.i(tag, "ADHKAR_DATA chapters=${chapters.length()} first_title=${title.take(40)} items=${items?.length() ?: 0}")
        assertTrue("الفصل الأول لازم يكون فيه نص", firstItemText.isNotEmpty())

        rule.setContent { WanasTheme { WanasDirection { AdhkarScreen(onBack = {}) } } }
        val deadline = System.currentTimeMillis() + 30_000
        var titleShown = 0
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            titleShown = shown(title)
            if (titleShown >= 1) break
            Thread.sleep(400)
        }
        Log.i(tag, "ADHKAR_LIST first_title_shown=$titleShown")
        assertTrue("عنوان أول فصل من الملف لازم يظهر في الشاشة (كان $titleShown)", titleShown >= 1)

        rule.onAllNodes(hasText(title))[0].performClick()
        rule.waitForIdle()
        Thread.sleep(700)
        rule.waitForIdle()
        val snippet = firstItemText.take(30)
        val bodyShown = shown(snippet)
        Log.i(tag, "ADHKAR_CHAPTER body_shown=$bodyShown snippet=${snippet.take(20)}")
        assertTrue("فتح الفصل لازم يعرض نص الذكر (كان $bodyShown)", bodyShown >= 1)
        Log.i(tag, "ADHKAR ok=true")
    }
}
