package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient
import app.wanas.ui.FirstRunRulesGate
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٢٩ بوابة قواعد المجتمع أول دخول.
 *
 * الفحص بيقيس السلوك مش وجود الكلاس:
 *  • البوابة بتعرض بنود القواعد الخمسة بنصوصها.
 *  • زرار «أوافق على القواعد» موجود.
 *  • الضغط عليه بينفّذ القبول (نداء حقيقي على الحساب) وبعدها بينادي onAccepted — يعني البوابة بتفتح الطريق.
 *
 * ماركر: GATE_RULES items=5 button=1 accepted=1 ok=true
 */
@RunWith(AndroidJUnit4::class)
class GateRulesTest {

    private val tag = "WanasRulesTest"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    private val ruleTitles = listOf("احترام الناس", "الأمان", "الخصوصية", "حقوق الغير", "المحتوى العام")

    private fun shown(text: String) =
        rule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().size

    @Test
    fun theGateShowsTheRulesAndAcceptingOpensTheWay() {
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            assertTrue("دخول QA", c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }

        var accepted = 0
        rule.setContent {
            WanasTheme { WanasDirection { FirstRunRulesGate(client = c, onAccepted = { accepted++ }) } }
        }
        rule.waitForIdle()
        Thread.sleep(500)
        rule.waitForIdle()

        val found = ruleTitles.count { shown(it) >= 1 }
        val button = rule.onAllNodes(hasContentDescription("أوافق على القواعد", substring = true))
            .fetchSemanticsNodes().size
        Log.i(tag, "GATE_RULES items=$found button=$button")
        assertTrue("البوابة لازم تعرض بنود القواعد الخمسة (كان $found)", found == 5)
        assertTrue("زرار «أوافق على القواعد» لازم يكون موجود", button == 1)

        rule.onAllNodes(hasContentDescription("أوافق على القواعد", substring = true))[0].performClick()
        // القبول بيكتب على السيرفر، فبنستنى لحد ٢٠ ثانية
        val deadline = System.currentTimeMillis() + 20_000
        while (System.currentTimeMillis() < deadline && accepted == 0) {
            rule.waitForIdle()
            Thread.sleep(400)
        }
        Log.i(tag, "GATE_RULES accepted=$accepted")
        assertTrue("الضغط على «أوافق» لازم ينفّذ القبول ويستدعي onAccepted (كان $accepted)", accepted >= 1)
        Log.i(tag, "GATE_RULES items=$found button=$button accepted=$accepted ok=true")
    }
}
