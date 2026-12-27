package app.wanas

import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performClick

/**
 * بند ٢٢٩: بوابة قواعد المجتمع بتمنع أي اختبار بيستنى الموجز لو الحساب لسه ما قبلش.
 * الاختبارات بتمر منها زي المستخدم الحقيقي: بتضغط «أوافق على القواعد» لو ظهرت.
 */
fun ComposeTestRule.passRulesGateIfShown() {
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
