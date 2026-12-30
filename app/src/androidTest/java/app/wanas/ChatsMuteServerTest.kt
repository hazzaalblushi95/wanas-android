package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.ChatPrefsStore
import app.wanas.data.Conversation
import app.wanas.data.SupabaseClient
import app.wanas.ui.ChatsTab
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ١٣٦ (شيت المحادثة): الكتم بقى صف في `muted_users` على السيرفر زي RN، مش تفضيل محلي.
 *
 * الضغط المطول على محادثة حقيقية → «كتم المحادثة» → لازم الصف يظهر على السيرفر،
 * وبعدها «إلغاء كتم المحادثة» → الصف يتمسح. التنضيف مضمون في @After بحذف الصف وقراءته.
 */
@RunWith(AndroidJUnit4::class)
class ChatsMuteServerTest {

    private val tag = "WanasChatsTab"
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""
    private var peer: String? = null

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @After
    fun unmuteAnythingIMuted() {
        peer?.let { p ->
            val c = SupabaseClient(ctx)
            val ok = c.unmuteUser(p)
            val still = c.mutedPeers().contains(p)
            ChatPrefsStore(ctx.applicationContext).setMuted(p, false)
            Log.i(tag, "CHATS_MUTE_CLEAN ok=" + ok + " still_muted=" + still + " peer=" + p)
        }
        peer = null
    }

    @Test
    fun mutingFromTheChatsSheetWritesTheServerRow() {
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            assertTrue("دخول QA", c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val held = c.heldMessagePeers().map { it.first }.toSet()
        val chats = c.conversations().filter { !held.contains(it.peerId) }
        assertTrue("لازم محادثة حقيقية على حساب QA", chats.isNotEmpty())
        val target: Conversation = chats.first()
        peer = target.peerId

        rule.setContent { WanasTheme { WanasDirection { ChatsTab(client = c) } } }
        val deadline = System.currentTimeMillis() + 45_000
        var rows = 0
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            rows = rule.onAllNodes(hasContentDescription("محادثة", substring = true)).fetchSemanticsNodes().size
            if (rows > 0) break
            Thread.sleep(500)
        }
        assertTrue("لازم صفوف ظاهرة (كانت $rows)", rows > 0)

        rule.onNode(hasContentDescription("محادثة " + target.name, substring = true))
            .performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNode(hasContentDescription("كتم المحادثة")).performClick()
        rule.waitForIdle()

        var onServer = false
        val muteDeadline = System.currentTimeMillis() + 25_000
        while (System.currentTimeMillis() < muteDeadline) {
            rule.waitForIdle()
            onServer = c.mutedPeers().contains(target.peerId)
            if (onServer) break
            Thread.sleep(500)
        }
        Log.i(tag, "CHATS_MUTE peer=" + target.peerId + " server=" + onServer)
        assertTrue("الكتم لازم يبقى صف في muted_users", onServer)

        // إلغاء الكتم من نفس الشيت
        rule.onNode(hasContentDescription("محادثة " + target.name, substring = true))
            .performTouchInput { longClick() }
        rule.waitForIdle()
        val unmuteLabel = rule.onAllNodes(hasText("إلغاء كتم المحادثة")).fetchSemanticsNodes().size
        assertTrue("الشيت لازم يقول «إلغاء كتم المحادثة» بعد الكتم", unmuteLabel == 1)
        rule.onNode(hasContentDescription("إلغاء كتم المحادثة")).performClick()
        rule.waitForIdle()
        var gone = false
        val unDeadline = System.currentTimeMillis() + 25_000
        while (System.currentTimeMillis() < unDeadline) {
            rule.waitForIdle()
            gone = !c.mutedPeers().contains(target.peerId)
            if (gone) break
            Thread.sleep(500)
        }
        Log.i(tag, "CHATS_MUTE peer=" + target.peerId + " removed=" + gone)
        assertTrue("إلغاء الكتم لازم يمسح الصف", gone)
        Log.i(tag, "CHATS_MUTE ok=true muted=1 removed=1 server=1")
    }
}
