package app.wanas

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import app.wanas.data.ModBan
import app.wanas.data.ModCaseNotice
import app.wanas.data.ModNoticeRules
import app.wanas.data.ModStatus
import app.wanas.ui.ModNoticeBanner
import app.wanas.ui.ModNoticePanel
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.Calendar

/** بند ٦٤ — إشعار الإشراف: الشريط، الحظر، الحالات، والاعتراض. */
class ModNoticeTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasModNoticeTest"

    private fun kase(
        id: String = "k1",
        kind: String? = "post",
        state: String? = "hidden",
        appeal: String? = "none",
    ) = ModCaseNotice(
        id = id,
        kind = kind,
        state = state,
        level = "auto",
        category = "text",
        appeal = appeal,
        at = "2027-01-01T00:00:00Z",
    )

    @Test
    fun theBannerShowsOnlyWhenSomethingIsOnTheAccount() {
        val noBan = ModNoticeRules.bannerVisible(null, 0)
        val withCases = ModNoticeRules.bannerVisible(null, 2)
        val withBan = ModNoticeRules.bannerVisible(ModBan(until = null, permanent = true), 0)
        val titleBan = ModNoticeRules.bannerTitle(ModBan(until = null, permanent = true))
        val titleHidden = ModNoticeRules.bannerTitle(null)
        val subHidden = ModNoticeRules.bannerSub(null)
        val ok = !noBan && withCases && withBan &&
            titleBan == "حسابك متوقف مؤقتًا" && titleHidden == "فيه محتوى اتخبّى" &&
            subHidden == "دوس تشوف السبب وتقدّم اعتراض."
        Log.i(tag, "MODNOTICE_RULES ok=$ok none=$noBan cases=$withCases ban=$withBan title=$titleBan/$titleHidden")
        assertFalse(noBan)
        assertTrue(withCases)
        assertTrue(withBan)
        assertEquals("حسابك متوقف مؤقتًا", titleBan)
        assertEquals("فيه محتوى اتخبّى", titleHidden)
    }

    @Test
    fun theBanLineCoversPermanentAndDatedBans() {
        val permanent = ModNoticeRules.banLine(ModBan(until = null, permanent = true))
        val noDate = ModNoticeRules.banLine(ModBan(until = null, permanent = false))
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2027)
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 5)
            set(Calendar.HOUR_OF_DAY, 14)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val iso = "2027-01-05T14:30:00Z"
        val dated = ModNoticeRules.banLine(ModBan(until = iso, permanent = false))
        val formatted = ModNoticeRules.formatArDate(cal.timeInMillis)
        val expectedDated = ModNoticeRules.BAN_UNTIL + ModNoticeRules.formatArDate(ModNoticeRules.parseIso(iso)!!)
        val ok = permanent == ModNoticeRules.BAN_PERMANENT &&
            noDate == ModNoticeRules.BAN_PERMANENT &&
            formatted == "5 يناير، 14:30" &&
            dated == expectedDated
        Log.i(tag, "MODNOTICE_BAN ok=$ok permanent=$permanent formatted=$formatted dated=$dated")
        assertEquals(ModNoticeRules.BAN_PERMANENT, permanent)
        assertEquals("5 يناير، 14:30", formatted)
        assertEquals(expectedDated, dated)
    }

    @Test
    fun theCaseLinesAndTheAppealStateFollowTheRules() {
        val post = ModNoticeRules.caseTitle("post")
        val story = ModNoticeRules.caseTitle("story")
        val clip = ModNoticeRules.caseTitle("public_story")
        val unknown = ModNoticeRules.caseTitle(null)
        val hidden = ModNoticeRules.caseBody("hidden")
        val banned = ModNoticeRules.caseBody("banned")
        val review = ModNoticeRules.caseBody("review")
        val pending = ModNoticeRules.appealLine("pending")
        val rejected = ModNoticeRules.appealLine("rejected")
        val none = ModNoticeRules.appealLine("none")
        val canPending = ModNoticeRules.canAppeal("pending")
        val canNone = ModNoticeRules.canAppeal("none")
        val capped = ModNoticeRules.appealText("x".repeat(600)).length
        val errAlready = ModNoticeRules.appealError("appeal already sent")
        val ok = post == "منشورك اتخبّى" && story == "لقطتك اتخبّى" && clip == "الكليب بتاعك اتخبّى" &&
            unknown == "المحتوى اتخبّى" &&
            hidden == "اتخبّى لحد المراجعة، ومن غير حظر." &&
            banned == "اتخبّى ووقفنا الحساب مؤقتًا." &&
            review == "اتخبّى وحسابك واقف لحد المراجعة." &&
            pending == ModNoticeRules.APPEAL_PENDING && rejected == ModNoticeRules.APPEAL_REJECTED &&
            none == null && !canPending && canNone && capped == 500 &&
            errAlready == ModNoticeRules.APPEAL_ALREADY
        Log.i(tag, "MODNOTICE_CASE ok=$ok titles=$post|$story|$clip|$unknown bodies=$hidden|$banned|$review capped=$capped")
        assertEquals("منشورك اتخبّى", post)
        assertEquals("الكليب بتاعك اتخبّى", clip)
        assertEquals(500, capped)
        assertNull(none)
    }

    @Test
    fun theBannerRendersOnlyForARealStatus() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        ModNoticeBanner(
                            st = ModStatus(
                                ban = ModBan(until = null, permanent = true),
                                cases = listOf(kase()),
                            ),
                            onOpen = {},
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val banner = rule.onAllNodesWithTag("modnotice-banner").fetchSemanticsNodes().size
        val title = rule.onAllNodesWithTag("modnotice-banner-title", useUnmergedTree = true).fetchSemanticsNodes().size
        val sub = rule.onAllNodesWithTag("modnotice-banner-sub", useUnmergedTree = true).fetchSemanticsNodes().size
        val ok = banner == 1 && title == 1 && sub == 1
        Log.i(tag, "MODNOTICE_BANNER ok=$ok banner=$banner title=$title sub=$sub")
        assertEquals(1, banner)
        assertEquals(1, title)
        assertEquals(1, sub)
    }

    @Test
    fun thePanelShowsTheBanAndTheCaseAndSendsAnAppeal() {
        val sent = mutableListOf<Pair<String, String>>()
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        ModNoticePanel(
                            st = ModStatus(
                                ban = ModBan(until = null, permanent = true),
                                cases = listOf(kase()),
                            ),
                            onAppeal = { id, text -> sent += id to text },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val ban = rule.onAllNodesWithTag("modnotice-ban").fetchSemanticsNodes().size
        val banLine = rule.onAllNodesWithTag("modnotice-ban-line").fetchSemanticsNodes().size
        val case = rule.onAllNodesWithTag("modnotice-case").fetchSemanticsNodes().size
        val btn = rule.onAllNodesWithTag("modnotice-appeal-btn").fetchSemanticsNodes().size
        rule.onAllNodesWithTag("modnotice-appeal-btn")[0].performClick()
        rule.waitForIdle()
        val input = rule.onAllNodesWithTag("modnotice-input").fetchSemanticsNodes().size
        rule.onAllNodesWithTag("modnotice-input")[0].performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("modnotice-input")[0].performTextInput("غلطة")
        rule.waitForIdle()
        rule.onAllNodesWithTag("modnotice-send")[0].performClick()
        rule.waitForIdle()
        val ok = ban == 1 && banLine == 1 && case == 1 && btn == 1 && input == 1 && sent == listOf("k1" to "غلطة")
        Log.i(tag, "MODNOTICE_PANEL ok=$ok ban=$ban line=$banLine case=$case btn=$btn input=$input sent=$sent")
        assertEquals(1, ban)
        assertEquals(1, case)
        assertEquals(listOf("k1" to "غلطة"), sent)
    }

    @Test
    fun aPendingAppealReplacesTheButtonAndAnEmptyStatusSaysSo() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        ModNoticePanel(
                            st = ModStatus(ban = null, cases = listOf(kase(appeal = "pending"))),
                            onAppeal = { _, _ -> },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val appealLine = rule.onAllNodesWithTag("modnotice-appeal-line").fetchSemanticsNodes().size
        val btn = rule.onAllNodesWithTag("modnotice-appeal-btn").fetchSemanticsNodes().size
        val banCard = rule.onAllNodesWithTag("modnotice-ban").fetchSemanticsNodes().size
        val ok = appealLine == 1 && btn == 0 && banCard == 0
        Log.i(tag, "MODNOTICE_PENDING ok=$ok line=$appealLine btn=$btn ban=$banCard")
        assertEquals(1, appealLine)
        assertEquals(0, btn)
        assertEquals(0, banCard)
    }

    @Test
    fun anEmptyStatusSaysNothingIsOnTheAccount() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        ModNoticePanel(st = ModStatus(ban = null, cases = emptyList()), onAppeal = { _, _ -> })
                    }
                }
            }
        }
        rule.waitForIdle()
        val empty = rule.onAllNodesWithTag("modnotice-empty").fetchSemanticsNodes().size
        val case = rule.onAllNodesWithTag("modnotice-case").fetchSemanticsNodes().size
        val ok = empty == 1 && case == 0
        Log.i(tag, "MODNOTICE_EMPTY ok=$ok empty=$empty case=$case")
        assertEquals(1, empty)
        assertEquals(0, case)
    }
}
