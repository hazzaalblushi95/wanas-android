package app.wanas

import android.content.Context
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient

/**
 * بند ٢٢٩: بوابة قواعد المجتمع بتمنع أي اختبار بيستنى الموجز لو الحساب لسه ما قبلش.
 * الاختبارات بتنضّف الحالة الأول (محلي + بعيد) وبعدين بتمر من البوابة زي المستخدم.
 */
fun ComposeTestRule.passRulesGateIfShown() {
    val ctx = InstrumentationRegistry.getInstrumentation().targetContext
    ctx.getSharedPreferences("wanas_rules", Context.MODE_PRIVATE).edit().putBoolean("accepted", false).commit()
    runCatching { SupabaseClient(ctx).resetRulesAcceptance() }

    val shown = runCatching {
        onAllNodesWithContentDescription("أوافق على القواعد").fetchSemanticsNodes().isNotEmpty()
    }.getOrDefault(false)
    if (!shown) return
    runCatching { onAllNodesWithContentDescription("أوافق على القواعد")[0].performClick() }
    waitUntil(30_000) {
        runCatching {
            onAllNodesWithContentDescription("أوافق على القواعد").fetchSemanticsNodes().isEmpty()
        }.getOrDefault(true)
    }
}
