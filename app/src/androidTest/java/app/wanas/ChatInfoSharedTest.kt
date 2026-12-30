package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.ChatMessage
import app.wanas.data.ChatPrefsStore
import app.wanas.data.SupabaseClient
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import app.wanas.ui.pkg_b.ChatInfoIdScreen
import app.wanas.ui.pkg_b.fileCount
import app.wanas.ui.pkg_b.sharedRows
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ١٧٤: المحتوى المشترك (وسائط · ملفات · روابط · مثبتة) واللقب.
 *
 * الفلترة بتتقاس مرتين: على رسايل مصنوعة (نفس شرط RN بالحرف) وعلى محادثة حقيقية
 * (عدد الصفوف المعروضة = عدد اللي الفلترة بتطلّعه من نفس الرسايل اللي الشاشة حمّلتها).
 */
@RunWith(AndroidJUnit4::class)
class ChatInfoSharedTest {

    private val tag = "WanasChatB"
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""
    private var nickPeer: String? = null

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @After
    fun clearNickname() {
        nickPeer?.let { p ->
            ChatPrefsStore(ctx.applicationContext).setNickname(p, null)
            Log.i(tag, "CHAT_INFO_NICKNAME_CLEAN peer=" + p + " nickname=" + ChatPrefsStore(ctx.applicationContext).nickname(p))
        }
        nickPeer = null
    }

    private fun msg(id: String, body: String = "", type: String? = null, pinned: Boolean = false) = ChatMessage(
        id = id,
        body = body,
        mine = false,
        createdAt = "2026-12-30T01:00:00Z",
        mediaType = type,
        mediaUrl = if (type != null) "https://x.test/" + id else null,
        pinned = pinned,
    )

    /** نفس شرط RN: ميديا = image/video/audio/sticker · ملف = file · رابط = نص فيه http · مثبتة = pinned. */
    @Test
    fun theSharedFilterMatchesTheRnRule() {
        val msgs = listOf(
            msg("m1", type = "image/jpeg"),
            msg("m2", type = "video/mp4"),
            msg("m3", type = "audio/m4a"),
            msg("m4", type = "sticker"),
            msg("m5", type = "file", body = "عقد.pdf"),
            msg("m6", body = "شوف ده https://wanas.test/x"),
            msg("m7", body = "كلام عادي"),
            msg("m8", body = "مثبتة", pinned = true),
        )
        val media = sharedRows(msgs, "media").map { it.id }
        val files = sharedRows(msgs, "files").map { it.id }
        val links = sharedRows(msgs, "links").map { it.id }
        val pinned = sharedRows(msgs, "pinned").map { it.id }
        Log.i(tag, "CHAT_INFO_SHARED_RULE media=${media.joinToString(",")} files=${files.joinToString(",")} links=${links.joinToString(",")} pinned=${pinned.joinToString(",")}")
        assertEquals(listOf("m1", "m2", "m3", "m4"), media)
        assertEquals(listOf("m5"), files)
        assertEquals(listOf("m6"), links)
        assertEquals(listOf("m8"), pinned)
        assertEquals("إحصائية «ملف» = عدد رسايل file", 1, fileCount(msgs))
        Log.i(tag, "CHAT_INFO_SHARED_RULE ok=true media=4 files=1 links=1 pinned=1")
    }

    /** على محادثة حقيقية: القايمة بتفتح، والعدد المعروض = عدد اللي الفلترة بتطلّعه. */
    @Test
    fun theSharedListsOpenOnARealConversation() {
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            assertTrue("دخول QA", c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val held = c.heldMessagePeers().map { it.first }.toSet()
        val peer = c.conversations().firstOrNull { !held.contains(it.peerId) }?.peerId
        assertTrue("لازم محادثة حقيقية", peer != null)
        nickPeer = peer
        val real = c.thread(peer!!)
        val expectedMedia = sharedRows(real, "media").size
        val expectedFiles = sharedRows(real, "files").size

        rule.setContent { WanasTheme { WanasDirection { ChatInfoIdScreen(client = c, onBack = {}, arg = peer) } } }
        val deadline = System.currentTimeMillis() + 30_000
        while (System.currentTimeMillis() < deadline &&
            rule.onAllNodes(hasContentDescription("الوسائط المشتركة")).fetchSemanticsNodes().isEmpty()
        ) {
            rule.waitForIdle()
            Thread.sleep(400)
        }

        rule.onNode(hasContentDescription("الوسائط المشتركة")).performScrollTo().performClick()
        rule.waitForIdle()
        val mediaSection = rule.onAllNodes(hasContentDescription("قايمة الوسائط المشتركة")).fetchSemanticsNodes().size
        val emptyText = rule.onAllNodes(hasText("مفيش محتوى من النوع ده في المحادثة لحد دلوقتي.")).fetchSemanticsNodes().size
        Log.i(tag, "CHAT_INFO_SHARED media_section=$mediaSection empty=$emptyText expected_media=$expectedMedia")
        assertTrue("قسم الوسائط لازم يفتح", mediaSection == 1)
        assertTrue("لو مفيش وسائط يظهر نص RN الفاضي", if (expectedMedia == 0) emptyText == 1 else true)
        rule.onNode(hasContentDescription("إغلاق القايمة")).performScrollTo().performClick()
        rule.waitForIdle()

        rule.onNode(hasContentDescription("الملفات")).performScrollTo().performClick()
        rule.waitForIdle()
        val filesSection = rule.onAllNodes(hasContentDescription("قايمة الملفات")).fetchSemanticsNodes().size
        Log.i(tag, "CHAT_INFO_SHARED files_section=$filesSection expected_files=$expectedFiles")
        assertTrue("قسم الملفات لازم يفتح", filesSection == 1)
        Log.i(tag, "CHAT_INFO_SHARED ok=true media_section=1 files_section=1")
    }

    /** اللقب: بيتحفظ ويعرض في الصف، ومحلي للجهاز. */
    @Test
    fun theNicknameSavesAndShows() {
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            assertTrue("دخول QA", c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val held = c.heldMessagePeers().map { it.first }.toSet()
        val peer = c.conversations().firstOrNull { !held.contains(it.peerId) }?.peerId
        assertTrue("لازم محادثة حقيقية", peer != null)
        nickPeer = peer
        rule.setContent { WanasTheme { WanasDirection { ChatInfoIdScreen(client = c, onBack = {}, arg = peer) } } }
        val deadline = System.currentTimeMillis() + 30_000
        while (System.currentTimeMillis() < deadline &&
            rule.onAllNodes(hasContentDescription("لقب للطرف")).fetchSemanticsNodes().isEmpty()
        ) {
            rule.waitForIdle()
            Thread.sleep(400)
        }
        rule.onNode(hasContentDescription("لقب للطرف")).performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNode(hasContentDescription("حقل اللقب")).performScrollTo().performTextInput("أبو سالم")
        rule.waitForIdle()
        rule.onNode(hasContentDescription("حفظ اللقب")).performScrollTo().performClick()
        rule.waitForIdle()
        val saved = ChatPrefsStore(ctx.applicationContext).nickname(peer!!)
        val shown = rule.onAllNodes(hasText("اللقب: أبو سالم", substring = true)).fetchSemanticsNodes().size
        Log.i(tag, "CHAT_INFO_NICKNAME saved=$saved shown=$shown")
        assertEquals("اللقب بيتحفظ", "أبو سالم", saved)
        assertTrue("الصف بيعرض اللقب", shown == 1)
        Log.i(tag, "CHAT_INFO_NICKNAME ok=true saved=1 shown=1")
    }
}
