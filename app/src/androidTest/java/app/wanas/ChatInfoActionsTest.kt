package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.ChatPrefsStore
import app.wanas.data.SupabaseClient
import app.wanas.ui.pkg_b.ChatInfoIdScreen
import app.wanas.ui.Nav
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ١٧٤ (شاشة /chat/info/[id]): الأكشنات السريعة ونغمة الرنين وحضوري.
 *
 * كل اللي بيتقاس هنا سلوك ظاهر: الضغط بيغيّر النص وبيحفظ التفضيل وبيوجّه المسار الصح.
 * الـpeer مستعار (uuid مش موجود) عشان ما نلمسش تفضيلات حساب حقيقي، وكل كتابة بتترجّع في @After.
 */
@RunWith(AndroidJUnit4::class)
class ChatInfoActionsTest {

    private val tag = "WanasChatB"
    private val peer = "2b1f6d3a-1111-4c2b-9a77-0000000000c1"
    private var serverPeer: String? = null
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val store get() = ChatPrefsStore(ctx.applicationContext)
    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @After
    fun cleanPreferences() {
        // الكتم بقى صف على السيرفر (زي RN) — بنمسحه ونتأكد بالقراءة
        serverPeer?.let { sp ->
            val c = SupabaseClient(ctx)
            val ok = c.unmuteUser(sp)
            val still = c.mutedPeers().contains(sp)
            Log.i(tag, "CHAT_INFO_MUTE_CLEAN ok=" + (ok && !still) + " unmute=" + ok + " still_muted=" + still + " peer=" + sp)
        }
        store.setMuted(peer, false)
        store.setRingtone(peer, null)
        store.setHideActivity(peer, false)
        store.setTint(peer, null)
        store.setHideTyping(peer, false)
        store.setRestricted(peer, false)
        Nav.open = null
        Log.i(tag, "CHAT_INFO_CLEAN muted=${store.isMuted(peer)} ringtone=${store.ringtone(peer)} hidden=${store.isHiddenFrom(peer)}")
    }

