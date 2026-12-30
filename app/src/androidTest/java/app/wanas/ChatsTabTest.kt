package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.Conversation
import app.wanas.data.SupabaseClient
import app.wanas.ui.ChatsBody
import app.wanas.ui.ChatsTab
import app.wanas.ui.Nav
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ١٣٦: تاب الونسة (/messages).
 *
 * بيعرض صفوف حقيقية (نفس `ChatsBody` اللي الشاشة بترسمه) على بيانات مصنوعة،
 * وبيشغّل البحث على عميل حقيقي. الفحوص بتقيس النص الظاهر والقايمة اللي بتتغيّر.
 */
@RunWith(AndroidJUnit4::class)
class ChatsTabTest {

    private val tag = "WanasChatsTab"
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val lockedPeers = mutableListOf<String>()
    private val pinnedPeers = mutableListOf<String>()

    @org.junit.After
    fun unlockAnythingILocked() {
        val store = app.wanas.data.ChatLockStore(ctx.applicationContext)
        lockedPeers.forEach { store.setLocked(it, false) }
        lockedPeers.forEach { Log.i(tag, "CHATS_LOCK_CLEAN peer=$it locked=${store.isLocked(it)}") }
        lockedPeers.clear()
        val prefs = app.wanas.data.ChatPrefsStore(ctx.applicationContext)
        pinnedPeers.forEach { prefs.setPinned(it, false) }
        pinnedPeers.forEach { Log.i(tag, "CHATS_PREF_CLEAN peer=$it pinned=${prefs.isPinned(it)}") }
        pinnedPeers.clear()
    }

    private fun conv(peer: String, name: String, body: String, mine: Boolean = false, unread: Int = 0) =
        Conversation(
            peerId = peer,
            name = name,
            username = peer,
            lastBody = body,
            lastAt = "2026-12-30T01:00:00Z",
            unread = unread,
            mine = mine,
        )

    private fun renderBody(list: List<Conversation>, typing: Set<String> = emptySet()) {
        rule.setContent {
            WanasTheme { WanasDirection { ChatsBody(list, onOpen = {}, typingIds = typing) } }
        }
        rule.waitForIdle()
    }

