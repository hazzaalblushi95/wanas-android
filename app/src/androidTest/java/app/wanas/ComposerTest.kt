package app.wanas

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * الكومپوزر من أوله لآخره على الجهاز: كتابة نص ← نشر ← ظهوره في الموجز.
 *
 * `adb shell input text` مش بيوصل لخانات Compose، فالطريق الوحيد إننا نكتب من جوه
 * عملية التطبيق. البوست اللي بيتكتب هنا بيتمسح مع باقي صفوف الاختبار.
 */
@RunWith(AndroidJUnit4::class)
class ComposerTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun arg(key: String): String =
        InstrumentationRegistry.getArguments().getString(key) ?: ""

    private fun waitFor(desc: String, timeout: Long = 60_000) {
        val node = rule.onNodeWithContentDescription(desc)
        rule.waitUntil(timeout) {
            runCatching { node.assertIsDisplayed(); true }.getOrDefault(false)
        }
    }

    private fun signInIfNeeded() {
        val email = arg("QA_EMAIL")
        val password = arg("QA_PASSWORD")
        if (email.isBlank() || password.isBlank()) {
            println("COMPOSER_SKIP no credentials")
            return
        }
        rule.waitForIdle()
        // لو الجلسة محفوظة، الموجز بيبان على طول
        val home = runCatching {
            rule.waitUntil(5_000) {
                runCatching { rule.onNodeWithContentDescription("اكتب بوست").assertIsDisplayed(); true }
                    .getOrDefault(false)
            }
            true
        }.getOrDefault(false)
        if (home) {
            println("COMPOSER_ALREADY_SIGNED_IN")
            return
        }
        val mail = rule.onNodeWithContentDescription("البريد الإلكتروني")
        mail.performClick()
        mail.performTextInput(email)
        val pass = rule.onNodeWithContentDescription("كلمة المرور")
        pass.performClick()
        pass.performTextInput(password)
        rule.onNodeWithText("دخول").performClick()
        // أول دخول: بوابة قواعد المجتمع بتقف قبل الموجز
        // البوابة ممكن تطلع متأخرة (جوب اللقطات بيصفّر الحساب في نفس الوقت)،
        // فبنعيد المحاولة: نمر من البوابة ونستنى الموجز قصير كل مرة
        repeat(4) {
            rule.passRulesGateIfShown()
            runCatching { rule.waitUntil(20_000) {
                runCatching { rule.onNodeWithContentDescription("اكتب بوست").assertIsDisplayed(); true }
                    .getOrDefault(false)
            } }
            if (runCatching { rule.onAllNodesWithContentDescription("اكتب بوست").fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false)) return@repeat
        }
        waitFor("اكتب بوست", 90_000)
        println("COMPOSER_SIGNED_IN")
    }

    @Test
    fun postFromTheComposerShowsUpInTheFeed() {
        signInIfNeeded()
        rule.passRulesGateIfShown()
        val text = "composer test " + System.currentTimeMillis()
        rule.onNodeWithContentDescription("اكتب بوست").performClick()
        waitFor("نص البوست", 30_000)
        val field = rule.onNodeWithContentDescription("نص البوست")
        field.performClick()
        field.performTextInput(text)
        rule.waitForIdle()
        println("COMPOSER_TYPED text=$text")
        rule.onNodeWithContentDescription("نشر البوست").performClick()
        rule.waitUntil(90_000) {
            rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
        println("COMPOSER_POSTED_VISIBLE text=$text")
    }
}
