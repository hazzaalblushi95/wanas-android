package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.MajlisRoom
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
 * الشاشة فيها كارت للمجلس المباشر (زي RN) + قائمة بالباقي، فالكارت الواحد ممكن يكون
 * في المكانين. كل الفحوص بتعدّ الاتنين مع بعض، وإلا فحص «مفيش صفوف» هيعدّي غلط
 * لمجرد إن المجلس المباشر خد مكانه في الكارت.
 */
@RunWith(AndroidJUnit4::class)
class MajlisTabTest {

    private val tag = "WanasMajlisTab"
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @After
    fun cleanUp() {
        Nav.open = null
        runCatching {
            val c = SupabaseClient(ctx)
            if (!c.hasSession) return@runCatching
            // الاكتشاف بالبادئة، والحذف بالمعرّف واحد واحد، وبقراءة قبل وبعد
            val found = c.rooms().filter { it.title.startsWith("TST-") }
            found.forEach { Log.i(tag, "MAJLIS_SWEEP id=${it.id} title=${it.title}") }
            found.forEach { c.deleteCouncil(it.id) }
            val still = c.rooms().count { it.title.startsWith("TST-") }
            Log.i(tag, "MAJLIS_SWEEP found=${found.size} still=$still")
        }
    }

    /**
     * المجلس الأصلي «مجلس تجريبي (سكلتون)» اتمسح بالغلط في تست سابق.
     * بنعيد إنشاؤه مرة واحدة لو مش موجود — بالعنوان بالظبط، وبس لو مفيش ولا واحد بالاسم ده.
     */
    @Test
    fun theOriginalQaCouncilExists() {
        val client = client()
        val existing = runCatching { client.rooms().filter { it.title == "مجلس تجريبي (سكلتون)" } }
            .getOrDefault(emptyList())
        Log.i(tag, "MAJLIS_RESTORE existing=${existing.size} ids=${existing.map { it.id }}")
        if (existing.isEmpty()) {
            val id = client.createCouncil(
                title = "مجلس تجريبي (سكلتون)",
                topic = "اختبار السكلتون",
                category = null,
            )
            Log.i(tag, "MAJLIS_RESTORE created=$id")
            assertTrue("المجلس الأصلي لازم يترجع", id != null)
        }
        val after = runCatching { client.rooms().count { it.title == "مجلس تجريبي (سكلتون)" } }
            .getOrDefault(0)
        Log.i(tag, "MAJLIS_RESTORE ok=${after == 1} count=$after")
        assertTrue("لازم يكون فيه مجلس أصلي واحد بالاسم ده", after == 1)
    }

    /** المجلس اللي التست بيشتغل عليه: موجود، أو بيتعمل باسم TST- ويتشال في الآخر. */
    private fun ensureFixture(c: SupabaseClient) {
        if (runCatching { c.rooms().isEmpty() }.getOrDefault(false)) {
            c.createCouncil(title = "TST-fixture " + System.currentTimeMillis().toString().takeLast(5))
        }
    }

    private fun rows() = rule.onAllNodes(hasContentDescription("افتح مجلس", substring = true))
        .fetchSemanticsNodes().size

    private fun heroShown() = rule.onAllNodes(hasContentDescription("المجلس المباشر"))
        .fetchSemanticsNodes().isNotEmpty()

    private fun cards() = rows() + if (heroShown()) 1 else 0

    private fun client(): SupabaseClient {
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            assertTrue("دخول QA", c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        return c
    }

    private fun render(client: SupabaseClient) {
        rule.setContent {
            WanasTheme {
                WanasDirection { MajlisTab(client = client) }
            }
        }
        val deadline = System.currentTimeMillis() + 40_000
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            if (cards() > 0) return
            Thread.sleep(500)
        }
    }

