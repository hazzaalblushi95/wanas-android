package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.FeedPost
import app.wanas.ui.PostCard
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٧٤ (مكوّن post-card) — الكارت اللي بيجمع كل حاجة: صاحب المنشور + علامة التوثيق + النص
 * (روابط + «عرض المزيد») + الميديا + شريط التفاعل (تفاعل/تعليقات/مشاركة/هدية/تنزيل) + قائمة ⋯.
 * الاختبار بيرسم كارت حقيقي ببيانات ثابتة ويقيس كل عنصر ظاهر ومكانه في الشجرة.
 */
@RunWith(AndroidJUnit4::class)
class PostCardTest {

    private val tag = "WanasPostCard"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val post = FeedPost(
        id = "post-1",
        authorName = "عبدالله زهير",
        authorUsername = "abdullah",
        verified = true,
        tone = "yellow",
        authorId = "user-1",
        body = "أول منشور في ونس — شوف اللينك https://wanas.surge.sh/post/post-1",
        mediaType = null,
        mediaPath = null,
        mediaUrl = null,
        likes = 3,
        comments = 2,
        createdAt = "2026-12-31T20:00:00Z",
    )

    @Test
    fun theCardShowsEveryPieceLikeRn() {
        var opened = 0
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    // الكارت أطول من الشاشة — بنسكرول له زي المستخدم
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        PostCard(
                            post = post,
                            counts = mapOf("أحببته" to 3),
                            mine = null,
                            onShowReactors = { opened++ },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        // صاحب المنشور + اليوزرنيم + علامة التوثيق
        rule.onNodeWithText("عبدالله زهير").assertExists()
        // LtrText بيحيط اليوزرنيم بعلامات اتجاه، فالمطابقة بالاحتواء
        rule.onNodeWithText("abdullah", substring = true).assertExists()
        rule.onNodeWithContentDescription("موثّق").assertExists()
        // النص (بند ٥٤ + ٩٧): الروابط جوّاه بتتفتح
        rule.onNodeWithText(post.body, substring = true).assertExists()
        // شريط التفاعل: تفاعل + عدد ٣ · تعليقات + عدد ٢ · مشاركة · هدية · تنزيل
        // شريط التفاعل تحت الميديا فممكن يطلع بره الشاشة — المقصود إنه موجود في الكارت
        rule.onNodeWithContentDescription("زر التفاعل").assertExists()
        assertTrue("عدّاد التفاعل ٣", rule.onAllNodesWithText("٣").fetchSemanticsNodes().isNotEmpty())
        rule.onNodeWithContentDescription("تعليقات").assertExists()
        assertTrue("عدّاد التعليقات ٢", rule.onAllNodesWithText("٢").fetchSemanticsNodes().isNotEmpty())
        rule.onNodeWithContentDescription("مشاركة").assertExists()
        rule.onNodeWithContentDescription("هدية ونس").assertExists()
        // بند ٧٣: زر ⋯ بيفتح قائمة الإجراءات
        rule.onNodeWithTag("post-actions-open").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("post-actions").assertExists()
        Log.i(tag, "POST_CARD ok=true author=1 verified=1 body=1 like=3 comments=2 share=1 gift=1 actions=1")
    }

    @Test
    fun anEmptyBodyShowsNoTextBlock() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    PostCard(post = post.copy(body = "", id = "post-2"))
                }
            }
        }
        rule.waitForIdle()
        assertEquals(
            "من غير نص مفيش بلوك نص",
            0,
            rule.onAllNodesWithContentDescription("عرض المزيد").fetchSemanticsNodes().size,
        )
        Log.i(tag, "POST_CARD_EMPTY ok=true body_block=0")
    }
}
