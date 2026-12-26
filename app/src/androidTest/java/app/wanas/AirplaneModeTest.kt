package app.wanas

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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
 * طابور الرفع: بوست والنت مقطوع ← لازم يتحفظ في الطابور ← أول ما النت يرجع يترفع ويظهر.
 *
 * وضع الطيران بيتغيّر من جوه الاختبار بأمر شل، مش بإيد على الشاشة.
 */
@RunWith(AndroidJUnit4::class)
class AirplaneModeTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun arg(key: String): String =
        InstrumentationRegistry.getArguments().getString(key) ?: ""

    private fun shell(cmd: String) {
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand(cmd).close()
    }

    private fun waitForDesc(desc: String, timeout: Long = 60_000) {
        val node = rule.onNodeWithContentDescription(desc)
        rule.waitUntil(timeout) {
            runCatching { node.assertIsDisplayed(); true }.getOrDefault(false)
        }
    }

    private fun signInIfNeeded() {
        val email = arg("QA_EMAIL")
        val password = arg("QA_PASSWORD")
        rule.waitForIdle()
        val home = runCatching {
            rule.waitUntil(5_000) {
                runCatching {
                    rule.onNodeWithContentDescription("اكتب بوست").assertIsDisplayed(); true
                }.getOrDefault(false)
            }
            true
        }.getOrDefault(false)
        if (home) {
            println("AIRPLANE_ALREADY_SIGNED_IN")
            return
        }
        require(email.isNotBlank() && password.isNotBlank()) { "no credentials" }
        val mail = rule.onNodeWithContentDescription("البريد الإلكتروني")
        mail.performClick(); mail.performTextInput(email)
        val pass = rule.onNodeWithContentDescription("كلمة المرور")
        pass.performClick(); pass.performTextInput(password)
        rule.onNodeWithText("دخول").performClick()
        waitForDesc("اكتب بوست", 90_000)
        println("AIRPLANE_SIGNED_IN")
    }

    @Test
    fun postWhileOfflineIsQueuedAndThenPublished() {
        signInIfNeeded()
        val text = "offline queue " + System.currentTimeMillis()

        shell("cmd connectivity airplane-mode enable")
        Thread.sleep(4_000)
        println("AIRPLANE_ON")

        rule.onNodeWithContentDescription("اكتب بوست").performClick()
        waitForDesc("نص البوست", 30_000)
        val field = rule.onNodeWithContentDescription("نص البوست")
        field.performClick()
        field.performTextInput(text)
        rule.waitForIdle()
        rule.onNodeWithContentDescription("نشر البوست").performClick()

        rule.waitUntil(60_000) {
            rule.onAllNodesWithText("في الطابور:", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        println("AIRPLANE_QUEUED text=$text")

        shell("cmd connectivity airplane-mode disable")
        Thread.sleep(6_000)
        println("AIRPLANE_OFF")

        rule.waitUntil(180_000) {
            rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
        println("AIRPLANE_DRAINED_VISIBLE text=$text")
    }
}
