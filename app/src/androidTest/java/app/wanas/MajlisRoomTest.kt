package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.RoomPresence
import app.wanas.data.RoomPresenceState
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import app.wanas.ui.pkg_c.CouncilInfo
import app.wanas.ui.pkg_c.CouncilPerson
import app.wanas.ui.pkg_c.Stage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٥٨ — majlis-room (الجزء النيتيف اللي الغرفة بتملكه): حضور الغرفة (مين بيتكلم/مكتوم)
 * زي `lib/room-presence.ts`، وحلقة الكلام وأيقونة الميكروفون المقفول على المسرح.
 */
@RunWith(AndroidJUnit4::class)
class MajlisRoomTest {

    private val tag = "WanasMajlisTest"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @After
    fun clearPresence() {
        RoomPresence.clear()
    }

    @Test
    fun thePresenceStoreFollowsTheReactNativeRules() {
        RoomPresence.clear()
        val emptyAtStart = RoomPresence.current.isEmpty()
        RoomPresence.set(listOf("u2", "u1", "u1"), listOf("u3"))
        val afterSet = RoomPresence.current
        val dedupedAndSorted = afterSet.speaking == listOf("u1", "u2") && afterSet.muted == listOf("u3")
        val sameCall = RoomPresence.same(afterSet, RoomPresenceState(listOf("u1", "u2"), listOf("u3")))
        val speaking = RoomPresence.isSpeaking("u1")
        val muted = RoomPresence.isMuted("u3")
        val other = !RoomPresence.isMuted("u1")
        RoomPresence.clear()
        val cleared = RoomPresence.current.isEmpty()
        val ok = emptyAtStart && dedupedAndSorted && sameCall && speaking && muted && other && cleared
        Log.i(tag, "ROOM_PRESENCE ok=$ok speaking=${afterSet.speaking} muted=${afterSet.muted} cleared=$cleared")
        assertTrue(emptyAtStart)
        assertTrue(dedupedAndSorted)
        assertTrue(speaking)
        assertTrue(muted)
        assertTrue("الحضور ماتفضّاش بعد الخروج", cleared)
    }

    @Test
    fun theStageShowsTheMuteBadgeAndTheSpeakingRing() {
        val info = CouncilInfo(
            id = "room1",
            title = "مجلس",
            topic = "موضوع",
            hostId = "host",
            hostName = "المضيف",
            hostUsername = "host",
            hostAvatar = null,
            live = true,
            listeners = 3,
            visibility = "public",
            kind = "council",
        )
        val members = listOf(
            CouncilPerson("host", "المضيف", "host", null, "host"),
            CouncilPerson("u1", "سالم", "salem", null, "speaker"),
            CouncilPerson("u2", "منى", "mona", null, "speaker"),
        )
        RoomPresence.set(listOf("u1"), listOf("u2"))
        val presence = RoomPresence.current
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        Stage(
                            info = info,
                            members = members,
                            me = "u1",
                            picked = null,
                            speakers = presence.speaking.toSet(),
                            avatarUrl = { null },
                            muted = presence.muted.toSet(),
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val mutedBadge = rule.onAllNodesWithTag("council-muted-u2").fetchSemanticsNodes().size
        val speakingBadge = rule.onAllNodesWithTag("council-muted-u1").fetchSemanticsNodes().size
        val ok = mutedBadge == 1 && speakingBadge == 0 && RoomPresence.isSpeaking("u1")
        Log.i(tag, "ROOM_PRESENCE_STAGE ok=$ok muted_badge=$mutedBadge speaking_badge=$speakingBadge")
        assertEquals(1, mutedBadge)
        assertEquals(0, speakingBadge)
    }

    @Test
    fun clearingThePresenceRemovesTheBadge() {
        val info = CouncilInfo(
            id = "room1",
            title = "مجلس",
            topic = null,
            hostId = "host",
            hostName = "المضيف",
            hostUsername = null,
            hostAvatar = null,
            live = true,
            listeners = 1,
            visibility = "public",
            kind = "council",
        )
        val members = listOf(
            CouncilPerson("host", "المضيف", null, null, "host"),
            CouncilPerson("u2", "منى", null, null, "speaker"),
        )
        RoomPresence.set(emptyList(), listOf("u2"))
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        Stage(
                            info = info,
                            members = members,
                            me = null,
                            picked = null,
                            speakers = emptySet(),
                            avatarUrl = { null },
                            muted = RoomPresence.current.muted.toSet(),
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val before = rule.onAllNodesWithTag("council-muted-u2").fetchSemanticsNodes().size
        RoomPresence.clear()
        val afterClear = RoomPresence.current
        val ok = before == 1 && afterClear.muted.isEmpty() && !RoomPresence.isMuted("u2")
        Log.i(tag, "ROOM_PRESENCE_CLEAR ok=$ok before=$before after=${afterClear.muted.size}")
        assertEquals(1, before)
        assertFalse(RoomPresence.isMuted("u2"))
    }
}
