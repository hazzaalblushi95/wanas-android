package app.wanas

import android.util.Log
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٧: أقل مساحة لمس 44dp.
 *
 * بيمشي على كل عنصر قابل للضغط في الموجز وبيقيس أبعاده بالـdp من شجرة السيمانتكس،
 * وبيطبع كل اللي أقل من ٤٤×٤٤ بمقاسه ووصفه عشان يتصلح بالاسم مش بالتخمين.
 */
@RunWith(AndroidJUnit4::class)
class TouchTargetTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val tag = "WanasTouch"

    private fun arg(key: String): String =
        InstrumentationRegistry.getArguments().getString(key) ?: ""

    private fun signInIfNeeded() {
        val email = arg("QA_EMAIL")
        val password = arg("QA_PASSWORD")
        if (email.isBlank() || password.isBlank()) {
            Log.i(tag, "TOUCH_SKIP no credentials")
            return
        }
        rule.waitForIdle()
        val home = runCatching {
            rule.waitUntil(5_000) {
                runCatching {
                    rule.onNodeWithContentDescription("اكتب بوست").assertIsDisplayed(); true
                }.getOrDefault(false)
            }
            true
        }.getOrDefault(false)
        if (home) return
        rule.onNodeWithContentDescription("البريد الإلكتروني").performClick()
        rule.onNodeWithContentDescription("البريد الإلكتروني").performTextInput(email)
        rule.onNodeWithContentDescription("كلمة المرور").performClick()
        rule.onNodeWithContentDescription("كلمة المرور").performTextInput(password)
        rule.onNodeWithText("دخول").performClick()
        // ١٨٠ ثانية مش ٩٠ (قرار main ٢/١): دخول التطبيق على المحاكي ساعات بياخد وقت تحت
        // الحمل على Supabase، والاختبار ده بيقيس مساحات اللمس مش سرعة الدخول.
        rule.waitUntil(180_000) {
            runCatching {
                rule.onNodeWithContentDescription("اكتب بوست").assertIsDisplayed(); true
            }.getOrDefault(false)
        }
    }

    @Test
    fun everyClickableInTheFeedIsAtLeast44dp() {
        signInIfNeeded()
        rule.passRulesGateIfShown()
        // لازم منشور حقيقي على الشاشة، وإلا بنقيس ترويسة وتبويبات بس ونفتكر إننا قيسنا الشريط
        runCatching {
            rule.waitUntil(60_000) {
                runCatching {
                    rule.onNodeWithContentDescription("زر التفاعل").assertIsDisplayed(); true
                }.getOrDefault(false)
            }
        }.onFailure { Log.i(tag, "TOUCH_NO_POST_IN_VIEW") }
        val density = InstrumentationRegistry.getInstrumentation()
            .targetContext.resources.displayMetrics.density

        var total = 0
        var small = 0
        for (node in rule.onAllNodes(hasClickAction()).fetchSemanticsNodes()) {
            total++
            val w = node.size.width / density
            val h = node.size.height / density
            if (w < 44f || h < 44f) {
                small++
                val desc = node.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString("|") ?: ""
                val txt = node.config.getOrNull(SemanticsProperties.Text)?.joinToString("|") ?: ""
                Log.i(tag, "SMALL_TARGET w=${"%.1f".format(w)} h=${"%.1f".format(h)} desc=$desc text=$txt")
            }
        }
        Log.i(tag, "TOUCH_TARGETS total=$total small=$small")
        assertEquals("كل عنصر قابل للضغط لازم ٤٤dp على الأقل", 0, small)
        Log.i(tag, "TOUCH_44 ok=true")
    }
}