    private fun open() {
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            assertTrue("دخول QA", c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        rule.setContent { WanasTheme { WanasDirection { ChatInfoIdScreen(client = c, onBack = {}, arg = peer) } } }
        rule.waitForIdle()
        val deadline = System.currentTimeMillis() + 30_000
        while (System.currentTimeMillis() < deadline &&
            rule.onAllNodes(hasContentDescription("حضوري", substring = true)).fetchSemanticsNodes().isEmpty()
        ) {
            rule.waitForIdle()
            Thread.sleep(400)
        }
    }

    @Test
    fun theQuickActionsRouteAndSave() {
        val routes = mutableListOf<String>()
        Nav.open = { routes.add(it) }
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            assertTrue("دخول QA", c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        // الكتم بقى على السيرفر، فلازم peer حقيقي موجود في محادثات QA
        val real = runCatching { c.conversations().firstOrNull()?.peerId }.getOrNull()
        assertTrue("لازم محادثة حقيقية على حساب QA", real != null)
        serverPeer = real
        rule.setContent { WanasTheme { WanasDirection { ChatInfoIdScreen(client = c, onBack = {}, arg = real) } } }
        rule.waitForIdle()
        val deadline = System.currentTimeMillis() + 30_000
        while (System.currentTimeMillis() < deadline &&
            rule.onAllNodes(hasContentDescription("حضوري", substring = true)).fetchSemanticsNodes().isEmpty()
        ) {
            rule.waitForIdle()
            Thread.sleep(400)
        }

        rule.onNode(hasContentDescription("اتصل بيه مكالمة صوت")).performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNode(hasContentDescription("اتصل بيه فيديو")).performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNode(hasContentDescription("كتم المحادثة")).performScrollTo().performClick()
        rule.waitForIdle()
        var onServer = false
        val muteDeadline = System.currentTimeMillis() + 20_000
        while (System.currentTimeMillis() < muteDeadline) {
            rule.waitForIdle()
            onServer = c.mutedPeers().contains(real)
            if (onServer) break
            Thread.sleep(500)
        }
        val mutedLabel = rule.onAllNodes(hasText("مكتوم")).fetchSemanticsNodes().size
        Log.i(tag, "CHAT_INFO_ACTION routes=${routes.joinToString(",")} server_muted=$onServer label=$mutedLabel")
        assertEquals("زر المكالمة بيفتح راوت الصوت", "/voice-call/" + real, routes.getOrNull(0))
        assertEquals("زر الفيديو بيفتح راوت الفيديو", "/call/" + real, routes.getOrNull(1))
        assertTrue("الكتم بقى صف في muted_users على السيرفر", onServer)
        assertTrue("النص بقى «مكتوم»", mutedLabel == 1)
        Log.i(tag, "CHAT_INFO_ACTION ok=true call=1 video=1 mute=1 server=1")
    }

    /** «اكتم لمدة»: بيتكتب على صف الكتم في السيرفر، و«لحد ما أفتح» بيرجّعه null. */
    @Test
    fun theMuteDurationWritesMutedUntilOnTheServer() {
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            assertTrue("دخول QA", c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val found = runCatching { c.conversations().firstOrNull()?.peerId }.getOrNull()
        assertTrue("لازم محادثة حقيقية على حساب QA", found != null)
        val real: String = found ?: ""
        serverPeer = real
        // لازم صف كتم موجود الأول عشان الـPATCH يلاقيه
        assertTrue("كتم أول", c.muteUser(real))

        rule.setContent { WanasTheme { WanasDirection { ChatInfoIdScreen(client = c, onBack = {}, arg = real) } } }
        val deadline = System.currentTimeMillis() + 30_000
        while (System.currentTimeMillis() < deadline &&
            rule.onAllNodes(hasContentDescription("اكتم لمدة ساعة")).fetchSemanticsNodes().isEmpty()
        ) {
            rule.waitForIdle()
            Thread.sleep(400)
        }
        rule.onNode(hasContentDescription("اكتم لمدة ساعة")).performScrollTo().performClick()
        var until: String? = null
        val d1 = System.currentTimeMillis() + 20_000
        while (System.currentTimeMillis() < d1) {
            rule.waitForIdle()
            until = c.muteUntil(real)
            if (until != null) break
            Thread.sleep(500)
        }
        Log.i(tag, "CHAT_INFO_MUTE_UNTIL hour=$until")
        assertTrue("«ساعة» لازم تكتب muted_until", until != null)

        rule.onNode(hasContentDescription("اكتم لحد ما أفتح")).performScrollTo().performClick()
        var cleared = false
        val d2 = System.currentTimeMillis() + 20_000
        while (System.currentTimeMillis() < d2) {
            rule.waitForIdle()
            cleared = c.muteUntil(real) == null
            if (cleared) break
            Thread.sleep(500)
        }
        Log.i(tag, "CHAT_INFO_MUTE_UNTIL cleared=$cleared")
        assertTrue("«لحد ما أفتح» بيرجّع muted_until = null", cleared)
        Log.i(tag, "CHAT_INFO_MUTE_UNTIL ok=true hour=1 cleared=1")
    }

    @Test
    fun theRingtoneCyclesThroughTheRnListAndSaves() {
        open()
        val before = rule.onAllNodes(hasContentDescription("نغمة الرنين")).fetchSemanticsNodes().size
        rule.onNode(hasContentDescription("نغمة الرنين")).performScrollTo().performClick()
        rule.waitForIdle()
        val first = store.ringtone(peer)
        rule.onNode(hasContentDescription("نغمة الرنين")).performScrollTo().performClick()
        rule.waitForIdle()
        val second = store.ringtone(peer)
        Log.i(tag, "CHAT_INFO_RINGTONE row=$before first=$first second=$second")
        assertTrue("صف النغمة موجود", before == 1)
        assertNotNull("الضغطة بتحفظ نغمة", first)
        assertTrue("الضغطة التانية بتغيّر النغمة", first != second)
        assertTrue(
            "النغمة من نفس مفاتيح RN",
            listOf("ring", "abkani", "adaamo", "mobhir", "wrood", "wansatni").contains(first),
        )
        Log.i(tag, "CHAT_INFO_RINGTONE ok=true label=1 saved=1")
    }

    /** «تلوين»: بيتحفظ على المحادثة، والخلفية بقت بتقرا منه بنفس شفافية RN. */
    /** الخصوصية: المفاتيح بتتحفظ، و«تقييد» بيطبّق الباقة زي RN، والقرار اللي المحادثة بتقراه صح. */
    /** شريحة «المثبتة» بتفتح قايمة الرسائل المثبتة. */
    @Test
    fun thePinnedChipOpensThePinnedList() {
        open()
        // «الرسائل المثبتة» موجودة مرتين: شريحة سريعة وصف — الشريحة بس هي اللي نصّها «المثبتة»
        rule.onNode(hasContentDescription("الرسائل المثبتة") and hasText("المثبتة")).performScrollTo().performClick()
        rule.waitForIdle()
        val pinned = rule.onAllNodes(hasContentDescription("قايمة الرسائل المثبتة")).fetchSemanticsNodes().size
        Log.i(tag, "CHAT_INFO_PINNED section=$pinned")
        assertTrue("شريحة «المثبتة» بتفتح قايمة المثبتة", pinned == 1)
        Log.i(tag, "CHAT_INFO_PINNED ok=true pinned=1")
    }

    /** مفتاح «قفل المحادثة بالبصمة» بيقلب الحالة في المخزن المحلي. */
    @Test
    fun theLockToggleFlipsTheLocalLock() {
        open()
        val lockStore = app.wanas.data.ChatLockStore(ctx.applicationContext)
        val before = lockStore.isLocked(peer)
        rule.onNode(hasContentDescription("قفل المحادثة بالبصمة")).performScrollTo().performClick()
        rule.waitForIdle()
        val after = lockStore.isLocked(peer)
        lockStore.setLocked(peer, false)
        Log.i(tag, "CHAT_INFO_LOCK before=$before after=$after")
        assertTrue("مفتاح القفل بيقلب الحالة", after != before)
        Log.i(tag, "CHAT_INFO_LOCK ok=true toggled=1")
    }

    @Test
    fun thePrivacyTogglesAndTheRestrictedPreset() {
        open()
        // إخفاء الكتابة
        rule.onNode(hasContentDescription("إخفاء الكتابة")).performScrollTo().performClick()
        rule.waitForIdle()
        val ht = store.hideTyping(peer)
        // إشعار القراءة
        rule.onNode(hasContentDescription("إشعار القراءة")).performScrollTo().performClick()
        rule.waitForIdle()
        val rr = store.readReceipts(peer)
        // تقييد = الباقة كلها
        rule.onNode(hasContentDescription("تقييد")).performScrollTo().performClick()
        rule.waitForIdle()
        val restr = store.restricted(peer)
        val hideAct = store.isHiddenFrom(peer)
        val htAfter = store.hideTyping(peer)
        val rrAfter = store.readReceipts(peer)

        Log.i(tag, "CHAT_INFO_PRIVACY hide_typing=$ht receipts=$rr restricted=$restr hide_activity=$hideAct after_ht=$htAfter after_rr=$rrAfter")
        assertTrue("إخفاء الكتابة اتحفظ", ht)
        assertTrue("إشعار القراءة اتقفل", rr == false)
        assertTrue("تقييد اتحفظ", restr)
        assertTrue("تقييد بيخفي النشاط كمان", hideAct)
        assertTrue("تقييد بيخفي الكتابة كمان", htAfter)
        assertTrue("تقييد بيقفل إشعار القراءة كمان", rrAfter == false)

        // القرار اللي شاشة المحادثة بتستخدمه
        assertTrue("إخفاء الكتابة = مفيش إشارة", !app.wanas.ui.shouldSendTyping(false, true))
        assertTrue("العام لوحده بيكفي", !app.wanas.ui.shouldSendTyping(true, false))
        assertTrue("من غير إخفاء = الإشارة بتتبعت", app.wanas.ui.shouldSendTyping(false, false))
        assertTrue("إشعار القراءة بيتقفل بتفضيل المحادثة", !app.wanas.ui.shouldMarkRead(true, false))
        assertTrue("ويفضل شغال بالعام لو مفيش تفضيل", app.wanas.ui.shouldMarkRead(true, null))
        Log.i(tag, "CHAT_INFO_PRIVACY ok=true hide_typing=1 read_receipts=1 restricted=1")
    }

    /**
     * «ونسة جماعية معاه»: بيانات الشلّة والدعوة بنفس قيم RN.
     * الشلّة الحقيقية مش بتتعمل هنا عن قصد — إنشاء شلّة على حساب QA بيسيب بيانات مالهاش تنظيف
     * من العميل، فالمقاس هو اللي بيتبعت للسيرفر بالحرف.
     */
    @Test
    fun theGroupChatPayloadMatchesRn() {
        val plan = app.wanas.ui.pkg_b.squadForChatPayload("سالم العتيبي")
        val rows = app.wanas.data.squadInviteRows("squad-1", "me-uid", listOf("peer-1"))
        val row = rows.getJSONObject(0)
        Log.i(tag, "CHAT_INFO_GROUP name=${plan.name} emoji=${plan.emoji} theme=${plan.theme} max=${plan.max} rows=${rows.length()}")
        assertEquals("اسم الشلّة زي RN", "ونسة مع سالم العتيبي", plan.name)
        assertEquals("إيموجي RN", "💬", plan.emoji)
        assertEquals("ثيم RN", "masri", plan.theme)
        assertEquals("الحد الأقصى زي RN", 20, plan.max)
        assertEquals("صف دعوة واحد", 1, rows.length())
        assertEquals("squad_id", "squad-1", row.optString("squad_id"))
        assertEquals("inviter_id", "me-uid", row.optString("inviter_id"))
        assertEquals("invitee_id", "peer-1", row.optString("invitee_id"))
        assertEquals("الحالة pending زي RN", "pending", row.optString("status"))
        Log.i(tag, "CHAT_INFO_GROUP ok=true name=1 emoji=1 theme=1 invite_rows=1")
    }

    @Test
    fun theTintSavesAndDrivesTheChatBackground() {
        open()
        val noneBefore = rule.onAllNodes(hasContentDescription("بدون لون", substring = true)).fetchSemanticsNodes().size
        rule.onNode(hasContentDescription("لون #4FC3C7", substring = true)).performScrollTo().performClick()
        rule.waitForIdle()
        val saved = store.tint(peer)
        Log.i(tag, "CHAT_INFO_TINT none_row=" + noneBefore + " saved=" + saved)
        assertTrue("خيار «بدون لون» موجود", noneBefore == 1)
        assertEquals("اللون اتحفظ", "#4FC3C7", saved)

        val tinted = app.wanas.ui.tintBackground(saved)
        val cleared = app.wanas.ui.tintBackground(null)
        Log.i(tag, "CHAT_INFO_TINT alpha=" + (tinted?.alpha ?: -1f) + " cleared=" + (cleared == null))
        assertTrue("اللون بيرسم خلفية بشفافية ١٢٪ (0x1F)", tinted != null && Math.abs(tinted.alpha - 0.1216f) < 0.01f)
        assertTrue("«بدون لون» مفيش خلفية", cleared == null)

        rule.onNode(hasContentDescription("بدون لون", substring = true)).performScrollTo().performClick()
        rule.waitForIdle()
        assertTrue("الضغط على «بدون لون» بيمسح اللون", store.tint(peer) == null)
        Log.i(tag, "CHAT_INFO_TINT ok=true none=1 color=1 saved=1 cleared=1")
    }

    @Test
    fun thePresenceRowFeedsTheHideFromList() {
        open()
        rule.onNode(hasContentDescription("حضوري")).performScrollTo().performClick()
        rule.waitForIdle()
        val hidden = store.isHiddenFrom(peer)
        val label = rule.onAllNodes(hasText("حضوري: مقفول")).fetchSemanticsNodes().size
        Log.i(tag, "CHAT_INFO_PRESENCE hidden=$hidden label=$label list=${store.hiddenFrom().size}")
        assertTrue("الضغطة بتخفي حضوري مع الشخص ده", hidden)
        assertTrue("النص بقى «حضوري: مقفول»", label == 1)
        assertTrue("الشخص دخل قايمة hideFrom", store.hiddenFrom().contains(peer))
        Log.i(tag, "CHAT_INFO_PRESENCE ok=true label=1 saved=1")
        Log.i(tag, "PRESENCE_HIDE_FROM ok=true peers=" + store.hiddenFrom().size)
    }
}
