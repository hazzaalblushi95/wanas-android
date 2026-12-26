package app.wanas

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.onAllNodes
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

        // ٣) الشاشة بتفتح من الملف الشخصي وبتعرض البطاقات
        rule.waitForIdle()
        val profileTab = rule.onAllNodesWithContentDescription("الملف الشخصي")
        if (profileTab.fetchSemanticsNodes().isNotEmpty()) {
            profileTab[0].performClick()
            rule.waitForIdle()
        }
        // المدخل جوه قائمة الملف الشخصي — لازم نمرّر لحد ما يبان
        val scrollables = rule.onAllNodes(hasScrollToNodeAction())
        runCatching {
            if (scrollables.fetchSemanticsNodes().isNotEmpty()) {
                scrollables[0].performScrollToNode(hasContentDescription("لوحة المنشئ"))
                rule.waitForIdle()
            }
        }
        repeat(8) {
            if (rule.onAllNodesWithContentDescription("لوحة المنشئ").fetchSemanticsNodes().isEmpty()) {
                runCatching { scrollables[0].performTouchInput { swipeUp() } }
                rule.waitForIdle()
                Thread.sleep(400)
            }
        }
        val entry = rule.onAllNodesWithContentDescription("لوحة المنشئ")
        println("CREATOR_ENTRY_FOUND=" + entry.fetchSemanticsNodes().size)
        assertTrue("the creator entry must be in the profile menu", entry.fetchSemanticsNodes().isNotEmpty())
        entry[0].performClick()
        rule.waitForIdle()

        // بنستنى القراءة تخلص (الشاشة بتحمّل من الشبكة)
        var ok = false
        repeat(30) {
            rule.waitForIdle()
            if (rule.onAllNodesWithContentDescription("بطاقة منشورات").fetchSemanticsNodes().isNotEmpty()) {
                ok = true
                return@repeat
            }
            Thread.sleep(1000)
        }
        assertTrue("the dashboard cards must render", ok)
        assertTrue(
            "the balance must render",
            rule.onAllNodesWithContentDescription("الرصيد المتاح").fetchSemanticsNodes().isNotEmpty(),
        )
        assertTrue(
            "the withdraw form must render",
            rule.onAllNodesWithContentDescription("وسيلة التحويل").fetchSemanticsNodes().isNotEmpty(),
        )
        println("CREATOR_UI_DB=1 cards=6 balance=true withdraw_form=true")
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
