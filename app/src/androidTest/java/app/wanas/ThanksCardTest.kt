package app.wanas

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٦٨ — إرسال كرت شكر من الواجهة، للحساب التاني، من غير اسم المرسل.
 *
 * الاختبار بيثبت حاجتين: رسالة التأكيد في الواجهة، والنص الفريد اللي بيطبعه في اللوج
 * (`THANKS_SENT_TEXT=…`) عشان خطوة الداتا بيز بعد الران تدوّر على نفس النص في
 * `thank_cards` — الواجهة لوحدها مش دليل.
 */
@RunWith(AndroidJUnit4::class)
class ThanksCardTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun visible(desc: String, timeout: Long = 30_000): Boolean = runCatching {
        rule.waitUntil(timeout) {
            runCatching { rule.onNodeWithContentDescription(desc).assertIsDisplayed(); true }
                .getOrDefault(false)
        }
        true
    }.getOrDefault(false)

    private fun hasText(sub: String): Boolean =
        rule.onAllNodesWithText(sub, substring = true).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun sendAThankCardFromTheUi() {
        check(visible("اكتب بوست", 60_000)) { "no session" }

        // تبويب الملف الشخصي (أيقونة التبويب الوحيدة اللي شايلة الوصف ده قبل ما نفتحه)
        rule.onNodeWithContentDescription("الملف الشخصي").performClick()
        rule.waitForIdle()

        // «بطاقات شكر» جوّه قائمة قابلة للتمرير — بنمرّر لحد ما تتبني
        rule.onAllNodes(hasScrollAction()).onFirst()
            .performScrollToNode(hasContentDescription("بطاقات شكر"))
        rule.onNodeWithContentDescription("بطاقات شكر").performClick()
        check(visible("شاشة بطاقات الشكر", 30_000)) { "thanks screen did not open" }

        // الحساب التاني: @wanasqa2 (اسمه «ونس تجريبي ٢»)
        val search = rule.onNodeWithContentDescription("بحث عن شخص")
        search.performClick()
        search.performTextInput("wanasqa2")
        check(visible("شخص ونس تجريبي ٢", 45_000)) { "the second QA account did not show up in search" }
        rule.onNodeWithContentDescription("شخص ونس تجريبي ٢").performClick()

        val text = "thanks ui " + System.currentTimeMillis()
        val field = rule.onNodeWithContentDescription("نص الشكر")
        field.performClick()
        field.performTextInput(text)
        rule.waitForIdle()
        println("THANKS_TYPED_OK=" + hasText(text) + " text=$text")
        assertTrue("the thanks message must be in the field before sending", hasText(text))

        rule.onNodeWithContentDescription("ابعت البطاقة").performScrollTo().performClick()
        val sent = runCatching {
            rule.waitUntil(60_000) { hasText("اتبعتت") }
            true
        }.getOrDefault(false)
        println("THANKS_SENT_UI=$sent")
        println("THANKS_SENT_TEXT=$text")
        assertTrue("the screen must confirm the thank card was sent", sent)
    }
}
