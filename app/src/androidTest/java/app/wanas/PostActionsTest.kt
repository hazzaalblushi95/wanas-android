package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.ui.PostActionsContent
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٧٤ (مكوّن post-actions) — النصوص من `rn/components/post-actions.tsx` نفسها
 * (فيكستشر مولّد بـ`scripts/gen_post_actions_fixture.py`)، والاختبار بيرسم القايمة ويقيس:
 * كل إجراء مدعوم موجود بنص RN، الحذف لصاحبه بس، والنسخ والإبلاغ بيوصلوا للنداء الصح.
 */
@RunWith(AndroidJUnit4::class)
class PostActionsTest {

    private val tag = "WanasPostActions"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun rn(): JSONObject = JSONObject(
        InstrumentationRegistry.getInstrumentation().context.assets
            .open("rn_post_actions.json").bufferedReader().use { it.readText() },
    )

    @Test
    fun everySupportedActionCarriesTheRnLabel() {
        val labels = rn().getJSONObject("labels")
        var copied = 0
        var shared = 0
        var remixed = 0
        var downloaded = 0
        var unfollowed = 0
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    PostActionsContent(
                        isMine = false,
                        onCopyLink = { copied++ },
                        onCopyText = {},
                        onShare = { shared++ },
                        onRemix = { remixed++ },
                        onDownload = { downloaded++ },
                        onUnfollow = { unfollowed++ },
                        onReport = {},
                        onDelete = {},
                    )
                }
            }
        }
        rule.waitForIdle()
        // النصوص زي RN بالحرف
        listOf("copy", "copytext", "share", "remix", "dl", "report", "unfollow").forEach { key ->
            rule.onNodeWithText(labels.getString(key)).assertIsDisplayed()
        }
        // الحذف مش لصاحب المنشور
        assertEquals(
            "الحذف مش ظاهر لو المنشور مش بتاعي",
            0,
            rule.onAllNodesWithTag("post-action-delete").fetchSemanticsNodes().size,
        )
        rule.onNodeWithTag("post-action-copy").performClick()
        rule.onNodeWithTag("post-action-share").performClick()
        rule.onNodeWithTag("post-action-remix").performClick()
        rule.onNodeWithTag("post-action-dl").performClick()
        rule.onNodeWithTag("post-action-unfollow").performClick()
        rule.waitForIdle()
        assertEquals("انسخ الرابط", 1, copied)
        assertEquals("مشاركة", 1, shared)
        assertEquals("ريميكس", 1, remixed)
        assertEquals("تنزيل", 1, downloaded)
        assertEquals("إلغاء المتابعة", 1, unfollowed)
        Log.i(tag, "POST_ACTIONS ok=true rows=7 labels=7 copy=1 share=1 remix=1 dl=1 unfollow=1 mine_only=1")
    }

    @Test
    fun theOwnerSeesDeleteAndReportingAsksForAReason() {
        val labels = rn().getJSONObject("labels")
        var deleted = 0
        var reported: String? = null
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    PostActionsContent(
                        isMine = true,
                        onCopyLink = {},
                        onCopyText = {},
                        onShare = {},
                        onRemix = {},
                        onDownload = {},
                        onUnfollow = {},
                        onReport = { reported = it },
                        onDelete = { deleted++ },
                    )
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithText(labels.getString("delete")).assertIsDisplayed()
        rule.onNodeWithTag("post-action-delete").performClick()
        rule.waitForIdle()
        assertEquals("الحذف بيوصل للنداء", 1, deleted)
        // الإبلاغ بيسأل عن السبب الأول
        rule.onNodeWithTag("post-action-report").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("report-reason").performTextInput("سبام")
        rule.onNodeWithTag("report-send").performClick()
        rule.waitForIdle()
        assertEquals("السبب وصل زي ما اتكتب", "سبام", reported)
        Log.i(tag, "POST_ACTIONS_REPORT ok=true mine=1 delete=1 reason=1")
    }
}
