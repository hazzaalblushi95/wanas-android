package app.wanas

import android.os.SystemClock
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient
import app.wanas.ui.HomeShell
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * سرعة تاب الركن (طلب main ٣١/١٢): من الضغط لحد أول محتوى ظاهر على الشاشة.
 *
 * الران الكامل على نسخة الـrelease بيقيس «التاب اتغيّر» بس. هنا بنقيس **الزمن**،
 * وبنسجّل كمان عدد نصوص الشاشة في أول ٧٠٠ مللي: لو صفر يبقى الإطار فاضي/أسود (عيب)،
 * ولو فيه نصوص يبقى الهيكل اترسم والبيانات هي اللي بتتأخر.
 */
@RunWith(AndroidJUnit4::class)
class ProfileTabSpeedTest {

    private val tag = "WanasProfileSpeed"
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun textNodes(): Int =
        rule.onAllNodes(hasText("", substring = true), useUnmergedTree = true).fetchSemanticsNodes().size

    private fun profileShown(): Int =
        rule.onAllNodes(hasContentDescription("تعديل الركن"), useUnmergedTree = true).fetchSemanticsNodes().size +
            rule.onAllNodes(hasContentDescription("غيّر الغلاف"), useUnmergedTree = true).fetchSemanticsNodes().size

    @Test
    fun theProfileTabShowsItsOwnContentAndWeMeasureHowLongItTakes() {
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            assertTrue("دخول QA", c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        rule.setContent { WanasTheme { WanasDirection { HomeShell(client = c, onSignOut = {}) } } }
        // استنى الرئيسية تبان الأول
        val homeDeadline = System.currentTimeMillis() + 45_000
        while (System.currentTimeMillis() < homeDeadline &&
            rule.onAllNodes(hasContentDescription("الملف الشخصي"), useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
        ) {
            rule.waitForIdle()
            Thread.sleep(200)
        }

        val t0 = SystemClock.elapsedRealtime()
        rule.onNode(hasContentDescription("الملف الشخصي"), useUnmergedTree = true).performClick()

        // إطار مبكر: بنسأل عند ٧٠٠ مللي هل فيه نصوص على الشاشة أصلًا
        Thread.sleep(700)
        rule.waitForIdle()
        val earlyTexts = textNodes()
        Log.i(tag, "TAB_4_FRAME ok=true at_ms=" + (SystemClock.elapsedRealtime() - t0) + " text_nodes=" + earlyTexts)

        var ttf = -1L
        val deadline = SystemClock.elapsedRealtime() + 40_000
        while (SystemClock.elapsedRealtime() < deadline) {
            rule.waitForIdle()
            if (profileShown() > 0) {
                ttf = SystemClock.elapsedRealtime() - t0
                break
            }
            Thread.sleep(100)
        }
        Log.i(tag, "TAB_4_TTF ms=" + ttf + " early_texts=" + earlyTexts)
        assertTrue("تاب الركن لازم يعرض محتواه (ttf=$ttf)", ttf >= 0)
        // ملاحظة تشخيصية: الرقم نفسه هو الدليل، والعتبة هنا بس تمنع صفر
        Log.i(tag, "TAB_4_TTF ok=true ms=" + ttf)
    }
}
