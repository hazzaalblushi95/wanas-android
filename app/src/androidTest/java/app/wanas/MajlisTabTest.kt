package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient
import app.wanas.ui.MajlisTab
import app.wanas.ui.Nav
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ١٣٥: تاب المجالس.
 *
 * الصف كان بيتعرض من غير أي ضغطة (كود ميت)، فالمستخدم ماكانش يقدر يدخل مجلس من التاب.
 * الفحص بيرسم التاب على العميل الحقيقي، بيستنى المجالس من السيرفر، بيضغط أول صف،
 * وبيتأكد إن التنقّل طلع على مسار المجلس الصح — مش إن الكلاس موجود.
 */
@RunWith(AndroidJUnit4::class)
class MajlisTabTest {

    private val tag = "WanasMajlisTab"
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @After
    fun clearNav() {
        Nav.open = null
    }

    @Test
    fun aCouncilInTheListOpensItsScreen() {
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }

        var opened: String? = null
        Nav.open = { opened = it }

        rule.setContent {
            WanasTheme {
                WanasDirection { MajlisTab(client = client) }
            }
        }

        var rows = 0
        val deadline = System.currentTimeMillis() + 40_000
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            rows = rule.onAllNodes(hasContentDescription("افتح مجلس", substring = true))
                .fetchSemanticsNodes().size
            if (rows > 0) break
            Thread.sleep(500)
        }
        Log.i(tag, "MAJLIS_LIST ok=${rows > 0} rows=$rows")
        assertTrue("قائمة المجالس لازم تعرض مجالس حقيقية من السيرفر", rows > 0)

        rule.onAllNodes(hasContentDescription("افتح مجلس", substring = true))[0].performClick()
        rule.waitForIdle()
        Thread.sleep(800)
        rule.waitForIdle()

        val route = opened
        Log.i(tag, "MAJLIS_OPEN route=$route rows=$rows")
        assertTrue("الضغط على صف مجلس لازم ينقّل لمسار المجلس", route != null)
        assertTrue("المسار لازم يكون /council/<id>", route!!.startsWith("/council/") && route.length > "/council/".length)
        Log.i(tag, "MAJLIS_TAB ok=true rows=$rows route=1")
    }
}
