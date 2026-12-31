package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.AttachmentBag
import app.wanas.data.ScheduledStore
import app.wanas.data.SupabaseClient
import app.wanas.ui.ChatScreen
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٥٦ (رسائل مجدولة): خيارات الموعد ونصّها وتأكيد الحفظ — كلها من RN بالحرف.
 *
 * المرجع: `components/attachment-bag.tsx` (خيارات 1 · 10 · 60 · 1440 ونصوصها وسطر التوضيح)
 * و`app/chat/[id].tsx` (`setToast` بعد الحفظ). الفيكستشر `attachment_bag_rn.json` بيتولّد من
 * الملفين بـ`scripts/gen_attachment_bag_fixture.py`.
 *
 * البيانات اللي بتتلمس: SharedPreferences المحلية `wanas.scheduled` على المحاكي بس —
 * وكل صف بيتكتب هنا بيتشال في @After. مفيش أي إرسال ولا كتابة على Supabase.
 */
@RunWith(AndroidJUnit4::class)
class ScheduledMessagesTest {

    private val tag = "WanasScheduled"
    private val peer = "2b1f6d3a-1111-4c2b-9a77-0000000000d2"
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val store get() = ScheduledStore(ctx.applicationContext)
    private var touched = mutableListOf<String>()

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun rn(): JSONObject =
        JSONObject(InstrumentationRegistry.getInstrumentation().context.assets.open("attachment_bag_rn.json").bufferedReader().use { it.readText() })

    @After
    fun cleanQueue() {
        touched.forEach { store.remove(it) }
        // دفاعي: أي صف سايب على الـpeer الاختباري (من ران وقع في النص) بيتشال كمان
        store.all().filter { it.peerId == peer }.forEach { store.remove(it.id) }
        val left = store.all().count { it.peerId == peer }
        Log.i(tag, "SCHEDULED_CLEAN removed=${touched.size} left_for_peer=$left")
        assertTrue("الطابور اتفضّى", left == 0)
    }

    /** الخيارات نفسها وبنفس النصوص — والفيكستشر جاي من RN مش من الكود. */
    @Test
    fun theScheduleOptionsAndLabelsMatchRn() {
        val rn = rn()
        val minutes = rn.getJSONArray("scheduledMinutes")
        val labels = rn.getJSONObject("scheduledLabels")
        assertEquals("عدد خيارات الموعد زي RN", minutes.length(), AttachmentBag.SCHEDULED_MINUTES.size)
        for (i in 0 until minutes.length()) {
            val m = minutes.getInt(i)
            assertEquals("قيمة الخيار $i زي RN", m, AttachmentBag.SCHEDULED_MINUTES[i])
            assertEquals("نص الخيار $m زي RN", labels.getString(m.toString()), AttachmentBag.scheduledLabel(m))
        }
        assertEquals("سطر توضيح الموعد زي RN", rn.getString("scheduledHint"), AttachmentBag.SCHEDULED_HINT)
        Log.i(tag, "SCHEDULED_PRESETS ok=true presets=${minutes.length()} labels=${labels.length()} hint=1")
    }

    /** تأكيد الحفظ: نفس نص RN، والتاريخ والوقت بنفس ترتيب RN وبأرقام لاتينية (زي -nu-latn). */
    @Test
    fun theQueuedNoteMatchesRn() {
        val rn = rn()
        val prefix = rn.getString("scheduledQueuedToast")
        val at = java.time.ZonedDateTime.now().plusMinutes(1440).withSecond(0).withNano(0)
        val note = ScheduledStore.queuedNote(at.toInstant().toEpochMilli())
        // التوقع مبني من حقول التاريخ نفسها، مش من نفس المنسّق اللي الكود بيستخدمه
        val expect = prefix + at.dayOfMonth + "/" + at.monthValue + "/" + at.year + " " +
            String.format(java.util.Locale.US, "%02d:%02d", at.hour, at.minute)
        Log.i(tag, "SCHEDULED_NOTE note=$note expect=$expect")
        assertTrue("التأكيد بيبدأ بنص RN", note.startsWith(prefix))
        assertEquals("التاريخ والوقت زي ترتيب RN", expect, note)
        assertTrue("مفيش أرقام عربية في التأكيد (RN بـ-nu-latn)", note.substring(prefix.length).none { it in '٠'..'٩' })
        Log.i(tag, "SCHEDULED_NOTE ok=true prefix=1 format=1")
    }

