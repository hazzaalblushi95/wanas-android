package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import app.wanas.ui.pkg_c.GuestFlags
import app.wanas.ui.pkg_c.GuestRow
import app.wanas.ui.pkg_c.LiveGuestsBar
import app.wanas.ui.pkg_c.LiveGuestsRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٥٥ — live-guests: ضيف واحد على الهواء، المشاهد بيطلب أو بيتدعى،
 * والمضيف بيقبل/بيكتم/بينهي. المكافئ لـ`components/live-guests.tsx`.
 */
@RunWith(AndroidJUnit4::class)
class LiveGuestsTest {

    private val tag = "WanasLiveGuestsTest"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val rows = listOf(
        GuestRow("u1", "requested", false),
        GuestRow("u2", "invited", false),
        GuestRow("u3", "live", true),
    )
    private val names = mapOf("u1" to "سالم", "u2" to "منى", "u3" to "خالد", "u9" to "هند")

    @Test
    fun theMineStateAndMuteFollowTheReactNativeRules() {
        val viewerRows = listOf(GuestRow("me", "requested", false))
        val liveRows = listOf(GuestRow("me", "live", true))
        val asked = LiveGuestsRules.mineState(viewerRows, "me", host = false)
        val live = LiveGuestsRules.mineState(liveRows, "me", host = false)
        val hostNone = LiveGuestsRules.mineState(liveRows, "me", host = true)
        val mutedLive = LiveGuestsRules.muted(liveRows, "me", host = false)
        val mutedRequested = LiveGuestsRules.muted(viewerRows, "me", host = false)
        val mutedHost = LiveGuestsRules.muted(liveRows, "me", host = true)
        val ok = asked == "requested" && live == "live" && hostNone == "none" &&
            mutedLive && !mutedRequested && !mutedHost
        Log.i(tag, "LIVE_GUEST_STATE ok=$ok asked=$asked live=$live host=$hostNone muted_live=$mutedLive")
        assertEquals("requested", asked)
        assertEquals("none", hostNone)
        assertTrue(mutedLive)
        assertFalse(mutedRequested)
    }

    @Test
    fun theListsSplitLikeTheDatabaseStatuses() {
        val live = LiveGuestsRules.liveGuest(rows)
        val reqs = LiveGuestsRules.requests(rows)
        val invited = LiveGuestsRules.invited(rows)
        val invitable = LiveGuestsRules.invitable(listOf("u1", "u3", "me", "u9"), rows, "me")
        val ok = live?.userId == "u3" && reqs.size == 1 && reqs[0].userId == "u1" &&
            invited.size == 1 && invited[0].userId == "u2" && invitable == listOf("u9")
        Log.i(tag, "LIVE_GUEST_LISTS ok=$ok live=${live?.userId} reqs=${reqs.size} invited=${invited.size} invitable=$invitable")
        assertEquals("u3", live?.userId)
        assertEquals(listOf("u9"), invitable)
    }

    @Test
    fun theViewerWindowAndErrorsMatchReactNative() {
        val now = java.time.Instant.parse("2027-01-01T12:00:00Z").toEpochMilli()
        val fresh = LiveGuestsRules.viewerAlive("2027-01-01T11:59:30Z", now)
        val stale = LiveGuestsRules.viewerAlive("2027-01-01T11:58:00Z", now)
        val garbage = LiveGuestsRules.viewerAlive("مش وقت", now)
        val busy = LiveGuestsRules.guestError("guest_busy")
        val off = LiveGuestsRules.guestError("guests_off")
        val other = LiveGuestsRules.guestError("whatever")
        val ok = fresh && !stale && !garbage &&
            busy == "فيه ضيف على الهواء دلوقتي" && off == "الضيوف مقفولة دلوقتي" &&
            other == "حصلت مشكلة، جرّب تاني" && LiveGuestsRules.VIEWER_WINDOW_MS == 45_000L
        Log.i(tag, "LIVE_GUEST_WINDOW ok=$ok fresh=$fresh stale=$stale busy='$busy'")
        assertTrue(fresh)
        assertFalse(stale)
        assertFalse(garbage)
        assertEquals("الضيوف مقفولة دلوقتي", off)
    }

