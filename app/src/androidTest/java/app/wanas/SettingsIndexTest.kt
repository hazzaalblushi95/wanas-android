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
    fun theIndexIsTheRnOneAndMostOfItOpensRealScreens() {
        val rn = rn()
        val sections = rn.getJSONArray("sections")
        assertEquals("عدد الأقسام زي RN", rn.getInt("sectionCount"), SettingsIndex.sections.size)
        var entries = 0
        var working = 0
        val dead = mutableListOf<String>()
        for (i in 0 until sections.length()) {
            val s = sections.getJSONObject(i)
            val mine = SettingsIndex.sections[i]
            assertEquals("عنوان القسم $i", s.getString("title"), mine.title)
            val list = s.getJSONArray("entries")
            assertEquals("عدد مداخل القسم $i", list.length(), mine.entries.size)
            for (j in 0 until list.length()) {
                val e = list.getJSONObject(j)
                val m = mine.entries[j]
                assertEquals("عنوان $i/$j", e.getString("label"), m.label)
                assertEquals("أيقونة $i/$j", e.getString("icon"), m.icon)
                assertEquals("راوت $i/$j", if (e.isNull("route")) null else e.getString("route"), m.route)
                assertEquals("شرح $i/$j", if (e.isNull("sub")) null else e.getString("sub"), m.sub)
                assertEquals("نوع $i/$j", e.getString("kind"), m.kind)
                assertEquals("متغيّر $i/$j", e.getBoolean("dynamic"), m.dynamic)
                entries++
                if (SettingsRoutes.works(m.route, m.label)) working++ else dead.add(m.label)
            }
        }
        assertEquals("عدد المداخل زي RN", rn.getInt("entryCount"), entries)
        Log.i(tag, "SETTINGS_INDEX sections=${sections.length()} entries=$entries working=$working dead=$dead")
        assertTrue("الفهرس مش فاضي", entries >= 40)
        assertEquals("كل مداخل RN بتفتح حاجة حقيقية ($working/$entries) dead=$dead", entries, working)
        Log.i(tag, "SETTINGS_INDEX ok=true sections=${sections.length()} entries=$entries working=$working")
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

        // كل مدخل من الفهرس لازم يكون على الشاشة بنفس نصه
        var shown = 0
        SettingsIndex.sections.forEach { section ->
            section.entries.forEach { e ->
                val n = rule.onAllNodes(hasContentDescription("مدخل " + e.label)).fetchSemanticsNodes().size
                if (n >= 1) shown++
            }
        }
        Log.i(tag, "SETTINGS_UI shown=$shown")
        assertEquals("كل مداخل RN مرسومة على الشاشة", 48, shown)

        // ضغطة على «كلمات مكتومة» لازم تودّي لراوت الشاشة
        rule.onAllNodes(hasContentDescription("مدخل كلمات مكتومة"))[0].performScrollTo().performClick()
        rule.waitForIdle()
        Log.i(tag, "SETTINGS_UI opened=${opened.firstOrNull()}")
        assertEquals("المدخل بيفتح شاشته", "/muted-words", opened.firstOrNull())

        // «مجالس» في RN راوت تاب — عندنا بيبدّل التاب (٢ = المجالس)
        rule.onAllNodes(hasContentDescription("مدخل مجالس"))[0].performScrollTo().performClick()
        rule.waitForIdle()
        Log.i(tag, "SETTINGS_UI tab=${tabs.firstOrNull()}")
        assertEquals("«مجالس» بتبدّل على تاب المجالس", 2, tabs.firstOrNull())
        Log.i(tag, "SETTINGS_UI ok=true rows=$shown open=1 tab=1")
    }
}
