package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient
import app.wanas.ui.MajlisTab
import app.wanas.ui.Nav
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ١٣٥: تاب المجالس.
 *
 * الصف كان بيتعرض من غير أي ضغطة (كود ميت)، فالمستخدم ماكانش يقدر يدخل مجلس من التاب.
 * الفحص بيرسم التاب على العميل الحقيقي، بيستنى المجالس من السيرفر، بيضغط أول صف،
 * وبيتأكد إن التنقّل طلع على مسار المجلس الصح — مش إن الكلاس موجود.
 */
@RunWith(AndroidJUnit4::class)
class MajlisTabTest {

    private val tag = "WanasMajlisTab"
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @After
    fun clearNav() {
        Nav.open = null
    }

    @Test
    fun aCouncilInTheListOpensItsScreen() {
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }

        var opened: String? = null
        Nav.open = { opened = it }

        rule.setContent {
            WanasTheme {
                WanasDirection { MajlisTab(client = client) }
            }
        }

        var rows = 0
        val deadline = System.currentTimeMillis() + 40_000
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            rows = rule.onAllNodes(hasContentDescription("افتح مجلس", substring = true))
                .fetchSemanticsNodes().size
            if (rows > 0) break
            Thread.sleep(500)
        }
        Log.i(tag, "MAJLIS_LIST ok=${rows > 0} rows=$rows")
        assertTrue("قائمة المجالس لازم تعرض مجالس حقيقية من السيرفر", rows > 0)

        rule.onAllNodes(hasContentDescription("افتح مجلس", substring = true))[0].performClick()
        rule.waitForIdle()
        Thread.sleep(800)
        rule.waitForIdle()

        val route = opened
        Log.i(tag, "MAJLIS_OPEN route=$route rows=$rows")
        assertTrue("الضغط على صف مجلس لازم ينقّل لمسار المجلس", route != null)
        assertTrue("المسار لازم يكون /council/<id>", route!!.startsWith("/council/") && route.length > "/council/".length)
        Log.i(tag, "MAJLIS_TAB ok=true rows=$rows route=1")
    }

    /** خانة البحث: نص RN بالحرف، وبتفلتر فعلًا، والرسايل الفاضية زي RN. */
    @Test
    fun theSearchReallyFiltersTheList() {
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val firstTitle = runCatching { client.rooms().firstOrNull()?.title }.getOrNull().orEmpty()
        assertTrue("محتاج مجلس واحد على الأقل في السيرفر", firstTitle.isNotEmpty())

        rule.setContent {
            WanasTheme {
                WanasDirection { MajlisTab(client = client) }
            }
        }
        val deadline = System.currentTimeMillis() + 40_000
        var rows = 0
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            rows = rule.onAllNodes(hasContentDescription("افتح مجلس", substring = true)).fetchSemanticsNodes().size
            if (rows > 0) break
            Thread.sleep(500)
        }
        assertTrue("القائمة لازم تبان الأول", rows > 0)

        val box = rule.onAllNodes(hasContentDescription("بحث في المجالس"))[0]
        box.performTextInput("zzz لا يوجد مجلس بهذا الاسم")
        rule.waitForIdle()
        Thread.sleep(800)
        rule.waitForIdle()
        val emptyAfterBad = rule.onAllNodes(
            hasText("مفيش مجلس بالاسم أو التصنيف ده.", substring = true),
        ).fetchSemanticsNodes().isNotEmpty()
        val rowsAfterBad = rule.onAllNodes(hasContentDescription("افتح مجلس", substring = true))
            .fetchSemanticsNodes().size

        box.performTextClearance()
        box.performTextInput(firstTitle.take(4))
        rule.waitForIdle()
        Thread.sleep(800)
        rule.waitForIdle()
        val rowsAfterReal = rule.onAllNodes(hasContentDescription("افتح مجلس", substring = true))
            .fetchSemanticsNodes().size

        Log.i(tag, "MAJLIS_SEARCH empty=$emptyAfterBad bad=$rowsAfterBad real=$rowsAfterReal")
        assertTrue("بحث مش مطابق لازم يبان فاضي وبرسالة RN", emptyAfterBad && rowsAfterBad == 0)
        assertTrue("بحث مطابق لازم يرجّع الصف", rowsAfterReal > 0)
        Log.i(tag, "MAJLIS_SEARCH ok=true real=$rowsAfterReal")
    }

    /** شرائح التصنيف: قايمة RN بالحرف، والفلترة بتحصل فعلًا. */
    @Test
    fun theCategoryChipsFilterTheList() {
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val all = runCatching { client.rooms() }.getOrDefault(emptyList())
        assertTrue("محتاج مجلس واحد على الأقل", all.isNotEmpty())

        rule.setContent {
            WanasTheme {
                WanasDirection { MajlisTab(client = client) }
            }
        }
        val deadline = System.currentTimeMillis() + 40_000
        var rows = 0
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            rows = rule.onAllNodes(hasContentDescription("افتح مجلس", substring = true)).fetchSemanticsNodes().size
            if (rows > 0) break
            Thread.sleep(500)
        }
        assertTrue("القائمة لازم تبان", rows > 0)

        val chips = listOf("الكل", "حكايات", "نقاش", "قرآن وذكر", "تعلّم")
        val missing = chips.filter {
            rule.onAllNodes(hasContentDescription("تصنيف " + it)).fetchSemanticsNodes().isEmpty()
        }
        assertTrue("شرائح التصنيف لازم تكون كلها موجودة، الناقص: $missing", missing.isEmpty())

        val stories = all.count { it.category == "حكايات" }
        rule.onAllNodes(hasContentDescription("تصنيف حكايات"))[0].performClick()
        rule.waitForIdle()
        Thread.sleep(800)
        rule.waitForIdle()
        val afterChip = rule.onAllNodes(hasContentDescription("افتح مجلس", substring = true))
            .fetchSemanticsNodes().size

        rule.onAllNodes(hasContentDescription("تصنيف الكل"))[0].performClick()
        rule.waitForIdle()
        Thread.sleep(800)
        rule.waitForIdle()
        val afterAll = rule.onAllNodes(hasContentDescription("افتح مجلس", substring = true))
            .fetchSemanticsNodes().size

        Log.i(tag, "MAJLIS_CHIPS chips=${chips.size} stories=$stories afterChip=$afterChip afterAll=$afterAll")
        assertTrue("شريحة «حكايات» لازم تعرض نفس عدد المجالس بتاعها", afterChip == stories)
        assertTrue("«الكل» لازم يرجّع القائمة كاملة", afterAll == all.size)
        Log.i(tag, "MAJLIS_CHIPS ok=true")
    }

    /** عنوان القسم بنص RN: «مجالس قادمة» لو فيه مجلس مجدول، وإلا «مجالس متاحة». */
    @Test
    fun theSectionTitleMatchesRn() {
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val all = runCatching { client.rooms() }.getOrDefault(emptyList())
        assertTrue("محتاج مجلس واحد على الأقل", all.isNotEmpty())
        val expected = if (all.any { it.status == "scheduled" }) "مجالس قادمة" else "مجالس متاحة"

        rule.setContent {
            WanasTheme {
                WanasDirection { MajlisTab(client = client) }
            }
        }
        var rows = 0
        val deadline = System.currentTimeMillis() + 40_000
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            rows = rule.onAllNodes(hasContentDescription("افتح مجلس", substring = true)).fetchSemanticsNodes().size
            if (rows > 0) break
            Thread.sleep(500)
        }
        assertTrue("القائمة لازم تبان", rows > 0)
        val titleShown = rule.onAllNodes(hasContentDescription("قسم المجالس")).fetchSemanticsNodes().isNotEmpty() &&
            rule.onAllNodes(hasText(expected, substring = true)).fetchSemanticsNodes().isNotEmpty()
        Log.i(tag, "MAJLIS_SECTION ok=$titleShown expected=$expected scheduled=${all.count { it.status == "scheduled" }}")
        assertTrue("عنوان القسم لازم يطابق نص RN", titleShown)
        Log.i(tag, "MAJLIS_SECTION ok=true")
    }

    /** زرار الكارت بنص RN: «ادخل» للمتاح و«تذكير» للمجدول. */
    @Test
    fun theCardActionMatchesRn() {
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val all = runCatching { client.rooms() }.getOrDefault(emptyList())
        assertTrue("محتاج مجلس واحد على الأقل", all.isNotEmpty())
        val expected = if (all.any { it.status == "scheduled" }) "تذكير" else "ادخل"

        rule.setContent {
            WanasTheme {
                WanasDirection { MajlisTab(client = client) }
            }
        }
        var rows = 0
        val deadline = System.currentTimeMillis() + 40_000
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            rows = rule.onAllNodes(hasContentDescription("افتح مجلس", substring = true)).fetchSemanticsNodes().size
            if (rows > 0) break
            Thread.sleep(500)
        }
        assertTrue("القائمة لازم تبان", rows > 0)
        val actions = rule.onAllNodes(hasContentDescription("زرار المجلس")).fetchSemanticsNodes().size
        val label = rule.onAllNodes(hasText(expected, substring = true)).fetchSemanticsNodes().isNotEmpty()
        Log.i(tag, "MAJLIS_ACTION ok=${actions == rows && label} buttons=$actions rows=$rows expected=$expected")
        assertTrue("كل كارت لازم يكون معاه زرار", actions == rows)
        assertTrue("نص الزرار لازم يطابق قاعدة RN", label)
        Log.i(tag, "MAJLIS_ACTION ok=true buttons=$actions")
    }

    /** كارت المجلس المباشر: يظهر لو فيه مجلس مباشر، ويغيب لو مفيش — والحالتين متقاسين. */
    @Test
    fun theHeroCardFollowsTheLiveRoom() {
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val all = runCatching { client.rooms() }.getOrDefault(emptyList())
        assertTrue("محتاج مجلس واحد على الأقل", all.isNotEmpty())
        val live = all.firstOrNull { it.live || it.status == "live" }

        rule.setContent {
            WanasTheme {
                WanasDirection { MajlisTab(client = client) }
            }
        }
        val deadline = System.currentTimeMillis() + 40_000
        var rows = 0
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            rows = rule.onAllNodes(hasContentDescription("افتح مجلس", substring = true)).fetchSemanticsNodes().size +
                rule.onAllNodes(hasContentDescription("المجلس المباشر")).fetchSemanticsNodes().size
            if (rows > 0) break
            Thread.sleep(500)
        }
        val heroShown = rule.onAllNodes(hasContentDescription("المجلس المباشر")).fetchSemanticsNodes().isNotEmpty()
        val joinShown = rule.onAllNodes(hasContentDescription("انضم")).fetchSemanticsNodes().isNotEmpty()
        val stateShown = rule.onAllNodes(hasContentDescription("حالة المجلس المباشر")).fetchSemanticsNodes().isNotEmpty()
        val ok = if (live != null) heroShown && joinShown && stateShown else !heroShown
        Log.i(tag, "MAJLIS_HERO ok=$ok live=${live != null} hero=$heroShown join=$joinShown state=$stateShown")
        assertTrue("كارت المباشر لازم يطابق وجود مجلس مباشر في السيرفر", ok)
        Log.i(tag, "MAJLIS_HERO ok=true live=${live != null}")
    }
}
