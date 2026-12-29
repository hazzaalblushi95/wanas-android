package app.wanas

import android.util.Log
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ١٣٥: تاب المجالس.
 *
 * الصف في القائمة كان بيتعرض من غير أي ضغطة (كود ميت)، فالمستخدم ماكانش يقدر يدخل
 * مجلس من التاب. الفحص بيقيس النتيجة: بيوصل للتاب، بيستنى المجالس الحقيقية من
 * السيرفر، بيضغط أول صف، وبيتأكد إن شاشة المجلس ظهرت.
 */
@RunWith(AndroidJUnit4::class)
class MajlisTabTest {

    private val tag = "WanasMajlisTab"
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun waitFor(ms: Long, check: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + ms
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            if (check()) return true
            Thread.sleep(500)
        }
        return false
    }

    @Test
    fun aCouncilInTheListOpensItsScreen() {
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        // إعادة الإنشاء لازم تكون على الـmain thread، وإلا الشاشة بتفضل فاضية
        rule.activityRule.scenario.onActivity { it.recreate() }
        rule.waitForIdle()
        Thread.sleep(3000)
        rule.passRulesGateIfShown()

        assertTrue(
            "لازم نوصل للتاب بار",
            waitFor(40_000) {
                rule.onAllNodes(hasText("المجالس", substring = true)).fetchSemanticsNodes().isNotEmpty()
            },
        )
        rule.onAllNodes(hasText("المجالس", substring = true))[0].performClick()

        val listShown = waitFor(30_000) {
            rule.onAllNodes(hasContentDescription("قائمة المجالس")).fetchSemanticsNodes().isNotEmpty()
        }
        val rows = rule.onAllNodes(hasContentDescription("افتح مجلس", substring = true))
            .fetchSemanticsNodes().size
        Log.i(tag, "MAJLIS_LIST ok=$listShown rows=$rows")
        assertTrue("قائمة المجالس لازم تظهر بمحتوى حقيقي", listShown && rows > 0)

        rule.onAllNodes(hasContentDescription("افتح مجلس", substring = true))[0].performClick()
        val opened = waitFor(20_000) {
            rule.onAllNodes(hasContentDescription("شاشة اختيار مجلس")).fetchSemanticsNodes().isNotEmpty() ||
                rule.onAllNodes(hasContentDescription("غرفة المجلس")).fetchSemanticsNodes().isNotEmpty()
        }
        Log.i(tag, "MAJLIS_OPEN ok=$opened rows=$rows")
        assertTrue("الضغط على صف مجلس لازم يفتح شاشته", opened)
        Log.i(tag, "MAJLIS_TAB ok=true rows=$rows opened=1")
    }
}
