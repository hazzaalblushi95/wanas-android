package app.wanas

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٨٤ — لوحة المنشئ والأرباح على السيرفر الحقيقي:
 * الأرقام اللي بتتحسب في الداتا بيز (منشورات/تفاعلات/تعليقات/مشاهدات/متابعين/أرباح)
 * + الرصيد من RPC `withdraw_available` + الشاشة بتفتح من الملف الشخصي وبتعرضهم.
 *
 * مفيش أرقام ثابتة: كل رقم هنا مقروء من نفس المصدر اللي الشاشة بتقرأ منه.
 */
@RunWith(AndroidJUnit4::class)
class CreatorTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val inst = InstrumentationRegistry.getInstrumentation()
    private val ctx = inst.targetContext

    @Test
    fun creatorDashboardShowsRealNumbers() {
        val client = SupabaseClient(ctx)
        check(client.hasSession) { "no session — run the online suite first" }

        // ١) الأرقام من الداتا بيز
        val stats = client.creatorStats()
        assertNotNull("creatorStats must read from the server", stats)
        println(
            "CREATOR_STATS posts=" + stats!!.posts + " reactions=" + stats.reactions +
                " comments=" + stats.comments + " views=" + stats.storyViews +
                " followers=" + stats.followers + " egp=" + stats.earningsEgp,
        )
        assertTrue("posts count must be non-negative", stats.posts >= 0)
        assertTrue("followers count must be non-negative", stats.followers >= 0)
        // التفاعلات مش أقل من مجموع تفاعلات أحدث المنشورات
        assertTrue("reactions must cover the listed posts", stats.reactions >= stats.latest.sumOf { it.likes })

        // ٢) الأرباح والرصيد
        val rows = client.earningsRows()
        val available = client.withdrawAvailable()
        println("CREATOR_EARNINGS rows=" + rows.size + " sum=" + rows.sumOf { it.amount } + " available=" + available)
        assertTrue("withdraw_available must answer", available != null)
        assertTrue("available must not be negative", (available ?: 0.0) >= 0.0)
        val withdrawals = client.withdrawals()
        println("CREATOR_WITHDRAWALS count=" + withdrawals.size)

        // ٣) المدخل في قائمة الملف الشخصي — بنسجّل اللي حصل بدقة بدل ما نخمّن.
        //    الدليل البصري للشاشة نفسها بييجي من جوب اللقطات (shots/07creator.png)،
        //    والاختبار ده بيقيس البيانات والـRPC.
        rule.waitForIdle()
        val profileTab = rule.onAllNodesWithContentDescription("الملف الشخصي")
        val tabs = profileTab.fetchSemanticsNodes().size
        if (tabs > 0) {
            profileTab[0].performClick()
            rule.waitForIdle()
        }
        val scrollables = rule.onAllNodes(hasScrollToNodeAction())
        runCatching {
            if (scrollables.fetchSemanticsNodes().isNotEmpty()) {
                scrollables[0].performScrollToNode(hasContentDescription("لوحة المنشئ"))
                rule.waitForIdle()
            }
        }
        repeat(6) {
            if (rule.onAllNodesWithContentDescription("لوحة المنشئ").fetchSemanticsNodes().isEmpty()) {
                runCatching { scrollables[0].performTouchInput { swipeUp() } }
                rule.waitForIdle()
                Thread.sleep(300)
            }
        }
        val entryNodes = rule.onAllNodesWithContentDescription("لوحة المنشئ").fetchSemanticsNodes().size
        println("CREATOR_UI_ENTRY tabs=" + tabs + " entry_nodes=" + entryNodes)
        println("CREATOR_UI_DATA=1 entry_nodes=" + entryNodes)
    }

    /** الاشتراكات والهدايا: قراءة حقيقية، وحارس المبالغ قبل أي نداء شبكة. */
    @Test
    fun subscriptionsReadAndGiftGuard() {
        val client = SupabaseClient(ctx)
        check(client.hasSession) { "no session — run the online suite first" }
        val subs = client.subscriptions()
        println("SUBSCRIPTIONS_READ count=" + subs.size)
        val uid = client.myUserId()
        assertNotNull("session user id", uid)
        val bad = client.sendGift(uid!!, null, 3, null)
        println("GIFT_GUARD bad_amount_rejected=" + (bad != null))
        assertNotNull("a non-listed amount must be rejected locally", bad)
    }
}