    @Test
    fun aCouncilInTheListOpensItsScreen() {
        val client = client()
        ensureFixture(client)
        var opened: String? = null
        Nav.open = { opened = it }
        render(client)

        val inList = rows()
        Log.i(tag, "MAJLIS_LIST cards=${cards()} rows=$inList hero=${heroShown()}")
        assertTrue("لازم يبان مجلس واحد على الأقل (صف أو كارت مباشر)", cards() > 0)

        // بند ٤٢: تدرّج الهيرو بيتحط بـGradientFill بنفس ألوان وزاوية RN (councils.tsx: 150°)
        if (heroShown()) {
            // useUnmergedTree: الكارت نفسه clickable وبيلمّ سيمانتكس أولاده
            val grad = rule.onAllNodes(hasTestTag("hero-gradient"), useUnmergedTree = true)
                .fetchSemanticsNodes().size
            Log.i(tag, "MAJLIS_HERO_GRADIENT tags=$grad")
            assertTrue("تدرّج الهيرو موجود على الكارت المباشر", grad == 1)
            Log.i(tag, "GRADIENT_HERO ok=true tag=1")
        }

        if (inList > 0) {
            rule.onAllNodes(hasContentDescription("افتح مجلس", substring = true))[0].performClick()
        } else {
            rule.onAllNodes(hasContentDescription("المجلس المباشر"))[0].performClick()
        }
        rule.waitForIdle()
        Thread.sleep(800)
        rule.waitForIdle()

        val route = opened
        Log.i(tag, "MAJLIS_OPEN route=$route rows=$inList")
        assertTrue("الضغط على مجلس لازم ينقّل لمساره", route != null)
        assertTrue("المسار لازم يكون /council/<id>", route!!.startsWith("/council/") && route.length > "/council/".length)
        Log.i(tag, "MAJLIS_TAB ok=true cards=${cards()} rows=$inList")
    }

    @Test
    fun theSearchReallyFiltersTheList() {
        val client = client()
        ensureFixture(client)
        val firstTitle = runCatching { client.rooms().firstOrNull()?.title }.getOrNull().orEmpty()
        assertTrue("محتاج مجلس واحد على الأقل في السيرفر", firstTitle.isNotEmpty())
        render(client)

        val box = rule.onAllNodes(hasContentDescription("بحث في المجالس"))[0]
        box.performTextInput("zzz لا يوجد مجلس بهذا الاسم")
        rule.waitForIdle()
        Thread.sleep(800)
        rule.waitForIdle()
        val emptyAfterBad = rule.onAllNodes(hasText("مفيش مجلس بالاسم أو التصنيف ده.", substring = true))
            .fetchSemanticsNodes().isNotEmpty()
        val afterBad = cards()

        box.performTextClearance()
        box.performTextInput(firstTitle.take(4))
        rule.waitForIdle()
        Thread.sleep(800)
        rule.waitForIdle()
        val afterReal = cards()

        Log.i(tag, "MAJLIS_SEARCH empty=$emptyAfterBad bad=$afterBad real=$afterReal")
        assertTrue("بحث مش مطابق لازم يبان فاضي وبرسالة RN", emptyAfterBad && afterBad == 0)
        assertTrue("بحث مطابق لازم يرجّع مجلس", afterReal > 0)
        Log.i(tag, "MAJLIS_SEARCH ok=true real=$afterReal")
    }

    @Test
    fun theCategoryChipsFilterTheList() {
        val client = client()
        ensureFixture(client)
        val all = runCatching { client.rooms() }.getOrDefault(emptyList())
        assertTrue("محتاج مجلس واحد على الأقل", all.isNotEmpty())
        render(client)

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
        val afterChip = cards()

        rule.onAllNodes(hasContentDescription("تصنيف الكل"))[0].performClick()
        rule.waitForIdle()
        Thread.sleep(800)
        rule.waitForIdle()
        val afterAll = cards()

        Log.i(tag, "MAJLIS_CHIPS chips=${chips.size} stories=$stories afterChip=$afterChip afterAll=$afterAll total=${all.size}")
        assertTrue("شريحة «حكايات» لازم تعرض نفس عدد مجالسها", afterChip == stories)
        assertTrue("«الكل» لازم يرجّع كل المجالس", afterAll == all.size)
        Log.i(tag, "MAJLIS_CHIPS ok=true")
    }

    @Test
    fun theSectionTitleMatchesRn() {
        val client = client()
        ensureFixture(client)
        val all = runCatching { client.rooms() }.getOrDefault(emptyList())
        assertTrue("محتاج مجلس واحد على الأقل", all.isNotEmpty())
        val expected = if (all.any { it.status == "scheduled" }) "مجالس قادمة" else "مجالس متاحة"
        render(client)

        val shown = rule.onAllNodes(hasContentDescription("قسم المجالس")).fetchSemanticsNodes().isNotEmpty() &&
            rule.onAllNodes(hasText(expected, substring = true)).fetchSemanticsNodes().isNotEmpty()
        Log.i(tag, "MAJLIS_SECTION ok=$shown expected=$expected scheduled=${all.count { it.status == "scheduled" }}")
        assertTrue("عنوان القسم لازم يطابق نص RN", shown)
        Log.i(tag, "MAJLIS_SECTION ok=true")
    }