    @Test
    fun theViewerBarAsksAndCancels() {
        var asked = 0
        var cancelled = 0
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        LiveGuestsBar(
                            rows = emptyList(),
                            names = names,
                            me = "me",
                            host = false,
                            flags = GuestFlags(guests = true),
                            onRequest = { asked++ },
                            onCancelMine = { cancelled++ },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val ask = rule.onAllNodesWithTag("lg-ask").fetchSemanticsNodes().size
        rule.onAllNodesWithTag("lg-ask")[0].performClick()
        rule.waitForIdle()
        val ok = ask == 1 && asked == 1 && cancelled == 0
        Log.i(tag, "LIVE_GUEST_VIEWER ok=$ok ask=$ask asked=$asked")
        assertEquals(1, ask)
        assertEquals(1, asked)
    }

    @Test
    fun theRequestedViewerSeesTheCancelPill() {
        var cancelled = 0
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        LiveGuestsBar(
                            rows = listOf(GuestRow("me", "requested", false)),
                            names = names,
                            me = "me",
                            host = false,
                            onCancelMine = { cancelled++ },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val cancel = rule.onAllNodesWithTag("lg-cancel").fetchSemanticsNodes().size
        val ask = rule.onAllNodesWithTag("lg-ask").fetchSemanticsNodes().size
        rule.onAllNodesWithTag("lg-cancel")[0].performClick()
        rule.waitForIdle()
        Log.i(tag, "LIVE_GUEST_CANCEL ok=${cancel == 1 && ask == 0 && cancelled == 1} cancel=$cancel ask=$ask tapped=$cancelled")
        assertEquals(1, cancel)
        assertEquals(0, ask)
        assertEquals(1, cancelled)
    }

    @Test
    fun theInviteCardAcceptsAndRejects() {
        var accepted = 0
        var rejected = 0
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        LiveGuestsBar(
                            rows = listOf(GuestRow("me", "invited", false)),
                            names = names,
                            me = "me",
                            host = false,
                            onRespond = { if (it) accepted++ else rejected++ },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val card = rule.onAllNodesWithTag("lg-invite-card").fetchSemanticsNodes().size
        rule.onAllNodesWithTag("lg-accept")[0].performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("lg-reject")[0].performClick()
        rule.waitForIdle()
        Log.i(tag, "LIVE_GUEST_INVITE ok=${card == 1 && accepted == 1 && rejected == 1} card=$card accept=$accepted reject=$rejected")
        assertEquals(1, card)
        assertEquals(1, accepted)
        assertEquals(1, rejected)
    }

    @Test
    fun theHostPanelShowsRequestsAndMutesAndEndsTheGuest() {
        var muted: Pair<String, Boolean>? = null
        var ended: String? = null
        var invited: String? = null
        var toggled = 0
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        LiveGuestsBar(
                            rows = rows,
                            names = names,
                            viewers = listOf("u9"),
                            me = "host",
                            host = true,
                            flags = GuestFlags(guests = true),
                            onMuteGuest = { u, m -> muted = u to m },
                            onEndGuest = { ended = it },
                            onInvite = { invited = it },
                            onToggleGuests = { toggled++ },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val toggle = rule.onAllNodesWithTag("lg-panel-toggle").fetchSemanticsNodes().size
        rule.onAllNodesWithTag("lg-panel-toggle")[0].performClick()
        rule.waitForIdle()
        val panel = rule.onAllNodesWithTag("lg-panel").fetchSemanticsNodes().size
        val requestRow = rule.onAllNodesWithTag("lg-request-u1").fetchSemanticsNodes().size
        val waitingRow = rule.onAllNodesWithTag("lg-waiting-u2").fetchSemanticsNodes().size
        val viewerRow = rule.onAllNodesWithTag("lg-viewer-u9").fetchSemanticsNodes().size
        rule.onAllNodesWithTag("lg-mute")[0].performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("lg-end-guest")[0].performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("lg-invite-u9")[0].performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("lg-toggle-guests")[0].performClick()
        rule.waitForIdle()
        val ok = toggle == 1 && panel == 1 && requestRow == 1 && waitingRow == 1 && viewerRow == 1 &&
            muted == ("u3" to false) && ended == "u3" && invited == "u9" && toggled == 1
        Log.i(tag, "LIVE_GUEST_HOST ok=$ok panel=$panel req=$requestRow waiting=$waitingRow viewer=$viewerRow mute=$muted end=$ended invite=$invited toggle=$toggled")
        assertEquals(1, panel)
        assertEquals("u3" to false, muted)
        assertEquals("u3", ended)
        assertEquals("u9", invited)
        assertEquals(1, toggled)
    }
}
