package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.ui.AsmaScreen
import app.wanas.ui.HadithScreen
import app.wanas.ui.QuranDuasScreen
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * إعادة قياس بند ٢٧١ (الحديث الشريف) وبند ٢٧٢ (أسماء الله الحسنى + أدعية القرآن)
 * بسلوك حقيقي على بيانات الـassets نفسها، مش على وجود الكلاس:
 *  • الحديث: الأبواب بتتحمّل من hadith.json، وآخر باب في الملف لازم يكون موجود في الشاشة
 *    بعد السكرول، والضغط على باب بيفتح أحاديثه بنص عربي غير فاضي.
 *  • الأسماء: asma.json فيه ٩٩ اسم، والاسم رقم ٩٩ لازم يظهر بعد السكرول، والضغط على اسم بيعرضه.
 *  • أدعية القرآن: quran_duas.json فيه ٤٦ دعاء، وآخر دعاء (بمرجعه) لازم يظهر بعد السكرول.
 *
 * الأعداد المتوقعة بتتقرا من الملف نفسه في التست، مش أرقام مكتوبة بالإيد — فلو الأصل اتغيّر التست بيقول.
 */
@RunWith(AndroidJUnit4::class)
class HadithAsmaTest {

    private val tag = "WanasHadithAsma"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun ctx() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun asset(name: String): JSONObject? = try {
        ctx().assets.open(name).bufferedReader().use { JSONObject(it.readText()) }
    } catch (e: Exception) {
        Log.e(tag, "asset $name failed ${e.javaClass.simpleName}: ${e.message}")
        null
    }

    private fun count(desc: String) =
        rule.onAllNodes(hasContentDescription(desc, substring = true)).fetchSemanticsNodes().size

    /** النص اللي جوه العنصر اللي عليه الوصف — النص جوّه أطفال العنصر مش عليه. */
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

    private fun scrollTo(index: Int) {
        rule.onAllNodes(hasScrollAction())[0].performScrollToIndex(index)
        rule.waitForIdle()
    }

    @Test
    fun hadithBooksOpenAndShowTheirText() {
        val json = asset("hadith.json")
        assertTrue("hadith.json لازم يتقرا", json != null)
        val j = json!!
        val booksArr = j.optJSONArray("books") ?: org.json.JSONArray()
        val topical = j.optJSONArray("items")
        val expectedBooks = booksArr.length() + if (topical != null && topical.length() > 0) 1 else 0
        val lastTitle = if (topical != null && topical.length() > 0) "أحاديث في أبواب مختارة"
        else if (booksArr.length() > 0) booksArr.getJSONObject(booksArr.length() - 1).optString("title") else ""
        Log.i(tag, "HADITH_DATA books=$expectedBooks topical=${topical?.length() ?: 0} last='$lastTitle'")
        assertTrue("hadith.json لازم يكون فيه أبواب", expectedBooks >= 5)

        rule.setContent { WanasTheme { WanasDirection { HadithScreen(onBack = {}) } } }
        rule.waitForIdle()
        val screen = count("شاشة الحديث")
        val visible = waitFor("باب حديث ")
        Log.i(tag, "HADITH screen=$screen visible=$visible")
        assertTrue("شاشة الحديث لازم تفتح", screen >= 1)
        assertTrue("لازم تظهر أبواب (كان $visible)", visible >= 3)

        // آخر باب في الملف لازم يكون موجود في الشاشة — يعني القائمة بتحمّل كل الأبواب مش جزء منها
        scrollTo(expectedBooks - 1)
        val lastShown = count("باب حديث " + lastTitle)
        Log.i(tag, "HADITH last_book='$lastTitle' shown=$lastShown")
        assertTrue("آخر باب ('$lastTitle') لازم يظهر بعد السكرول (كان $lastShown)", lastShown >= 1)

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
        Log.i(tag, "HADITH ok=true books=$expectedBooks items=$items")
    }

    @Test
    fun asmaNamesShowAndPick() {
        val json = asset("asma.json")
        assertTrue("asma.json لازم يتقرا", json != null)
        val expected = json!!.optJSONArray("items")?.length() ?: 0
        Log.i(tag, "ASMA_DATA names=$expected")
        assertTrue("asma.json لازم يكون فيه ٩٩ اسم (كان $expected)", expected >= 90)

        rule.setContent { WanasTheme { WanasDirection { AsmaScreen(onBack = {}) } } }
        rule.waitForIdle()
        val screen = count("شاشة أسماء الله الحسنى")
        val visible = waitFor("اسم ")
        Log.i(tag, "ASMA screen=$screen visible=$visible")
        assertTrue("شاشة الأسماء لازم تفتح", screen >= 1)
        assertTrue("لازم تظهر أسماء (كان $visible)", visible >= 3)

        // آخر اسم في الملف لازم يوصل له بالسكرول
        scrollTo(expected - 1)
        val lastShown = count("اسم " + expected)
        Log.i(tag, "ASMA last_index=$expected shown=$lastShown")
        assertTrue("الاسم رقم $expected لازم يظهر بعد السكرول (كان $lastShown)", lastShown >= 1)

        rule.onAllNodes(hasContentDescription("اسم ", substring = true))[0].performClick()
        rule.waitForIdle()
        val picked = waitFor("الاسم المختار", 10_000)
        val pickedText = textOf("الاسم المختار")
        Log.i(tag, "ASMA picked_box=$picked text_len=${pickedText.length} text='${pickedText.take(24)}'")
        assertTrue("الضغط على اسم لازم يعرض الاسم المختار", picked >= 1)
        assertTrue("الاسم المختار لازم يكون فيه نص (كان '$pickedText')", pickedText.length >= 2)
        Log.i(tag, "ASMA ok=true names=$expected")
    }

    @Test
    fun quranDuasShowTheirText() {
        val json = asset("quran_duas.json")
        assertTrue("quran_duas.json لازم يتقرا", json != null)
        val arr = json!!.optJSONArray("items") ?: org.json.JSONArray()
        val expected = arr.length()
        val lastRef = if (expected > 0) arr.getJSONObject(expected - 1).optString("ref") else ""
        Log.i(tag, "QURAN_DUAS_DATA duas=$expected last_ref='$lastRef'")
        assertTrue("quran_duas.json لازم يكون فيه أدعية (كان $expected)", expected >= 40)

        rule.setContent { WanasTheme { WanasDirection { QuranDuasScreen(onBack = {}) } } }
        rule.waitForIdle()
        val screen = count("شاشة أدعية القرآن")
        val visible = waitFor("دعاء ")
        val first = textOf("دعاء ")
        Log.i(tag, "QURAN_DUAS screen=$screen visible=$visible first_len=${first.length}")
        assertTrue("شاشة الأدعية لازم تفتح", screen >= 1)
        assertTrue("لازم تظهر أدعية (كان $visible)", visible >= 1)
        assertTrue("نص الدعاء مش فاضي (كان '${first.take(20)}')", first.length > 20)
        assertTrue("الدعاء لازم يكون فيه حروف عربية", first.any { it in 'ء'..'ي' })

        scrollTo(expected - 1)
        val lastShown = count("دعاء " + lastRef)
        Log.i(tag, "QURAN_DUAS last_ref='$lastRef' shown=$lastShown")
        assertTrue("آخر دعاء ('$lastRef') لازم يظهر بعد السكرول (كان $lastShown)", lastShown >= 1)
        Log.i(tag, "QURAN_DUAS ok=true duas=$expected")
    }
}
