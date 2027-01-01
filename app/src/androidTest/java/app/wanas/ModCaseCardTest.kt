package app.wanas

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import app.wanas.data.ModCase
import app.wanas.data.ModCaseCardRules
import app.wanas.data.ModCaseMedia
import app.wanas.data.ModCasePreview
import app.wanas.ui.ModCaseCard
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** بند ٦٣ — كارت حالة الإشراف التلقائي: النصوص، الأزرار لكل حالة، الاعتراض، والتمويه. */
class ModCaseCardTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasModCase"

    private fun modCase(
        id: String = "c1",
        kind: String? = "post",
        state: String? = "hidden",
        category: String? = "suggestive",
        appealState: String? = "none",
        appealText: String? = null,
    ) = ModCase(
        id = id,
        kind = kind,
        contentId = "p1",
        authorId = "u1",
        state = state,
        category = category,
        appealState = appealState,
        appealText = appealText,
        createdAt = "2027-01-01T00:00:00Z",
    )

    @Test
    fun theLabelsMatchTheReactNativeTables() {
        val title = ModCaseCardRules.title("post", "سالم")
        val story = ModCaseCardRules.title("story", "سالم")
        val clip = ModCaseCardRules.title("public_story", "سالم")
        val metaHigh = ModCaseCardRules.meta("banned", "explicit_sexual", "high")
        val metaNoConf = ModCaseCardRules.meta("hidden", "text", null)
        val metaUnknown = ModCaseCardRules.meta(null, null, null)
        val ok = title == "منشور · سالم" && story == "لقطة · سالم" && clip == "كليب · سالم" &&
            metaHigh == "مخفي + حظر · محتوى جنسي صريح · ثقة عالية" &&
            metaNoConf == "مخفي (من غير حظر) · نص مسيء" &&
            metaUnknown == "— · —"
        Log.i(tag, "MODCASE_LABELS ok=$ok title=$title meta=$metaHigh plain=$metaNoConf unknown=$metaUnknown")
        assertEquals("منشور · سالم", title)
        assertEquals("مخفي + حظر · محتوى جنسي صريح · ثقة عالية", metaHigh)
        assertEquals("— · —", metaUnknown)
    }

    @Test
    fun theActionsFollowTheCaseState() {
        val hidden = ModCaseCardRules.actions("hidden")
        val banned = ModCaseCardRules.actions("banned")
        val review = ModCaseCardRules.actions("review")
        val skipped = ModCaseCardRules.actions("skipped")
        val restored = ModCaseCardRules.actions("restored")
        val labels = ModCaseCardRules.actionLabel(ModCaseCardRules.RESTORE) + "|" +
            ModCaseCardRules.actionLabel(ModCaseCardRules.UPHOLD) + "|" +
            ModCaseCardRules.actionLabel(ModCaseCardRules.UNBAN)
        val ok = hidden == listOf("restore", "uphold") &&
            banned == listOf("restore", "uphold", "unban") &&
            review == listOf("restore", "uphold", "unban") &&
            skipped == listOf("restore") &&
            restored.isEmpty() &&
            labels == "رجّع المحتوى|ثبّت القرار|ارفع الحظر"
        Log.i(tag, "MODCASE_ACTIONS ok=$ok hidden=$hidden banned=$banned skipped=$skipped restored=$restored")
        assertEquals(listOf("restore", "uphold"), hidden)
        assertEquals(listOf("restore", "uphold", "unban"), banned)
        assertTrue(restored.isEmpty())
        assertEquals("رجّع المحتوى|ثبّت القرار|ارفع الحظر", labels)
    }

    @Test
    fun theAppealLineAndTheBlurFollowTheRules() {
        val pending = ModCaseCardRules.appeal("pending", "ماكانش قصدى")
        val accepted = ModCaseCardRules.appeal("accepted", null)
        val none = ModCaseCardRules.appeal("none", "x")
        val blurHidden = ModCaseCardRules.blur(false)
        val blurShown = ModCaseCardRules.blur(true)
        val open = ModCaseCardRules.isOpen("review") && !ModCaseCardRules.isOpen("restored")
        val ok = pending == "فيه اعتراض: ماكانش قصدى" && accepted == "الاعتراض اتقبل" &&
            none == null && blurHidden == 40f && blurShown == 0f && open
        Log.i(tag, "MODCASE_APPEAL ok=$ok pending=$pending accepted=$accepted blur=$blurHidden/$blurShown")
        assertEquals("فيه اعتراض: ماكانش قصدى", pending)
        assertNull(none)
        assertEquals(40f, blurHidden)
        assertEquals(0f, blurShown)
    }

    @Test
    fun theCardShowsItsLinesAndReportsTheDecision() {
        val decisions = mutableListOf<String>()
        val preview = ModCasePreview(
            text = "نص المنشور اللي اتحط عليه القرار",
            media = listOf(ModCaseMedia(url = "https://example.com/x.png", type = "image")),
        )
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        ModCaseCard(
                            c = modCase(appealState = "pending", appealText = "ماكانش قصدى"),
                            name = "سالم",
                            preview = preview,
                            onDecide = { decisions += it },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val card = rule.onAllNodesWithTag("modcase-card").fetchSemanticsNodes().size
        val title = rule.onAllNodesWithTag("modcase-title").fetchSemanticsNodes().size
        val meta = rule.onAllNodesWithTag("modcase-meta").fetchSemanticsNodes().size
        val body = rule.onAllNodesWithTag("modcase-body").fetchSemanticsNodes().size
        val img = rule.onAllNodesWithTag("modcase-image").fetchSemanticsNodes().size
        val hint = rule.onAllNodesWithTag("modcase-hint", useUnmergedTree = true).fetchSemanticsNodes().size
        val appeal = rule.onAllNodesWithTag("modcase-appeal").fetchSemanticsNodes().size
        rule.onAllNodesWithTag("modcase-image")[0].performClick()
        rule.waitForIdle()
        val hintAfter = rule.onAllNodesWithTag("modcase-hint", useUnmergedTree = true).fetchSemanticsNodes().size
        rule.onAllNodesWithTag("modcase-action-uphold")[0].performClick()
        rule.waitForIdle()
        val ok = card == 1 && title == 1 && meta == 1 && body == 1 && img == 1 && hint == 1 &&
            appeal == 1 && hintAfter == 0 && decisions == listOf("uphold")
        Log.i(tag, "MODCASE_CARD ok=$ok card=$card title=$title meta=$meta body=$body img=$img hint=$hint/$hintAfter appeal=$appeal decisions=$decisions")
        assertEquals(1, card)
        assertEquals("الكشف بيشيل التمويه", 0, hintAfter)
        assertEquals(listOf("uphold"), decisions)
    }

    @Test
    fun aRestoredCaseHasNoActionButtons() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        ModCaseCard(
                            c = modCase(state = "restored", category = "text"),
                            name = "سالم",
                            preview = ModCasePreview(text = null, media = emptyList()),
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val actions = rule.onAllNodesWithTag("modcase-actions").fetchSemanticsNodes().size
        val card = rule.onAllNodesWithTag("modcase-card").fetchSemanticsNodes().size
        val ok = actions == 0 && card == 1
        Log.i(tag, "MODCASE_RESTORED ok=$ok actions=$actions card=$card")
        assertEquals(0, actions)
        assertEquals(1, card)
    }
}