    /** زرار الكارت بنص RN: «ادخل» للمتاح و«تذكير» للمجدول — وكارت المباشر معاه «انضم». */
    @Test
    fun theCardActionsMatchRn() {
        val client = client()
        ensureFixture(client)
        val all = runCatching { client.rooms() }.getOrDefault(emptyList())
        assertTrue("محتاج مجلس واحد على الأقل", all.isNotEmpty())
        val expected = if (all.any { it.status == "scheduled" }) "تذكير" else "ادخل"
        render(client)

        val inList = rows()
        val buttons = rule.onAllNodes(hasContentDescription("زرار المجلس")).fetchSemanticsNodes().size
        val label = rule.onAllNodes(hasText(expected, substring = true)).fetchSemanticsNodes().isNotEmpty()
        val join = rule.onAllNodes(hasContentDescription("انضم")).fetchSemanticsNodes().isNotEmpty()
        val liveInData = all.any { it.live || it.status == "live" }

        Log.i(tag, "MAJLIS_ACTION buttons=$buttons rows=$inList expected=$expected join=$join live=$liveInData")
        assertTrue("كل صف في القائمة لازم يكون معاه زرار", buttons == inList)
        assertTrue("نص زرار الصف لازم يطابق قاعدة RN", inList == 0 || label)
        assertTrue("كارت المباشر لازم يطابق وجود مجلس مباشر", if (liveInData) join && heroShown() else !heroShown())
        Log.i(tag, "MAJLIS_ACTION ok=true buttons=$buttons")
    }

    /** زر «ابدأ مجلس» بيفتح شيت «مجلس جديد»، والإنشاء بيكتب صف حقيقي ويوصل للمجلس. */
    @Test
    fun theStartCouncilButtonCreatesARealRoom() {
        val client = client()
        ensureFixture(client)
        var opened: String? = null
        Nav.open = { opened = it }
        render(client)

        assertTrue("زر «ابدأ مجلس» لازم يكون موجود",
            rule.onAllNodes(hasContentDescription("ابدأ مجلس")).fetchSemanticsNodes().isNotEmpty())
        rule.onAllNodes(hasContentDescription("ابدأ مجلس"))[0].performClick()
        rule.waitForIdle()
        Thread.sleep(600)
        rule.waitForIdle()

        val sheet = rule.onAllNodes(hasContentDescription("مجلس جديد")).fetchSemanticsNodes().isNotEmpty()
        val titleField = rule.onAllNodes(hasContentDescription("عنوان المجلس")).fetchSemanticsNodes().isNotEmpty()
        Log.i(tag, "MAJLIS_CREATE_SHEET sheet=$sheet field=$titleField")
        assertTrue("شيت «مجلس جديد» لازم يفتح وفيه خانة الاسم", sheet && titleField)

        val stamp = "TST-" + System.currentTimeMillis().toString().takeLast(6)
        rule.onAllNodes(hasContentDescription("عنوان المجلس"))[0].performTextInput(stamp)
        rule.waitForIdle()
        Thread.sleep(400)
        rule.waitForIdle()
        rule.onAllNodes(hasContentDescription("افتح المجلس"))[0].performClick()

        val deadline = System.currentTimeMillis() + 45_000
        var created: String? = null
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            created = runCatching { client.rooms().firstOrNull { it.title == stamp }?.id }.getOrNull()
            if (created != null) break
            Thread.sleep(1000)
        }
        Log.i(tag, "MAJLIS_CREATE id=$created route=$opened title=$stamp")
        assertTrue("المجلس لازم يتكتب فعلًا في السيرفر بالاسم اللي اتكتب", created != null)
        assertTrue("بعد الإنشاء لازم ينقّل لمجلسه", opened == "/council/" + created)

