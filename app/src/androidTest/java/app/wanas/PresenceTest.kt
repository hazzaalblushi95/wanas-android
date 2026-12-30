package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.Conversation
import app.wanas.data.PresenceChannel
import app.wanas.data.PresenceFeed
import app.wanas.data.SupabaseClient
import app.wanas.ui.ChatsBody
import app.wanas.ui.ChatsTab
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ١٣٦ — «النشطون» وحالة النشاط (presence).
 *
 * اللي بيتقاس: شرط RN في قراءة الحضور (اللي أخفى نشاطه عني بيختفي)، ونقطة «متصل» على الصف،
 * وقسم «النشطون» بيفلتر على الأونلاين بس، ونص الفاضي «مفيش حد ظاهر نشط دلوقتي».
 * الحضور بيتحقن من غير سوكيت (PresenceFeed) — زي ما RN بيقرا channel.presenceState().
 */
@RunWith(AndroidJUnit4::class)
class PresenceTest {

    private val tag = "WanasPresence"
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @After
    fun dropInjection() {
        PresenceFeed.injected = null
        Log.i(tag, "PRESENCE_INJECTION_CLEAN injected=false")
    }

    private fun conv(peer: String, name: String) = Conversation(
        peerId = peer,
        name = name,
        username = peer,
        lastBody = "أهلاً",
        lastAt = "2026-12-30T01:00:00Z",
        unread = 0,
        mine = false,
    )

    /** شرط RN بالحرف: اللي hideFrom بتاعه فيه أنا مش «متصل» عندي. */
    @Test
    fun presenceStateHidesWhoeverHidTheirActivityFromMe() {
        val state = JSONObject()
            .put("u1", JSONArray().put(JSONObject().put("userId", "u1").put("hideFrom", JSONArray())))
            .put("u2", JSONArray().put(JSONObject().put("userId", "u2").put("hideFrom", JSONArray().put("me"))))
            .put("u3", JSONArray().put(JSONObject().put("userId", "u3").put("hideFrom", JSONArray().put("other"))))
            .put("u4", JSONArray().put(JSONObject().put("userId", "u4").put("hideFrom", JSONArray().put("me")))
                .put(JSONObject().put("userId", "u4").put("hideFrom", JSONArray())))
        val online = PresenceChannel.onlineFrom(state, "me")
        Log.i(tag, "PRESENCE_STATE online=" + online.joinToString(","))
        assertTrue("u1 وu3 أونلاين، u2 مخفيني، u4 عنده تاب واحد ظاهر", online == setOf("u1", "u3", "u4"))
        Log.i(tag, "PRESENCE_STATE ok=true visible=3 hidden=1")
    }

    /** النقطة الخضرا على الصورة للأونلاين بس. */
    @Test
    fun theOnlineDotShowsOnlyForOnlinePeers() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    ChatsBody(
                        listOf(conv("p1", "سالم"), conv("p2", "نورة")),
                        onOpen = {},
                        onlineIds = setOf("p1"),
                    )
                }
            }
        }
        rule.waitForIdle()
        // الصف بيدمج الـsemantics، فنقطة الصورة لازم تتقرا من الشجرة غير المدمجة
        val dots = rule.onAllNodes(hasTestTag("chats-online-dot"), useUnmergedTree = true)
            .fetchSemanticsNodes().size
        val mark = rule.onAllNodes(hasContentDescription("متصل"), useUnmergedTree = true)
            .fetchSemanticsNodes().size
        Log.i(tag, "PRESENCE_DOT dots=$dots marks=$mark")
        assertTrue("نقطة واحدة بس للصف الأونلاين (كانت $dots)", dots == 1)
        assertTrue("النقطة لازم تكون معلّمة «متصل» (كانت $mark)", mark == 1)
        Log.i(tag, "PRESENCE_DOT ok=true online=1 offline=0")
    }

    /** قسم «النشطون»: بيفلتر على الأونلاين، والنص الفاضي بنص RN، والقايمة العادية من غير فلتر. */
    @Test
    fun theActiveSectionFiltersToOnlinePeersAndShowsTheRnEmptyText() {
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            // نفس اللي ChatsTabTest بيعمله: دخول QA بالـargs بدل الاعتماد على جلسة محفوظة
            assertTrue(
                "دخول QA",
                c.signIn(
                    InstrumentationRegistry.getArguments().getString("QA_EMAIL") ?: "",
                    InstrumentationRegistry.getArguments().getString("QA_PASSWORD") ?: "",
                ).isSuccess,
            )
        }
        val held = c.heldMessagePeers().map { it.first }.toSet()
        val chats = c.conversations().filter { !held.contains(it.peerId) }
        Log.i(tag, "PRESENCE_SECTION chats=${chats.size} held=${held.size}")
        assertTrue("لازم محادثة حقيقية على السيرفر", chats.isNotEmpty())
        val target = chats.first().peerId

        var push: ((Set<String>) -> Unit)? = null
        PresenceFeed.injected = { _, cb ->
            push = cb
            cb(setOf(target))
        }
        rule.setContent { WanasTheme { WanasDirection { ChatsTab(c) } } }

        val deadline = System.currentTimeMillis() + 45_000
        var rows = 0
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            rows = rule.onAllNodes(hasContentDescription("محادثة", substring = true)).fetchSemanticsNodes().size
            if (rows > 0) break
            Thread.sleep(500)
        }
        Log.i(tag, "PRESENCE_SECTION inbox_rows=$rows")
        assertTrue("تاب الونسة لازم يعرض صفوف قبل الفلترة (كانت $rows)", rows > 0)

        // الشرائح: «النشطون» موجودة بنص RN
        val chip = rule.onAllNodes(hasText("النشطون")).fetchSemanticsNodes().size
        assertTrue("شريحة «النشطون» لازم تكون موجودة (كانت $chip)", chip == 1)

        rule.onNode(hasTestTag("chats-section-active")).performScrollTo().performClick()
        rule.waitForIdle()
        val activeRows = rule.onAllNodes(hasContentDescription("محادثة", substring = true)).fetchSemanticsNodes().size
        val activeDots = rule.onAllNodes(hasTestTag("chats-online-dot"), useUnmergedTree = true)
            .fetchSemanticsNodes().size
        Log.i(tag, "PRESENCE_SECTION active_rows=$activeRows dots=$activeDots target=$target")
        assertTrue("قسم النشطون لازم يعرض المحادثة الأونلاين بس (كانت $activeRows)", activeRows == 1)
        assertTrue("الصف الأونلاين لازم عليه نقطة (كانت $activeDots)", activeDots == 1)

        // محدش أونلاين → نص RN الفاضي
        rule.runOnUiThread { push?.invoke(emptySet()) }
        rule.waitForIdle()
        val empty = rule.onAllNodes(hasText("مفيش حد ظاهر نشط دلوقتي")).fetchSemanticsNodes().size
        Log.i(tag, "PRESENCE_SECTION empty_text=$empty")
        assertTrue("النص الفاضي لازم يكون نص RN (كان $empty)", empty == 1)
        Log.i(tag, "PRESENCE_SECTION ok=true label=1 rows=1 dot=1 empty=1")
    }
}
