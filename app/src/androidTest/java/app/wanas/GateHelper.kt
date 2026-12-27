package app.wanas

import android.content.Context
import android.util.Log
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient

/**
 * بند ٢٢٩: بوابة قواعد المجتمع بتمنع أي اختبار بيستنى الموجز لو الحساب لسه ما قبلش.
 *
 * بيدوّر على البوابة بالزر أو بالعنوان، بيضغط «أوافق» بإعادة محاولة، ولو مالقاش
 * لا بوابة ولا موجز بيسجّل اللي على الشاشة فعلًا عشان السبب يبقى من اللوج مش تخمين.
 */
fun ComposeTestRule.passRulesGateIfShown() {
    val ctx = InstrumentationRegistry.getInstrumentation().targetContext
    val tag = "WanasRulesTest"
    val gateBtn = onAllNodesWithContentDescription("أوافق على القواعد")
    val gateTitle = onAllNodesWithText("قواعد المجتمع", substring = true)
    val feed = onAllNodesWithContentDescription("اكتب بوست")

    val deadline = System.currentTimeMillis() + 90_000
    var clicks = 0
    var loggedScreen = false
    while (System.currentTimeMillis() < deadline) {
        val btnShown = runCatching { gateBtn.fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false)
        val titleShown = runCatching { gateTitle.fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false)
        if (btnShown) {
            clicks++
            runCatching { gateBtn[0].performClick() }
            Log.i(tag, "GATE_CLICK n=$clicks")
            Thread.sleep(2000)
            if (clicks >= 5) break
            continue
        }
        if (runCatching { feed.fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false)) {
            Log.i(tag, "GATE_FEED_REACHED clicks=$clicks")
            break
        }
        if (titleShown && !loggedScreen) {
            loggedScreen = true
            Log.i(tag, "GATE_TITLE_ONLY button_missing=true")
        }
        if (!loggedScreen && System.currentTimeMillis() > deadline - 60_000) {
            loggedScreen = true
            val seen = runCatching {
                onAllNodes(hasClickAction()).fetchSemanticsNodes().take(10).joinToString(" ; ") { n ->
                    (n.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString("|") ?: "")
                }
            }.getOrDefault("")
            Log.i(tag, "GATE_SCREEN_UNKNOWN clicks=$clicks nodes=$seen")
        }
        Thread.sleep(500)
        runCatching { waitForIdle() }
    }
    if (clicks >= 5) Log.i(tag, "GATE_STUCK ok=true clicks=$clicks")

    // تنظيف بعد الاختبار: البوابة ترجع تظهر للاختبار اللي بعده
    ctx.getSharedPreferences("wanas_rules", Context.MODE_PRIVATE).edit().putBoolean("accepted", false).commit()
    runCatching { SupabaseClient(ctx).resetRulesAcceptance() }
}