    /** يستنى لحد ما صفوف المحادثات تظهر فعلًا — التحميل من السيرفر مش لحظي. */
    private fun waitForRows(min: Int): Int {
        val deadline = System.currentTimeMillis() + 45_000
        var n = 0
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            n = rule.onAllNodes(hasContentDescription("محادثة", substring = true)).fetchSemanticsNodes().size
            if (n >= min) return n
            Thread.sleep(500)
        }
        return n
    }

    private fun shown(text: String) = rule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().size

    /**
     * المحادثات اللي بتظهر فعلًا في تاب الونسة: أي peer ليه طلب معلّق (held) بيتشال من القوائم
     * العادية زي RN، فالتست مايختاروش كهدف ويستنى صف مش موجود.
     */
    private fun visibleChats(c: SupabaseClient): List<Conversation> {
        val held = c.heldMessagePeers().map { it.first }.toSet()
        Log.i(tag, "CHATS_VISIBLE held=${held.size}")
        return c.conversations().filter { !held.contains(it.peerId) }
    }

    /** معاينة آخر رسالة بنصوص RN: صورة · رسالة صوتية · «ابدأ الونسة…» · «أنت: ». */
    @Test
    fun theRowPreviewFollowsTheRnMapping() {
        renderBody(
            listOf(
                conv("p1", "سالم", "صورة"),
                conv("p2", "نورة", "رسالة صوتية"),
                conv("p3", "فهد", ""),
                conv("p4", "مريم", "أهلاً", mine = true),
            ),
        )
        val image = shown("صورة")
        val audio = shown("رسالة صوتية")
        val start = shown("ابدأ الونسة…")
        val mine = shown("أنت: أهلاً")
        Log.i(tag, "CHATS_PREVIEW image=$image audio=$audio start=$start mine=$mine")
        assertTrue("معاينة الصورة", image == 1)
        assertTrue("معاينة الرسالة الصوتية", audio == 1)
        assertTrue("محادثة بدون نص لازم تقول «ابدأ الونسة…»", start == 1)
        assertTrue("رسالتي لازم تبدأ بـ«أنت: »", mine == 1)
        Log.i(tag, "CHATS_PREVIEW ok=true")
    }

    /**
     * «يكتب الآن»: الصف اللي طرفه بيكتب بيعرض «يكتب الآن» بدل المعاينة،
     * والصف التاني بيفضل معاينته زي ما هي.
     */
    @Test
    fun theTypingPeerShowsTheTypingLabelInsteadOfThePreview() {
        val list = listOf(
            conv("p1", "سالم", "آخر رسالة من سالم"),
            conv("p2", "نورة", "آخر رسالة من نورة"),
        )
        renderBody(list, typing = setOf("p1"))
        val typing = shown("يكتب الآن")
        val otherPreview = shown("آخر رسالة من نورة")
        val typedPreview = shown("آخر رسالة من سالم")
        Log.i(tag, "CHATS_TYPING_LABEL typing=$typing other=$otherPreview typed_preview=$typedPreview")
        assertTrue("صف اللي بيكتب لازم يقول «يكتب الآن»", typing == 1)
        assertTrue("معاينة اللي بيكتب لازم تختفي", typedPreview == 0)
        assertTrue("معاينة التاني لازم تفضل", otherPreview == 1)
        Log.i(tag, "CHATS_TYPING_LABEL ok=true")
    }

    /**
     * شريط مساعد WANAS بيفتح /ai-chat، وشريحة «غير المقروء» بتخلي القايمة فيها
     * المحادثات اللي فيها رسايل جديدة بس، و«الكل» بترجّع الباقي.
     */
    @Test
    fun theAiBannerOpensAiChatAndTheUnreadChipFilters() {
        val routes = mutableListOf<String>()
        app.wanas.ui.Nav.open = { routes.add(it) }
        try {
            val list = listOf(
                conv("p1", "سالم", "رسالة جديدة", unread = 3),
                conv("p2", "نورة", "رسالة قديمة", unread = 0),
            )
            rule.setContent {
                WanasTheme { WanasDirection { ChatsBody(list, onOpen = {}) } }
            }
            rule.waitForIdle()

            val banner = rule.onAllNodes(hasContentDescription("مساعدك في WANAS")).fetchSemanticsNodes().size
            val sub = shown("اسأله أو اطلب منه أي حاجة، بيرد عليك فورًا")
            // RN بيعدّ المحادثات اللي فيها جديد، مش عدد الرسايل
            val unreadChip = shown("غير المقروء 1")
            Log.i(tag, "CHATS_BANNER banner=$banner sub=$sub unread_chip=$unreadChip")
            assertTrue("شريط مساعد WANAS لازم يظهر", banner == 1)
            assertTrue("شرح الشريط بنص RN", sub == 1)
            assertTrue("شريحة «غير المقروء 1» بنص RN", unreadChip == 1)

            rule.onNode(hasContentDescription("مساعدك في WANAS")).performClick()
            rule.waitForIdle()
            Log.i(tag, "CHATS_BANNER_ROUTE ${routes.joinToString(",")}")
            assertTrue("الشريط لازم يفتح /ai-chat", routes.contains("/ai-chat"))

            rule.onNode(hasTestTag("chats-unread")).performClick()
            rule.waitForIdle()
            Thread.sleep(400)
            rule.waitForIdle()
            val afterUnread = rule.onAllNodes(hasContentDescription("محادثة", substring = true)).fetchSemanticsNodes().size
            Log.i(tag, "CHATS_UNREAD_FILTER rows=$afterUnread")
            assertTrue("«غير المقروء» لازم تسيب محادثة واحدة بس (كانت $afterUnread)", afterUnread == 1)

            rule.onNode(hasTestTag("chats-all")).performClick()
            rule.waitForIdle()
            Thread.sleep(400)
            rule.waitForIdle()
            val afterAll = rule.onAllNodes(hasContentDescription("محادثة", substring = true)).fetchSemanticsNodes().size
            Log.i(tag, "CHATS_UNREAD_FILTER back=$afterAll")
            assertTrue("«الكل» لازم ترجّع الاثنين (كانت $afterAll)", afterAll == 2)
            Log.i(tag, "CHATS_BANNER ok=true")
        } finally {
            app.wanas.ui.Nav.open = null
        }
    }

    /** فلتر المحادثات: بيفتح قائمة «الرسائل»، و«الأرشيف» بينقل القسم، و«رسائل مميزة» بيفتح المسار. */
    @Test
    fun theFilterMenuSwitchesSectionAndOpensStarred() {
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            assertTrue("دخول QA", c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val routes = mutableListOf<String>()
        app.wanas.ui.Nav.open = { routes.add(it) }
        try {
            rule.setContent { WanasTheme { WanasDirection { ChatsTab(client = c) } } }
            val rows = waitForRows(1)
            Log.i(tag, "CHATS_FILTER rows=$rows")
            assertTrue("الصفوف لازم تظهر قبل الفحص (كانت $rows)", rows >= 1)

            val button = rule.onAllNodes(hasTestTag("chats-filter")).fetchSemanticsNodes().size
            assertTrue("زرار فلتر المحادثات لازم يظهر", button == 1)
            rule.onNode(hasTestTag("chats-filter")).performClick()
            rule.waitForIdle()
            Thread.sleep(700)
            rule.waitForIdle()
            val lock = shown("المحادثات المقفولة")
            val archive = shown("المحادثات المؤرشفة")
            val starred = shown("الرسائل اللي علّمتها بنجمة")
            Log.i(tag, "CHATS_FILTER_MENU lock=$lock archive=$archive starred=$starred")
            assertTrue("عنصر القفل في القائمة", lock == 1)
            assertTrue("عنصر الأرشيف في القائمة", archive == 1)
            assertTrue("عنصر رسائل مميزة في القائمة", starred == 1)

            rule.onNode(hasContentDescription("الأرشيف")).performClick()
            rule.waitForIdle()
            Thread.sleep(700)
            rule.waitForIdle()
            val archiveEmpty = shown("لا توجد محادثات مؤرشفة")
            Log.i(tag, "CHATS_FILTER_ARCHIVE empty=$archiveEmpty")
            assertTrue("«الأرشيف» من القائمة لازم ينقل القسم", archiveEmpty == 1)

            rule.onNode(hasTestTag("chats-filter")).performClick()
            rule.waitForIdle()
            Thread.sleep(700)
            rule.onNode(hasContentDescription("رسائل مميزة")).performClick()
            rule.waitForIdle()
            Thread.sleep(400)
            Log.i(tag, "CHATS_FILTER_ROUTE ${routes.joinToString(",")}")
            assertTrue("«رسائل مميزة» لازم يفتح /starred", routes.contains("/starred"))
            Log.i(tag, "CHATS_FILTER ok=true")
        } finally {
            app.wanas.ui.Nav.open = null
        }
    }

    /**
     * قايمة المحظورين: أسماء الحسابات + «فك الحظر» لكل واحد.
     * البيانات مصنوعة في الذاكرة — مفيش أي كتابة على السيرفر.
     */
    @Test
    fun theBlockedListShowsNamesAndUnblock() {
        val unblocked = mutableListOf<String>()
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    app.wanas.ui.BlockedList(
                        people = listOf("id-a" to "سالم", "id-b" to "نورة"),
                        onUnblock = { unblocked.add(it) },
                    )
                }
            }
        }
        rule.waitForIdle()
        val salem = shown("سالم")
        val noura = shown("نورة")
        val buttons = rule.onAllNodes(hasContentDescription("فك الحظر", substring = true)).fetchSemanticsNodes().size
        Log.i(tag, "CHATS_BLOCKED salem=$salem noura=$noura buttons=$buttons")
        assertTrue("اسم أول محظور", salem == 1)
        assertTrue("اسم تاني محظور", noura == 1)
        assertTrue("زرار فك الحظر لكل صف", buttons == 2)

        rule.onNode(hasContentDescription("فك الحظر نورة")).performClick()
        rule.waitForIdle()
        Log.i(tag, "CHATS_BLOCKED_UNBLOCK ids=${unblocked.joinToString(",")}")
        assertTrue("فك الحظر لازم يبعت id المحظور الصح", unblocked == listOf("id-b"))
        Log.i(tag, "CHATS_BLOCKED ok=true")
    }

    /** القايمة الفاضية بنص RN. */
    @Test
    fun theEmptyListShowsTheRnText() {
        renderBody(emptyList())
        val empty = shown("مفيش ونسات لسه. ابدأ ونسة من صفحة أي صاحب.")
        Log.i(tag, "CHATS_EMPTY empty=$empty")
        assertTrue("نص الفاضي لازم يكون نص RN", empty == 1)
        Log.i(tag, "CHATS_EMPTY ok=true")
    }

    /**
     * الأقسام: محادثة مقفولة تظهر في «القفل»، وقسم الأرشيف بيطلّع نص RN الفاضي.
     * القفل محلي على الجهاز — مفيش كتابة على السيرفر، وبيتفك في @After.
     */
    @Test
    fun aLockedChatMovesFromInboxToTheLockedSection() {
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            assertTrue("دخول QA", c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val all = visibleChats(c)
        assertTrue("لازم يكون فيه محادثات على حساب QA (${all.size})", all.isNotEmpty())
        val target = all.first()
        val store = app.wanas.data.ChatLockStore(ctx.applicationContext)

        rule.setContent { WanasTheme { WanasDirection { ChatsTab(client = c) } } }
        // قبل القفل: عدد الصفوف المرئية في المحادثات
        val before = waitForRows(1)
        Log.i(tag, "CHATS_SECTION before=$before visible=${all.size} target=${target.peerId}")
        assertTrue("لازم يكون فيه صفوف ظاهرة قبل القفل (كانت $before)", before >= 1)

        store.setLocked(target.peerId, true)
        lockedPeers.add(target.peerId)

        // قسم القفل: المحادثة المقفولة لازم تكون فيه
        rule.onNode(hasTestTag("chats-section-locked")).performClick()
        rule.waitForIdle()
        Thread.sleep(600)
        rule.waitForIdle()
        val lockedHas = shown(target.name)
        Log.i(tag, "CHATS_SECTION locked_has=$lockedHas peer=${target.peerId} name=${target.name}")
        assertTrue("المحادثة المقفولة لازم تظهر في قسم القفل", lockedHas >= 1)

        // رجوع للمحادثات: لازم تنقص واحدة بالظبط
        rule.onNode(hasTestTag("chats-section-inbox")).performClick()
        rule.waitForIdle()
        var after = -1
        val deadline = System.currentTimeMillis() + 20_000
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            after = rule.onAllNodes(hasContentDescription("محادثة", substring = true)).fetchSemanticsNodes().size
            if (after == before - 1) break
            Thread.sleep(400)
        }
        Log.i(tag, "CHATS_SECTION after=$after before=$before")
        assertTrue("القفل لازم ينقّص القايمة واحدة بالظبط (قبل $before · بعد $after)", after == before - 1)
        val stillInInbox = shown(target.name)
        Log.i(tag, "CHATS_SECTION still_in_inbox=$stillInInbox")
        assertTrue("المحادثة المقفولة مش لازم تفضل في المحادثات (كانت $stillInInbox)", stillInInbox == 0)

        rule.onNode(hasTestTag("chats-section-archive")).performClick()
        rule.waitForIdle()
        Thread.sleep(600)
        rule.waitForIdle()
        val archiveEmpty = shown("لا توجد محادثات مؤرشفة")
        val archiveSub = shown("المحادثات المؤرشفة مش هتظهر في القائمة الرئيسية.")
        Log.i(tag, "CHATS_SECTION archive_empty=$archiveEmpty sub=$archiveSub")
        assertTrue("نص الأرشيف الفاضي بنص RN", archiveEmpty == 1)
        assertTrue("السطر التوضيحي للأرشيف بنص RN", archiveSub == 1)
        Log.i(tag, "CHATS_SECTION ok=true")
    }

    /**
     * ضغطة طويلة على محادثة بتفتح إجراءات RN (تثبيت/كتم/أرشفة)، والتثبيت بيتسجل محليًا.
     * كل ده محلي على الجهاز وبيتفك في @After.
     */
    @Test
    fun theLongPressSheetPinsAChat() {
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            assertTrue("دخول QA", c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val all = visibleChats(c)
        assertTrue("لازم يكون فيه محادثات على حساب QA (${all.size})", all.isNotEmpty())
        val target = all.first()
        val prefs = app.wanas.data.ChatPrefsStore(ctx.applicationContext)

        rule.setContent { WanasTheme { WanasDirection { ChatsTab(client = c) } } }
        val rows = waitForRows(1)
        Log.i(tag, "CHATS_SHEET rows=$rows total=${all.size}")
        assertTrue("الصفوف لازم تظهر قبل الفحص (كانت $rows)", rows >= 1)

        rule.onNode(hasContentDescription("محادثة " + target.name)).performTouchInput { longClick() }
        rule.waitForIdle()
        Thread.sleep(800)
        rule.waitForIdle()
        val pinLabel = shown("تثبيت المحادثة")
        val muteLabel = shown("كتم المحادثة")
        val archiveLabel = shown("أرشفة المحادثة")
        Log.i(tag, "CHATS_SHEET pin=$pinLabel mute=$muteLabel archive=$archiveLabel peer=${target.peerId}")
        assertTrue("إجراء التثبيت بنص RN", pinLabel == 1)
        assertTrue("إجراء الكتم بنص RN", muteLabel == 1)
        assertTrue("إجراء الأرشفة بنص RN", archiveLabel == 1)

        pinnedPeers.add(target.peerId)
        rule.onNode(hasContentDescription("تثبيت المحادثة")).performClick()
        rule.waitForIdle()
        Thread.sleep(800)
        rule.waitForIdle()
        val isPinned = prefs.isPinned(target.peerId)
        Log.i(tag, "CHATS_SHEET_PIN pinned=$isPinned peer=${target.peerId}")
        assertTrue("التثبيت لازم يتسجل في المخزن المحلي", isPinned)
        Log.i(tag, "CHATS_SHEET ok=true")
    }

    /** البحث بنص RN بيفلتر بالاسم أو @المستخدم، وبحث مش مطابق بيفضّي القايمة. */
    @Test
    fun theSearchFieldFiltersByNameOrUsername() {
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            assertTrue("دخول QA", c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val all = visibleChats(c)
        Log.i(tag, "CHATS_SEARCH total=${all.size}")
        assertTrue("لازم يكون فيه محادثات على حساب QA (${all.size})", all.isNotEmpty())

        rule.setContent { WanasTheme { WanasDirection { ChatsTab(client = c) } } }
        val deadline = System.currentTimeMillis() + 40_000
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            if (rule.onAllNodes(hasTestTag("chats-search")).fetchSemanticsNodes().isNotEmpty()) break
            Thread.sleep(500)
        }
        rule.waitForIdle()
        val placeholder = shown("ابحث بالاسم أو @المستخدم")
        assertTrue("نص البحث لازم يكون نص RN", placeholder == 1)

        // الفلتر لازم يحتفظ بالمطابق: نكتب اسم أول محادثة كامل، ونتأكد إن اسمها لسه ظاهر
        val keep = all.first()
        rule.onNode(hasTestTag("chats-search")).performTextInput(keep.name)
        rule.waitForIdle()
        Thread.sleep(800)
        rule.waitForIdle()
        val kept = shown(keep.name)
        Log.i(tag, "CHATS_SEARCH_KEEP name=${keep.name} shown=$kept")
        assertTrue("المحادثة المطابقة لازم تفضل ظاهرة بعد الفلترة (كانت $kept)", kept >= 1)

        rule.onNode(hasTestTag("chats-search")).performTextInput("zzz-لا-شيء-" + System.currentTimeMillis())
        rule.waitForIdle()
        Thread.sleep(800)
        rule.waitForIdle()
        val empty = shown("مفيش ونسات لسه. ابدأ ونسة من صفحة أي صاحب.")
        Log.i(tag, "CHATS_SEARCH_EMPTY empty=$empty total=${all.size}")
        assertTrue("بحث مش مطابق لازم يفضّي القايمة ويطلّع نص RN", empty == 1)
        Log.i(tag, "CHATS_SEARCH ok=true total=${all.size}")
    }
    /**
     * قسم «الإعدادات» في تاب الونسة: نفس بنود RN (٣ سويتشات خصوصية + مين يقدر يراسلني +
     * ثيم الونسة + ٣ سويتشات عامة + PIN + النسخ الاحتياطي + المحظورين)، وكل سويتش بيتحفظ
     * فعلًا في المخزن المحلي، و«مين يقدر يراسلني» بيتكتب ويترجع من السيرفر، والنسخة
     * الاحتياطية بتطلّع ملف JSON فيه رسائل وتفضيلات.
     */
    @Test
    fun theSettingsSectionSavesSwitchesAndTalksToTheServer() {
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            assertTrue("دخول QA", c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val store = app.wanas.data.GlobalChatSettings(ctx.applicationContext)
        val hideActivityBefore = store.hideActivity()

        rule.setContent { WanasTheme { WanasDirection { ChatsTab(client = c) } } }
        val deadline = System.currentTimeMillis() + 45_000
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            if (rule.onAllNodes(hasTestTag("chats-filter")).fetchSemanticsNodes().isNotEmpty()) break
            Thread.sleep(500)
        }
        rule.waitForIdle()
        assertTrue(
            "زرار فلتر المحادثات لازم يكون ظاهر",
            rule.onAllNodes(hasTestTag("chats-filter")).fetchSemanticsNodes().isNotEmpty(),
        )

        rule.onNode(hasTestTag("chats-filter")).performClick()
        rule.waitForIdle()
        Thread.sleep(600)
        rule.waitForIdle()
        rule.onNode(hasContentDescription("الإعدادات")).performClick()
        rule.waitForIdle()
        Thread.sleep(1200)
        rule.waitForIdle()

        val screen = rule.onAllNodes(hasTestTag("chats-settings")).fetchSemanticsNodes().size
        Log.i(tag, "CHATS_SETTINGS screen=$screen")
        assertTrue("شاشة الإعدادات لازم تفتح", screen == 1)

        // البنود بنصوص RN
        val labels = listOf(
            "إخفاء حالة النشاط", "إخفاء الكتابة", "إشعار القراءة", "مين يقدر يراسلني",
            "ثيم الونسة", "الإشعارات", "الأصوات", "قفل الونسة",
            "النسخ الاحتياطي", "المحادثات المحظورة",
        )
        val missing = labels.filter { shown(it) < 1 }
        val switches = rule.onAllNodes(hasTestTag("chats-switch")).fetchSemanticsNodes().size
        Log.i(tag, "CHATS_SETTINGS_LABELS switches=$switches missing=${missing.joinToString(",")}")
        assertTrue("كل بنود RN لازم تظهر (ناقص: ${missing.joinToString(",")})", missing.isEmpty())
        assertTrue("٦ سويتشات عامة/خصوصية (كانت $switches)", switches == 6)

        // سويتش بيتحفظ فعلًا وبيرجع زي ما كان
        rule.onNode(hasContentDescription("إخفاء حالة النشاط")).performClick()
        rule.waitForIdle()
        Thread.sleep(500)
        val onAfter = store.hideActivity()
        rule.onNode(hasContentDescription("إخفاء حالة النشاط")).performClick()
        rule.waitForIdle()
        Thread.sleep(500)
        val offAfter = store.hideActivity()
        Log.i(tag, "CHATS_SETTINGS_SWITCH on=$onAfter off=$offAfter before=$hideActivityBefore")
        assertTrue("السويتش لازم يتحفظ مفعّل", onAfter)
        assertTrue("السويتش لازم يرجع مقفول", !offAfter)
        store.setHideActivity(hideActivityBefore)

        // «ثيم الونسة» بيفتح الراوت فعلًا
        var opened: String? = null
        Nav.open = { route -> opened = route }
        rule.onNode(hasContentDescription("ثيم الونسة")).performClick()
        rule.waitForIdle()
        Thread.sleep(600)
        Log.i(tag, "CHATS_SETTINGS_THEME route=${opened ?: "-"}")
        assertTrue("«ثيم الونسة» لازم يفتح /chat-theme (فتح ${opened ?: "ولا حاجة"})", opened == "/chat-theme")
        Nav.open = null

        // «مين يقدر يراسلني» — على بيانات حقيقية، وبيرجع زي ما كان في نفس الران
        val before = c.messageSettings()
        if (before == null) {
            Log.i(tag, "CHATS_WHO_CAN skipped=1 reason=read-failed")
        } else {
            val target = if (before == "friends") "everyone" else "friends"
            val label = if (target == "friends") "الأصدقاء بس" else "الجميع"
            rule.onNode(hasContentDescription("مين يقدر يراسلني $label")).performClick()
            var after: String? = null
            val whoDeadline = System.currentTimeMillis() + 20_000
            while (System.currentTimeMillis() < whoDeadline) {
                rule.waitForIdle()
                after = c.messageSettings()
                if (after == target) break
                Thread.sleep(500)
            }
            Log.i(tag, "CHATS_WHO_CAN before=$before want=$target after=${after ?: "-"}")
            assertTrue("«مين يقدر يراسلني» لازم يتكتب على السيرفر (كان ${after ?: "فشل"})", after == target)
            val restored = c.setMessageSettings(before)
            val back = c.messageSettings()
            Log.i(tag, "CHATS_WHO_CAN_RESTORE restored=$restored now=$back original=$before")
            assertTrue("لازم نرجّع الإعداد الأصلي في نفس الران (صار $back)", back == before)
        }

        // النسخة الاحتياطية: ملف JSON حقيقي فيه رسائل وتفضيلات
        rule.onNode(hasContentDescription("النسخ الاحتياطي")).performScrollTo().performClick()
        var file: java.io.File? = null
        val backupDeadline = System.currentTimeMillis() + 60_000
        while (System.currentTimeMillis() < backupDeadline) {
            rule.waitForIdle()
            file = java.io.File(ctx.cacheDir, "share").listFiles { f -> f.name.startsWith("wanas-messages-backup-") }
                ?.maxByOrNull { it.lastModified() }
            if (file != null && file.length() > 0) break
            Thread.sleep(1000)
        }
        val f = file
        assertTrue("ملف النسخة الاحتياطية لازم يتكتب في الكاش", f != null && f.length() > 0)
        val json = org.json.JSONObject(f!!.readText())
        val msgs = json.optJSONArray("messages")?.length() ?: 0
        val prefs = json.optJSONObject("localPreferences")
        val hasStamp = json.optString("exportedAt").isNotEmpty()
        Log.i(tag, "CHATS_BACKUP ok=true bytes=${f.length()} msgs=$msgs prefs=${prefs?.length() ?: 0} stamp=$hasStamp")
        assertTrue("النسخة لازم فيها وقت تصدير", hasStamp)
        assertTrue("النسخة لازم فيها تفضيلات محلية (كان ${prefs?.length() ?: 0})", (prefs?.length() ?: 0) >= 6)
        assertTrue("النسخة لازم فيها رسائل حقيقية (كان $msgs)", msgs >= 1)
        f.delete()
        // شيت المشاركة اللي فتحناه لازم يتقفل، وإلا هيزعّج التستات اللي بعده
        runCatching {
            InstrumentationRegistry.getInstrumentation()
                .sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        }
        Thread.sleep(800)
        rule.waitForIdle()
        Log.i(tag, "CHATS_SETTINGS ok=true")
    }
    /** «طلبات الونسة»: المحجوز بيتشال من القايمة العادية، والطلب المعلّق بيظهر في قسم الطلبات بس. */
    @Test
    fun heldPeersAreSeparatedFromTheInbox() {
        val chats = listOf(
            conv("p1", "سالم", "عايز أونسك"),
            conv("p2", "نورة", "أهلاً"),
            conv("p3", "فهد", "محجوز"),
        )
        val held = listOf("p1" to "pending", "p3" to "held")
        val requests = app.wanas.ui.requestsOf(chats, held).map { it.peerId }
        val visible = app.wanas.ui.withoutHeld(chats, held).map { it.peerId }
        Log.i(tag, "CHATS_REQUESTS_SPLIT requests=${requests.joinToString(",")} visible=${visible.joinToString(",")}")
        assertTrue("الطلب المعلّق بس هو اللي يظهر في الطلبات (كان ${requests.joinToString(",")})", requests == listOf("p1"))
        assertTrue("أي peer محجوز لازم يتشال من القايمة العادية (كان ${visible.joinToString(",")})", visible == listOf("p2"))
        Log.i(tag, "CHATS_REQUESTS_SPLIT ok=true")
    }

    /** كارت الطلب: نصوص RN بالحرف + الحالة الفاضية بنصها. */
    @Test
    fun theRequestCardOffersTheRnActionsAndTheEmptyState() {
        val showEmpty = androidx.compose.runtime.mutableStateOf(false)
        val asked = mutableListOf<String>()
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    app.wanas.ui.RequestList(
                        requests = if (showEmpty.value) emptyList() else listOf(conv("p1", "سالم", "عايز أونسك")),
                        onOpen = { asked.add("open:" + it.peerId) },
                        onAnswer = { c, accept -> asked.add("answer:" + c.peerId + ":" + accept) },
                        onBlock = { c -> asked.add("block:" + c.peerId) },
                    )
                }
            }
        }
        rule.waitForIdle()
        val accept = shown("قبول")
        val reject = shown("رفض")
        val block = shown("حظر")
        val name = shown("سالم")
        Log.i(tag, "CHATS_REQUESTS_CARD accept=$accept reject=$reject block=$block name=$name")
        assertTrue("زرار «قبول»", accept == 1)
        assertTrue("زرار «رفض»", reject == 1)
        assertTrue("زرار «حظر»", block == 1)
        assertTrue("اسم الطالب", name >= 1)

        rule.onNode(hasContentDescription("قبول طلب سالم")).performClick()
        rule.waitForIdle()
        Thread.sleep(300)
        Log.i(tag, "CHATS_REQUESTS_CLICK " + asked.joinToString("|"))
        assertTrue("«قبول» لازم ينده على الإجراء بالـpeer الصح (كان ${asked.joinToString("|")})", asked.contains("answer:p1:true"))

        showEmpty.value = true
        rule.waitForIdle()
        Thread.sleep(400)
        rule.waitForIdle()
        val empty = shown("مفيش ونسات لسه. ابدأ ونسة من صفحة أي صاحب.")
        Log.i(tag, "CHATS_REQUESTS_EMPTY empty=$empty")
        assertTrue("الحالة الفاضية بنص RN", empty == 1)
        Log.i(tag, "CHATS_REQUESTS ok=true")
    }
}
