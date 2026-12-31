package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SettingsIndex
import app.wanas.data.SupabaseClient
import app.wanas.ui.Nav
import app.wanas.ui.SettingsRoutes
import app.wanas.ui.SettingsScreen
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٧٧ (شاشة الإعدادات): الفهرس كامل زي `rn/app/guide.tsx`.
 *
 * الفيكستشر `settings_index_rn.json` مولّد من ملف RN بـ`scripts/gen_settings_index.py`،
 * والكود نفسه (`data/SettingsIndex.kt`) مولّد من نفس السكريبت — فالاختبار بيثبت إنهم متطابقين
 * وبيعدّ المداخل اللي بتودّي لشاشة حقيقية مش لمكان فاضي.
 */
@RunWith(AndroidJUnit4::class)
class SettingsIndexTest {

    private val tag = "WanasSettings"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @After
    fun clearNav() {
        Nav.open = null
        Nav.tab = null
    }

    private fun rn(): JSONObject =
        JSONObject(
            InstrumentationRegistry.getInstrumentation().context.assets
                .open("settings_index_rn.json").bufferedReader().use { it.readText() },
        )

    @Test
    fun theIndexIsTheRnOneAndEveryEntryOpensSomethingReal() {
        val rn = rn()
        val list = rn.getJSONArray("entries")
        assertEquals("عدد مداخل RN", rn.getInt("entryCount"), SettingsIndex.entries.size)
        assertEquals("٢١ مدخل زي RN", 21, SettingsIndex.entries.size)
        var working = 0
        val dead = mutableListOf<String>()
        for (i in 0 until list.length()) {
            val e = list.getJSONObject(i)
            val m = SettingsIndex.entries[i]
            assertEquals("عنوان $i", e.getString("title"), m.title)
            assertEquals("شرح $i", e.getString("sub"), m.sub)
            assertEquals("أيقونة $i", e.getString("icon"), m.icon)
            assertEquals("مسار $i", e.getString("route"), m.route)
            assertEquals("كلمات بحث $i", e.getString("keys"), m.keys)
            if (SettingsRoutes.works(m.route, m.title)) working++ else dead.add(m.title)
        }
        assertEquals("كل مداخل RN بتفتح شاشة/تاب حقيقي ($working/${list.length()}) dead=$dead", list.length(), working)
        Log.i(tag, "SETTINGS_INDEX ok=true entries=${list.length()} working=$working")
    }

    /** البحث: نفس تطبيع RN — «حظر» يلاقي المحظورين، و«privacy» يلاقي الخصوصية والقفل. */
    @Test
    fun theSearchFindsByArabicAndEnglishKeys() {
        val blocked = SettingsIndex.search("حظر").map { it.title }
        val privacy = SettingsIndex.search("privacy").map { it.title }
        val none = SettingsIndex.search("xyzzy")
        Log.i(tag, "SETTINGS_SEARCH ar=$blocked en=$privacy none=${none.size}")
        assertTrue("«حظر» بيلاقي المحظورين", blocked.contains("المحظورين"))
        assertTrue("«privacy» بيلاقي الخصوصية والقفل", privacy.contains("الخصوصية والقفل"))
        assertTrue("كلمة مش موجودة = مفيش نتيجة", none.isEmpty())
        // التطبيع: «الخصوصيه» بالهاء بدل التاء المربوطة لازم تلاقيها كمان
        assertTrue("التطبيع بيلقط الهاء", SettingsIndex.search("الخصوصيه").isNotEmpty())
        Log.i(tag, "SETTINGS_SEARCH ok=true ar=1 en=1 norm=1")
    }

    @Test
    fun aRowInTheScreenOpensItsRoute() {
        val opened = mutableListOf<String>()
        val tabs = mutableListOf<Int>()
        Nav.open = { opened.add(it) }
        Nav.tab = { tabs.add(it) }
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val client = SupabaseClient(ctx)
        rule.setContent {
            WanasTheme { WanasDirection { SettingsScreen(client = client, onBack = {}) } }
        }
        rule.waitForIdle()

        var shown = 0
        SettingsIndex.entries.forEach { e ->
            if (rule.onAllNodes(hasContentDescription("مدخل " + e.title)).fetchSemanticsNodes().size >= 1) shown++
        }
        Log.i(tag, "SETTINGS_UI shown=$shown")
        assertEquals("كل ال٢١ مدخل مرسومين على الشاشة", 21, shown)

        rule.onAllNodes(hasContentDescription("مدخل كلمات مكتومة"))[0].performScrollTo().performClick()
        rule.waitForIdle()
        Log.i(tag, "SETTINGS_UI opened=${opened.firstOrNull()}")
        assertEquals("المدخل بيفتح شاشته", "/muted-words", opened.firstOrNull())

        // «المحظورين» في RN راوت تاب رسائل — عندنا بيبدّل التاب (٣ = الرسائل)
        rule.onAllNodes(hasContentDescription("مدخل المحظورين"))[0].performScrollTo().performClick()
        rule.waitForIdle()
        Log.i(tag, "SETTINGS_UI tab=${tabs.firstOrNull()}")
        assertEquals("«المحظورين» بتبدّل على تاب الرسائل", 3, tabs.firstOrNull())
        Log.i(tag, "SETTINGS_UI ok=true rows=$shown open=1 tab=1")
    }
}
