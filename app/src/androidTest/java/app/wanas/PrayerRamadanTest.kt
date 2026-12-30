package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.ui.PrayerScreen
import app.wanas.ui.RamadanScreen
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * إعادة قياس بنود الأذكار الباقية بسلوك:
 *  • بند ٢٧٤ مواقيت الصلاة: وقت الفجر المعروض بيتغيّر لما تغيّر المدينة (حساب حقيقي مش نص ثابت).
 *  • بند ٢٧٥ شاشة رمضان: أزرارها بتفتح أذكار رمضان وحديث رمضان فعلًا (كول باك حقيقي).
 */
@RunWith(AndroidJUnit4::class)
class PrayerRamadanTest {

    private val tag = "WanasPrayer"
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun shown(text: String) = rule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().size

    /**
     * النص اللي جوه العنصر اللي عليه الوصف — العنصر نفسه Row مافيهوش Text،
     * فالوقت جوّه أطفاله. (المسار القديم كان بيقرا الـRow بس ويرجّع فاضي.)
     */
    private fun textOf(desc: String): String {
        val nodes = rule.onAllNodes(hasContentDescription(desc, substring = true), useUnmergedTree = true)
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

    @Test
    fun prayerTimesFollowTheSelectedCity() {
        rule.setContent { WanasTheme { WanasDirection { PrayerScreen(onBack = {}) } } }
        rule.waitForIdle()
        Thread.sleep(600)

        val screen = rule.onAllNodes(hasContentDescription("شاشة مواقيت الصلاة")).fetchSemanticsNodes().size
        val fajrA = textOf("وقت الفجر")
        Log.i(tag, "PRAYER screen=$screen fajr_first=${fajrA.take(30)}")
        assertTrue("شاشة المواقيت لازم تفتح", screen >= 1)
        assertTrue("وقت الفجر لازم يظهر برقم فعلي (كان '$fajrA')", fajrA.any { it.isDigit() })

        // نغيّر المدينة (تالت مدينة) ونتأكد إن الوقت المعروض اتغيّر
        val cities = rule.onAllNodes(hasContentDescription("مدينة ", substring = true)).fetchSemanticsNodes()
        Log.i(tag, "PRAYER cities=${cities.size}")
        assertTrue("لازم يكون فيه مدن للاختيار (كان ${cities.size})", cities.size >= 2)
        rule.onAllNodes(hasContentDescription("مدينة ", substring = true))[cities.size - 1].performClick()
        rule.waitForIdle()
        Thread.sleep(600)
        rule.waitForIdle()
        val fajrB = textOf("وقت الفجر")
        Log.i(tag, "PRAYER fajr_after_city=${fajrB.take(30)}")
        assertTrue("الوقت لازم يتغيّر مع المدينة (قبل '$fajrA' بعد '$fajrB')", fajrB != fajrA)
        Log.i(tag, "PRAYER ok=true first=${fajrA.take(20)} second=${fajrB.take(20)}")
    }

    @Test
    fun ramadanButtonsOpenTheirScreens() {
        val opened = mutableListOf<String>()
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    RamadanScreen(
                        onBack = { opened.add("back") },
                        onOpenAdhkar = { opened.add("adhkar") },
                        onOpenHadith = { opened.add("hadith") },
                    )
                }
            }
        }
        rule.waitForIdle()
        Thread.sleep(600)
        val screen = rule.onAllNodes(hasContentDescription("شاشة رمضان")).fetchSemanticsNodes().size
        Log.i(tag, "RAMADAN screen=$screen")
        assertTrue("شاشة رمضان لازم تفتح", screen >= 1)

        rule.onNode(hasContentDescription("أذكار رمضان")).performClick()
        rule.waitForIdle()
        rule.onNode(hasContentDescription("حديث رمضان")).performClick()
        rule.waitForIdle()
        Thread.sleep(300)
        Log.i(tag, "RAMADAN opened=${opened.joinToString(",")}")
        assertTrue("«أذكار رمضان» لازم يفتح شاشة الأذكار (كان ${opened.joinToString(",")})", opened.contains("adhkar"))
        assertTrue("«حديث رمضان» لازم يفتح شاشة الحديث (كان ${opened.joinToString(",")})", opened.contains("hadith"))
        Log.i(tag, "RAMADAN ok=true")
    }
}
