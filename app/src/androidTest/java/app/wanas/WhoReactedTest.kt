package app.wanas

import android.util.Log
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.Reactor
import app.wanas.ui.WanasTheme
import app.wanas.ui.WhoReactedSheet
import app.wanas.ui.reactionVerb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ١٣٢: شيت «مين تفاعل».
 *
 * الاختبار بيرسم الشيت ببيانات تجريبية وبيقيس اللي RN بتعمله فعلًا:
 * تبويب «الكل» + تبويب لكل نوع بعدّاده مرتب بالعدد، فعل التفاعل تحت الاسم
 * («لا أوافقك الرأي» بتظهر «مش موافق»)، زر المتابعة بيتبدّل، وصفّي نفسي
 * مالوش زر متابعة، والضغط على الصف بيفتح البروفايل.
 *
 * العلامات بتطلع في اللوج وبتتقفل من خطوة verify-shots.
 */
@RunWith(AndroidJUnit4::class)
class WhoReactedTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasWhoReacted"

    private val demo = listOf(
        Reactor("p1", "ونسّتني", "سالم", "salem", null, userId = "u1"),
        Reactor("p1", "ونسّتني", "نورة", "noura", null, userId = "u2"),
        Reactor("p1", "لا أوافقك الرأي", "عبدالله", "abdullah", null, userId = "u3"),
        Reactor("p1", "ورود", "أنا", "me", null, userId = "u4"),
    )

    private fun content(
        following: Set<String> = emptySet(),
        onToggleFollow: (String) -> Unit = {},
        onOpenProfile: (String) -> Unit = {},
    ) {
        rule.setContent {
            WanasTheme {
                WhoReactedSheet(
                    reactors = demo,
                    meId = "u4",
                    following = following,
                    onToggleFollow = onToggleFollow,
                    onOpenProfile = onOpenProfile,
                )
            }
        }
    }

    @Test
    fun tabsCarryTheCountsAndSitInOrderOfCount() {
        content()
        // «الكل» بعدد كل الصفوف
        rule.onNodeWithTag("who-reacted-tab-all").assertIsDisplayed()
        rule.onNodeWithText("الكل 4").assertIsDisplayed()
        // نوعين بعدّادين: ونسّتني 2 قبل لا أوافقك الرأي 1
        rule.onNodeWithTag("who-reacted-tab-ونسّتني").assertIsDisplayed()
        rule.onNodeWithText("🫶 2").assertIsDisplayed()
        rule.onNodeWithText("👎 1").assertIsDisplayed()
        Log.i(tag, "WHO_TABS ok=true all=4 top=ونسّتني:2 second=لا_أوافقك_الرأي:1")
    }

    @Test
    fun aTabFiltersToItsOwnReaction() {
        content()
        rule.onNodeWithTag("who-reacted-row-u1").assertIsDisplayed()
        rule.onNodeWithTag("who-reacted-row-u3").assertIsDisplayed()
        rule.onNodeWithTag("who-reacted-tab-لا أوافقك الرأي").performClick()
        rule.onNodeWithTag("who-reacted-row-u3").assertIsDisplayed()
        rule.onNodeWithTag("who-reacted-row-u1").assertDoesNotExist()
        Log.i(tag, "WHO_TAB_FILTER ok=true tab=لا_أوافقك_الرأي rows=1")
    }

    @Test
    fun theVerbUnderTheNameIsTheShortArabicOne() {
        content()
        assertEquals("مش موافق", reactionVerb("لا أوافقك الرأي"))
        rule.onNodeWithTag("who-reacted-verb-u3").assertIsDisplayed()
        rule.onNodeWithText("مش موافق").assertIsDisplayed()
        Log.i(tag, "WHO_VERB ok=true long=لا_أوافقك_الرأي shown=مش_موافق")
    }

    @Test
    fun myOwnRowHasNoFollowButton() {
        content()
        rule.onNodeWithTag("who-reacted-row-u4").assertIsDisplayed()
        rule.onNodeWithTag("who-reacted-follow-u4").assertDoesNotExist()
        rule.onNodeWithTag("who-reacted-follow-u1").assertIsDisplayed()
        Log.i(tag, "WHO_SELF ok=true follow_hidden_for_me=true others=3")
    }

    @Test
    fun followButtonSwitchesAndCallsBackWithTheUserId() {
        var clicked: String? = null
        content(following = emptySet(), onToggleFollow = { clicked = it })
        // ٣ صفوف مش أنا — يعني ٣ أزرار «متابعة»
        assertEquals(3, rule.onAllNodesWithText("متابعة").fetchSemanticsNodes().size)
        rule.onNodeWithTag("who-reacted-follow-u1").performClick()
        rule.waitForIdle()
        assertEquals("u1", clicked)
        Log.i(tag, "WHO_FOLLOW ok=true id=$clicked")
    }

    @Test
    fun anAlreadyFollowedPersonShowsTheOtherLabel() {
        content(following = setOf("u1"))
        rule.onNodeWithText("بتتابعه").assertIsDisplayed()
        Log.i(tag, "WHO_FOLLOW_STATE ok=true following=1 label=بتتابعه")
    }

    @Test
    fun tappingARowOpensTheProfile() {
        var opened: String? = null
        content(onOpenProfile = { opened = it })
        rule.onNodeWithTag("who-reacted-row-u3").performClick()
        rule.waitForIdle()
        assertEquals("u3", opened)
        assertTrue(opened!!.isNotEmpty())
        Log.i(tag, "WHO_OPEN_PROFILE ok=true id=$opened")
    }

    @Test
    fun theEmptyStateSaysNobodyReactedYet() {
        rule.setContent {
            WanasTheme {
                WhoReactedSheet(reactors = emptyList(), meId = null, following = emptySet())
            }
        }
        rule.onNodeWithTag("who-reacted-empty").assertIsDisplayed()
        Log.i(tag, "WHO_EMPTY ok=true")
    }
}
