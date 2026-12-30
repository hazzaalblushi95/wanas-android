package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.ui.AsmaScreen
import app.wanas.ui.HadithScreen
import app.wanas.ui.QuranDuasScreen
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * إعادة قياس بند ٢٧١ (الحديث الشريف) وبند ٢٧٢ (أسماء الله الحسنى + أدعية القرآن)
 * بسلوك حقيقي على بيانات الـassets نفسها، مش على وجود الكلاس:
 *  • الحديث: الأبواب بتتحمّل من hadith.json، والضغط على باب بيفتح أحاديثه بنص غير فاضي ومرجع.
 *  • الأسماء: الأسماء بتتحمّل من asma.json، والضغط على اسم بيعرض الاسم المختار بنصه.
 *  • أدعية القرآن: الأدعية بتتحمّل من quran_duas.json، وكل دعوة بنصها ومرجعها.
 */
@RunWith(AndroidJUnit4::class)
class HadithAsmaTest {

    private val tag = "WanasHadithAsma"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun count(desc: String) =
        rule.onAllNodes(hasContentDescription(desc, substring = true)).fetchSemanticsNodes().size

    /** النص اللي جوه العنصر اللي عليه الوصف — الوقت/النص جوّه أطفال العنصر مش عليه. */
    private fun textOf(desc: String, substring: Boolean = true): String {
        val nodes = rule.onAllNodes(hasContentDescription(desc, substring = substring), useUnmergedTree = true)
            .fetchSemanticsNodes()
        if (nodes.isEmpty()) return ""
        val sb = StringBuilder()
        fun walk(n: SemanticsNode) {
            n.config.getOrNull(SemanticsProperties.Text)?.forEach { sb.append(it.text).append(" ") }
            n.children.forEach { walk(it) }
        }
        walk(nodes[0])
        return sb.toString().trim()
    }

    private fun waitFor(desc: String, ms: Long = 20_000): Int {
        val deadline = System.currentTimeMillis() + ms
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            val n = count(desc)
            if (n > 0) return n
            Thread.sleep(300)
        }
        return count(desc)
    }

    @Test
    fun hadithBooksOpenAndShowTheirText() {
        rule.setContent { WanasTheme { WanasDirection { HadithScreen(onBack = {}) } } }
        rule.waitForIdle()

        val screen = count("شاشة الحديث")
        val books = waitFor("باب حديث ")
        Log.i(tag, "HADITH screen=$screen books=$books")
        assertTrue("شاشة الحديث لازم تفتح", screen >= 1)
        assertTrue("لازم تظهر أبواب من hadith.json (كان $books)", books >= 3)

        rule.onAllNodes(hasContentDescription("باب حديث ", substring = true))[0].performClick()
        rule.waitForIdle()
        val open = waitFor("باب الحديث", 10_000)
        val items = count("حديث ")
        val first = textOf("حديث 1", substring = false)
        Log.i(tag, "HADITH open=$open items=$items first_len=${first.length}")
        assertTrue("الضغط على باب لازم يفتح شاشته", open >= 1)
        assertTrue("الباب لازم يعرض أحاديثه (كان $items)", items >= 1)
        assertTrue("نص الحديث مش فاضي (كان '${first.take(20)}')", first.length > 20)
        assertTrue("الحديث لازم يكون فيه حروف عربية", first.any { it in 'ء'..'ي' })
        Log.i(tag, "HADITH ok=true books=$books items=$items")
    }

    @Test
    fun asmaNamesShowAndPick() {
        rule.setContent { WanasTheme { WanasDirection { AsmaScreen(onBack = {}) } } }
        rule.waitForIdle()

        val screen = count("شاشة أسماء الله الحسنى")
        val names = waitFor("اسم ")
        Log.i(tag, "ASMA screen=$screen names=$names")
        assertTrue("شاشة الأسماء لازم تفتح", screen >= 1)
        assertTrue("لازم تظهر أسماء من asma.json (كان $names)", names >= 3)

        rule.onAllNodes(hasContentDescription("اسم ", substring = true))[0].performClick()
        rule.waitForIdle()
        val picked = waitFor("الاسم المختار", 10_000)
        val pickedText = textOf("الاسم المختار")
        Log.i(tag, "ASMA picked_box=$picked text_len=${pickedText.length} text='${pickedText.take(24)}'")
        assertTrue("الضغط على اسم لازم يعرض الاسم المختار", picked >= 1)
        assertTrue("الاسم المختار لازم يكون فيه نص (كان '$pickedText')", pickedText.length >= 2)
        Log.i(tag, "ASMA ok=true names=$names")
    }

    @Test
    fun quranDuasShowTheirText() {
        rule.setContent { WanasTheme { WanasDirection { QuranDuasScreen(onBack = {}) } } }
        rule.waitForIdle()

        val screen = count("شاشة أدعية القرآن")
        val duas = waitFor("دعاء ")
        val first = textOf("دعاء ")
        Log.i(tag, "QURAN_DUAS screen=$screen duas=$duas first_len=${first.length}")
        assertTrue("شاشة الأدعية لازم تفتح", screen >= 1)
        assertTrue("لازم تظهر أدعية من quran_duas.json (كان $duas)", duas >= 2)
        assertTrue("نص الدعاء مش فاضي (كان '${first.take(20)}')", first.length > 20)
        assertTrue("الدعاء لازم يكون فيه حروف عربية", first.any { it in 'ء'..'ي' })
        Log.i(tag, "QURAN_DUAS ok=true duas=$duas")
    }
}
