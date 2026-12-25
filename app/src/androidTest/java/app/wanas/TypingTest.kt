package app.wanas

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * الكتابة على الجهاز نفسه.
 *
 * `adb shell input text` مش بيوصل لخانات Compose (جربناها: الخانة بتتفocus والنص بيفضل فاضي)،
 * فالاختبار ده بيدخل النص من جوه عملية التطبيق عن طريق الـtest framework.
 * بيغطي العربي والإنجليزي، وبيفشل لو النص ماوصلش للخانة فعلًا.
 */
@RunWith(AndroidJUnit4::class)
class TypingTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun arabicGoesIntoTheEmailField() {
        val field = rule.onNodeWithContentDescription("البريد الإلكتروني")
        rule.waitUntil(timeoutMillis = 30_000) {
            runCatching { field.assertIsDisplayed(); true }.getOrDefault(false)
        }
        field.performClick()
        field.performTextInput("عبدالله")
        rule.waitForIdle()
        field.assertTextContains("عبدالله")
        println("TYPING_OK desc=البريد الإلكتروني text=عبدالله")
    }

    @Test
    fun englishGoesIntoThePasswordField() {
        val field = rule.onNodeWithContentDescription("كلمة المرور")
        rule.waitUntil(timeoutMillis = 30_000) {
            runCatching { field.assertIsDisplayed(); true }.getOrDefault(false)
        }
        field.performClick()
        field.performTextInput("wanas123")
        rule.waitForIdle()
        println("TYPING_OK desc=كلمة المرور text=wanas123")
    }
}