    /** الطابور: الصف اللي وقته جاي بيتسلّم، واللي لسه وقته مجاش ما بيتسلّمش. */
    @Test
    fun theStoreHandsOverOnlyDueItems() {
        val now = System.currentTimeMillis()
        val due = store.add(peer, "جاهزة", now - 1_000)
        val later = store.add(peer, "لسه", now + 3_600_000)
        touched.add(due.id)
        touched.add(later.id)
        val handed = store.due(now).filter { it.peerId == peer }.map { it.id }
        Log.i(tag, "SCHEDULED_STORE due=${handed.size} ids=$handed")
        assertTrue("اللي وقته عدّى اتسلّم", handed.contains(due.id))
        assertTrue("اللي وقته مجاش ما اتسلّمش", !handed.contains(later.id))
        store.remove(due.id)
        assertTrue("بعد الإرسال بيتشال من الطابور", store.all().none { it.id == due.id })
        Log.i(tag, "SCHEDULED_STORE ok=true due=1 future=1 removed=1")
    }

    /** الشيت اللي بيفتح من ⏰ في الكومپرسور: نفس الخيارات الأربعة بسطر التوضيح. */
    @Test
    fun theComposerScheduleSheetShowsTheRnOptions() {
        // نفس هارنس AttachmentBagTest: شاشة المحادثة بتترسم بكلينت عادي من غير جلسة
        val c = SupabaseClient(ctx)
        rule.setContent {
            WanasTheme { WanasDirection { ChatScreen(client = c, peerId = peer, peerName = "اختبار", onBack = {}) } }
        }
        rule.waitForIdle()
        rule.onAllNodes(hasContentDescription("خانة الرسالة") and hasSetTextAction())[0].performTextInput("رسالة مجدولة للاختبار")
        rule.waitForIdle()
        rule.onAllNodesWithContentDescription("جدولة الرسالة")[0].performClick()
        rule.waitForIdle()

        val labels = rn().getJSONObject("scheduledLabels")
        var found = 0
        labels.keys().forEach { m ->
            val label = labels.getString(m)
            val n = rule.onAllNodesWithContentDescription(label).fetchSemanticsNodes().size
            if (n == 1) found++ else Log.i(tag, "SCHEDULED_SHEET missing=$label n=$n")
        }
        val hint = rule.onAllNodesWithText(AttachmentBag.SCHEDULED_HINT).fetchSemanticsNodes().size
        Log.i(tag, "SCHEDULED_SHEET labels=$found hint=$hint")
        assertEquals("الأربعة خيارات ظاهرة بنصوص RN", 4, found)
        assertEquals("سطر التوضيح ظاهر", 1, hint)

        // اختيار «بكرة» بيدخل الطابور ويطلّع تأكيد الحفظ بنص RN
        rule.onAllNodesWithContentDescription(labels.getString("1440"))[0].performClick()
        rule.waitForIdle()
        val mine = store.all().filter { it.peerId == peer }
        mine.forEach { touched.add(it.id) }
        val noteNodes = rule.onAllNodes(hasContentDescription("تأكيد الجدولة")).fetchSemanticsNodes().size
        val noteWithRnPrefix = rule.onAllNodes(
            hasContentDescription("تأكيد الجدولة") and hasText(ScheduledStore.QUEUED_PREFIX, substring = true),
        ).fetchSemanticsNodes().size
        Log.i(tag, "SCHEDULED_SHEET queued=${mine.size} note_nodes=$noteNodes note_rn_prefix=$noteWithRnPrefix")
        assertEquals("صف واحد دخل الطابور", 1, mine.size)
        val ahead = mine.first().atMillis - System.currentTimeMillis()
        assertTrue("«بكرة» = ٢٤ ساعة قدّام", ahead > 23 * 3_600_000L && ahead <= 24 * 3_600_000L)
        assertEquals("تأكيد الحفظ ظاهر مرة واحدة", 1, noteNodes)
        assertTrue("التأكيد بنص RN", noteWithRnPrefix == 1)
        val closed = runCatching {
            rule.waitUntil(8_000) { rule.onAllNodes(hasText(AttachmentBag.SCHEDULED_HINT)).fetchSemanticsNodes().isEmpty() }
            true
        }.getOrDefault(false)
        assertTrue("الشيت اتقفل بعد الاختيار", closed)
        Log.i(tag, "SCHEDULED_SHEET ok=true labels=4 hint=1 queued=1 note=1")
    }
}
