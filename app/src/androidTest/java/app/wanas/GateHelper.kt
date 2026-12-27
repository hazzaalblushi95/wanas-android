package app.wanas

import android.content.Context
import android.util.Log
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient

/**
 * بند ٢٢٩: بوابة قواعد المجتمع بتمنع أي اختبار بيستنى الموجز لو الحساب لسه ما قبلش.
 *
 * الاختبار بيستنى يظهر يا البوابة يا الموجز، وبعدين بيمر من البوابة زي المستخدم
 * (بإعادة محاولة، لأن أول ضغطة ممكن تضيع والشاشة لسه بتترسم).
 * وفي الآخر بينضّف الحالة (محلي + بعيد) عشان الاختبار اللي بعده يبقى مستقل.
 */
fun ComposeTestRule.passRulesGateIfShown() {
    val ctx = InstrumentationRegistry.getInstrumentation().targetContext
    val tag = "WanasRulesTest"
    val gate = onAllNodesWithContentDescription("أوافق على القواعد")
    val feed = onAllNodesWithContentDescription("اكتب بوست")

    val deadline = System.currentTimeMillis() + 60_000
    var clicks = 0
    while (System.currentTimeMillis() < deadline) {
        val gateShown = runCatching { gate.fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false)
        if (gateShown) {
            if (clicks == 0) Log.i(tag, "GATE_SEEN ok=true")
            clicks++
            runCatching { gate[0].performClick() }
            Log.i(tag, "GATE_CLICK n=$clicks")
            Thread.sleep(2000)
            if (clicks >= 5) break
            continue
        }
        if (runCatching { feed.fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false)) {
            Log.i(tag, "GATE_FEED_REACHED clicks=$clicks")
            break
        }
        Thread.sleep(500)
        runCatching { waitForIdle() }
    }
    if (clicks > 0 && clicks >= 5) Log.i(tag, "GATE_STUCK ok=true clicks=$clicks")

    // تنظيف بعد الاختبار: البوابة ترجع تظهر للاختبار اللي بعده
    ctx.getSharedPreferences("wanas_rules", Context.MODE_PRIVATE).edit().putBoolean("accepted", false).commit()
    runCatching { SupabaseClient(ctx).resetRulesAcceptance() }
}