        // التنظيف جزء من الران: التست بيمسح المجلس اللي عمله وبيرجع يقرا يتأكد
        val removed = client.deleteCouncil(created!!)
        var gone = false
        val cleanDeadline = System.currentTimeMillis() + 30_000
        while (System.currentTimeMillis() < cleanDeadline) {
            gone = runCatching { client.rooms().none { it.id == created } }.getOrDefault(false)
            if (gone) break
            Thread.sleep(1000)
        }
        Log.i(tag, "MAJLIS_CREATE_CLEAN deleted=$removed gone=$gone")
        assertTrue("بقايا التست لازم تختفي في نفس الران", gone)
        Log.i(tag, "MAJLIS_CREATE ok=true")
    }

    /**
     * «مواضيع ليك»: بتظهر لما فيه مواضيع، وبتفلتر القائمة فعلاً.
     * بنعمل مجلس مؤقت بموضوع مختلف، فالقائمة قبل = 2 وبعد الضغط على موضوعه = 1.
     * الحذف بالـid اللي اتحفظ وقت الإنشاء + قراءة تأكيد.
     */
    @Test
    fun theTopicChipsComeFromInterestsAndRooms() {
        val client = client()
        ensureFixture(client)
        val stamp = System.currentTimeMillis().toString().takeLast(5)
        val topic = "TST-موضوع-$stamp"
        val tempId = client.createCouncil(title = "TST-topics $stamp", topic = topic)
        Log.i(tag, "MAJLIS_TOPICS_FIXTURE created=$tempId topic=$topic")
        assertTrue("لازم المجلس المؤقت يتعمل", tempId != null)
        try {
            render(client)
            val topics = client.rooms().flatMap { listOfNotNull(it.topic) + it.tags }
                .filter { it.isNotBlank() }.distinct().take(8)
            val label = rule.onAllNodes(hasContentDescription("مواضيع ليك")).fetchSemanticsNodes().isNotEmpty()
            val chips = topics.count {
                rule.onAllNodes(hasContentDescription("موضوع " + it)).fetchSemanticsNodes().isNotEmpty()
            }
            Log.i(tag, "MAJLIS_TOPICS label=$label topics=${topics.size} chips=$chips")
            assertTrue("لازم يكون فيه مواضيع من المجالس", topics.size >= 2)
            assertTrue("عنوان «مواضيع ليك» لازم يظهر", label)
            assertTrue("كل موضوع لازم يبقى شريحة", chips == topics.size)
            assertTrue("موضوع المجلس المؤقت لازم يبقى شريحة", topics.contains(topic))

            val before = cards()
            rule.onAllNodes(hasContentDescription("موضوع " + topic))[0].performClick()
            rule.waitForIdle()
            Thread.sleep(800)
            rule.waitForIdle()
            val after = cards()
            Log.i(tag, "MAJLIS_TOPICS_FILTER before=$before after=$after topic=$topic")
            assertTrue("القائمة قبل الفلتر لازم تبقى أكتر من ١ (كان $before)", before > 1)
            assertTrue("الضغط على موضوع لازم ينزّل القائمة لـ١ (كان $after)", after == 1)
            Log.i(tag, "MAJLIS_TOPICS ok=true chips=$chips before=$before after=$after")
        } finally {
            Log.i(tag, "MAJLIS_TOPICS_CLEAN id=$tempId")
            val deleted = client.deleteCouncil(tempId!!)
            val gone = client.rooms().none { it.id == tempId }
            Log.i(tag, "MAJLIS_TOPICS_CLEAN deleted=$deleted gone=$gone")
            assertTrue("حذف المجلس المؤقت", deleted && gone)
        }
    }

    /** بقايا التست: بيمسح اللي اسمه «TST-» بس — مش أي مجلس تجريبي قديم. */
    @Test
    fun leftoverTestCouncilsAreRemoved() {
        val client = client()
        val leftovers = runCatching {
            client.rooms().filter { it.title.startsWith("TST-") }
        }.getOrDefault(emptyList())
        var removed = 0
        leftovers.forEach { if (client.deleteCouncil(it.id)) removed++ }
        val still = runCatching {
            client.rooms().count { it.title.startsWith("TST-") }
        }.getOrDefault(-1)
        Log.i(tag, "MAJLIS_LEFTOVER found=${leftovers.size} removed=$removed still=$still")
        assertTrue("مفيش بقايا مجالس تجريبية بعد التنظيف", still == 0)
        Log.i(tag, "MAJLIS_LEFTOVER ok=true removed=$removed")
    }
}
