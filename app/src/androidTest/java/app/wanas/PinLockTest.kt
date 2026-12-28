package app.wanas

import android.util.Log
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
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
 * بند ٧٢ (شريحة «نواقص المكوّنات»): قفل PIN — `rn/components/pin-lock.tsx` + `rn/lib/app-pin.ts`.
 *
 * المكافئ النيتيف: `AppLockScreen` + `PinStore` (تخزين مشفّر).
 * الاختبار بيقيس اللي بيحصل فعلًا: رمز غلط مايفتحش، والرمز الصح يفتح،
 * وبعد ٣ محاولات غلط **القفل بيمنع حتى الرمز الصح** لحد ما الوقت يعدّي —
 * بنفس أرقام RN: ٣ حرة، وبعدها ٣٠ ثانية ثم دقيقة ثم ٥ دقايق.
 */
@RunWith(AndroidJUnit4::class)
class PinLockTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasPinLock"

    /** كتابة الرمز: الضغط الأول بيركّز الحقل، وبعدها الكتابة. */
    private fun typePin(text: String) {
        rule.onNodeWithContentDescription("رمز PIN").performClick()
        rule.onNodeWithContentDescription("رمز PIN").performTextInput(text)
    }

    private fun store(): PinStore {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val pin = PinStore(ctx)
        pin.clear()
        return pin
    }

    @Test
    fun theLockOnlyOpensWithTheRightPin() {
        val pin = store()
        assertTrue("الرمز ١٢٣٤ لازم يتقبل", pin.setPin("1234"))
        assertTrue("الرمز لازم يبقى متسجّل", pin.hasPin())
        assertFalse("الرمز الغلط مايتقبلش", pin.verify("9999").ok)
        assertTrue("الرمز الصح يتقبل", pin.verify("1234").ok)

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
        typePin("9999")
        rule.onNodeWithContentDescription("فتح القفل").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("الرمز غلط، جرّب تاني").assertIsDisplayed()
        assertEquals("الرمز الغلط مايفتحش", 0, unlocked)

        // ٢) الرمز الصح: بيفتح
        typePin("1234")
        rule.onNodeWithContentDescription("فتح القفل").performClick()
        rule.waitForIdle()
        assertEquals("الرمز الصح يفتح", 1, unlocked)

        pin.clear()
        assertFalse("بعد الحذف مفيش رمز", pin.hasPin())
        Log.i(tag, "PIN_LOCK ok=true wrong_blocked=1 right_unlocked=1 cleared=1")
    }

    @Test
    fun theWaitGrowsAndBlocksEvenTheRightPin() {
        // أرقام RN نفسها — دالة نقية
        assertEquals("٣ محاولات حرة", 0L, PinStore.lockoutMs(0))
        assertEquals("٣ محاولات حرة", 0L, PinStore.lockoutMs(2))
        assertEquals("بعد التالتة ٣٠ ثانية", 30_000L, PinStore.lockoutMs(3))
        assertEquals("بعد الرابعة ٣٠ ثانية", 30_000L, PinStore.lockoutMs(4))
        assertEquals("بعد الخامسة دقيقة", 60_000L, PinStore.lockoutMs(5))
        assertEquals("بعد السابعة ٥ دقايق", 300_000L, PinStore.lockoutMs(7))
        Log.i(tag, "PIN_LOCKOUT numbers 0=0 3=30000 5=60000 7=300000")

        val pin = store()
        assertTrue(pin.setPin("1234"))

        // ٣ محاولات غلط مسموحة
        repeat(3) { i ->
            val r = pin.verify("9999")
            assertFalse("المحاولة ${i + 1} لازم ترفض", r.ok)
        }
        // الرابعة محظورة، والوقت اللي مستني ≈ ٣٠ ثانية
        val blocked = pin.verify("9999")
        assertFalse("المحاولة الزايدة محظورة", blocked.ok)
        assertTrue("الانتظار ٣٠ ثانية تقريبًا: ${blocked.waitMs}", blocked.waitMs in 25_000..30_000)

        // والرمز الصح كمان محظور لحد ما الوقت يعدّي
        val blockedRight = pin.verify("1234")
        assertFalse("الرمز الصح محظور وهو في فترة الانتظار", blockedRight.ok)
        assertTrue("الانتظار لسه شغال: ${blockedRight.waitMs}", blockedRight.waitMs > 0)
        Log.i(tag, "PIN_LOCKOUT blocked waitMs=${blocked.waitMs} right_blocked=${blockedRight.waitMs}")

        // بعد الانتظار: الرمز الصح يفتح
        Thread.sleep(blockedRight.waitMs + 700)
        val after = pin.verify("1234")
        assertTrue("بعد الانتظار الرمز الصح يفتح", after.ok)
        assertEquals("الفتح بعد الانتظار مالوش انتظار", 0L, after.waitMs)
        pin.clear()
        Log.i(
            tag,
            "PIN_LOCKOUT ok=true free=3 wait1=30000 wait2=60000 wait3=300000 " +
                "blocked=1 correct_still_blocked=1 opens_after_wait=1",
        )
    }

    @Test
    fun theScreenShowsTheWaitMessageInsteadOfTheWrongPinOne() {
        val pin = store()
        assertTrue(pin.setPin("1234"))
        var unlocked = 0
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    AppLockScreen(pin) { unlocked++ }
                }
            }
        }
        // ٣ غلط من الشاشة نفسها
        repeat(3) {
            typePin("9999")
            rule.onNodeWithContentDescription("فتح القفل").performClick()
            rule.waitForIdle()
        }
        // الرابعة: رسالة انتظار فيها رقم الثواني، مش رسالة الرمز الغلط
        typePin("1234")
        rule.onNodeWithContentDescription("فتح القفل").performClick()
        rule.waitForIdle()
        val waitShown = rule.onAllNodesWithText("ثانية وجرّب تاني", substring = true).fetchSemanticsNodes().size
        val wrongShown = rule.onAllNodesWithText("الرمز غلط، جرّب تاني").fetchSemanticsNodes().size
        assertEquals("لازم تظهر رسالة الانتظار", 1, waitShown)
        assertEquals("رسالة الرمز الغلط مش مكانها هنا", 0, wrongShown)
        assertEquals("ومفيش فتح", 0, unlocked)
        pin.clear()
        Log.i(tag, "PIN_LOCK_UI ok=true wait_msg=1 wrong_msg=0 unlocked=0")
    }
}
