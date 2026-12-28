package app.wanas

import android.util.Log
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.PinStore
import app.wanas.ui.AppLockScreen
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٧٢ (شريحة الأسماء): قفل PIN — `rn/components/pin-lock.tsx`.
 *
 * المكافئ النيتيف: `AppLockScreen` + `PinStore` (تخزين مشفّر).
 * الاختبار بيدوس على الشاشة نفسها: رمز غلط مايفتحش وبينوّر رسالة الخطأ،
 * والرمز الصح بيفتح. ومش بيعتمد على الاسم — بيعتمد على اللي حصل.
 */
@RunWith(AndroidJUnit4::class)
class PinLockTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasPinLock"

    @Test
    fun theLockOnlyOpensWithTheRightPin() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val pin = PinStore(ctx)
        pin.clear()
        assertTrue("الرمز ١٢٣٤ لازم يتقبل", pin.setPin("1234"))
        assertTrue("الرمز لازم يبقى متسجّل", pin.hasPin())
        assertFalse("الرمز الغلط مايتقبلش", pin.verify("9999"))
        assertTrue("الرمز الصح يتقبل", pin.verify("1234"))

        var unlocked = 0
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    AppLockScreen(pin) { unlocked++ }
                }
            }
        }
        rule.onNodeWithContentDescription("قفل ونس").assertIsDisplayed()
        rule.onNodeWithContentDescription("رمز PIN").assertIsDisplayed()

        // ١) رمز غلط: رسالة خطأ، ومفيش فتح
        rule.onNodeWithContentDescription("رمز PIN").performTextInput("9999")
        rule.onNodeWithContentDescription("فتح القفل").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("الرمز غلط، جرّب تاني").assertIsDisplayed()
        Log.i(tag, "PIN_LOCK wrong unlocked=$unlocked")
        assertEquals("الرمز الغلط مايفتحش", 0, unlocked)

        // ٢) الرمز الصح: بيفتح
        rule.onNodeWithContentDescription("رمز PIN").performTextInput("1234")
        rule.onNodeWithContentDescription("فتح القفل").performClick()
        rule.waitForIdle()
        assertEquals("الرمز الصح يفتح", 1, unlocked)

        pin.clear()
        assertFalse("بعد الحذف مفيش رمز", pin.hasPin())
        Log.i(tag, "PIN_LOCK ok=true wrong_blocked=1 right_unlocked=1 cleared=1")
    }
}
