package app.wanas

import android.content.Context
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient

/**
 * بند ٢٢٩: بوابة قواعد المجتمع بتمنع أي اختبار بيستنى الموجز لو الحساب لسه ما قبلش.
 *
 * الاختبار بيستنى يظهر يا البوابة يا الموجز، وبعدين بيمر من البوابة زي المستخدم.
 * وفي الآخر بينضّف الحالة (محلي + بعيد) عشان الاختبار اللي بعده يبقى مستقل.
 */
fun ComposeTestRule.passRulesGateIfShown() {
    val ctx = InstrumentationRegistry.getInstrumentation().targetContext
    val gate = onAllNodesWithContentDescription("أوافق على القواعد")
    val feed = onAllNodesWithContentDescription("اكتب بوست")

    val deadline = System.currentTimeMillis() + 45_000
    var sawGate = false
    while (System.currentTimeMillis() < deadline) {
        if (runCatching { gate.fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false)) {
            sawGate = true
            runCatching { gate[0].performClick() }
            break
        }
        if (runCatching { feed.fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false)) break
        Thread.sleep(500)
        runCatching { waitForIdle() }
    }
    if (sawGate) {
        runCatching { waitUntil(30_000) { gate.fetchSemanticsNodes().isEmpty() } }
    }

    // تنظيف بعد الاختبار: البوابة ترجع تظهر للاختبار اللي بعده
    ctx.getSharedPreferences("wanas_rules", Context.MODE_PRIVATE).edit().putBoolean("accepted", false).commit()
    runCatching { SupabaseClient(ctx).resetRulesAcceptance() }
}
