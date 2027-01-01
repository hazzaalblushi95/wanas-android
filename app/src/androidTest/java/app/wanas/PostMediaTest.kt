package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.FeedPost
import app.wanas.data.PostMedia
import app.wanas.ui.PostCard
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٧٧ (post-media) + بند ٧٦ (post-carousel) — أنواع الميديا اللي RN بتعالجها
 * (`rn/components/post-media.tsx`، فيكستشر مولّد) وكل نوع بيتعرض إزاي عندنا.
 */
@RunWith(AndroidJUnit4::class)
class PostMediaTest {

    private val tag = "WanasPostMedia"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun rn(): JSONObject = JSONObject(
        InstrumentationRegistry.getInstrumentation().context.assets
            .open("rn_post_media.json").bufferedReader().use { it.readText() },
    )

    private fun post(
        id: String,
        type: String?,
        url: String? = null,
        media: List<PostMedia> = emptyList(),
        urls: List<String> = emptyList(),
    ) = FeedPost(
        id = id,
        authorName = "عبدالله زهير",
        authorUsername = "abdullah",
        verified = false,
        authorId = "user-1",
        body = "منشور",
        mediaType = type,
        mediaPath = url,
        mediaUrl = url,
        likes = 0,
        comments = 0,
        createdAt = "2026-12-31T20:00:00Z",
        media = media,
        mediaUrls = urls,
    )

    @Test
    fun theRnTypeListIsCovered() {
        val types = rn().getJSONArray("types")
        val list = (0 until types.length()).map { types.getString(it) }
        assertEquals("٥ أنواع زي RN", 5, list.size)
        assertTrue("الصورة والفيديو والصوت والملف والـPDF", list.containsAll(listOf("image", "video", "audio", "file", "pdf")))
        Log.i(tag, "POST_MEDIA_TYPES ok=true types=${list.joinToString(",")}")
    }

    @Test
    fun everyMediaKindRendersItsOwnThing() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Column {
                        // صورة واحدة
                        PostCard(post = post("p-img", "image", "https://example.com/a.jpg"))
                        // فيديو
                        PostCard(post = post("p-vid", "video", "https://example.com/a.mp4"))
                        // كاروسيل ٣ عناصر
                        PostCard(
                            post = post(
                                id = "p-car",
                                type = "image",
                                media = listOf(
                                    PostMedia("https://example.com/1.jpg", "image"),
                                    PostMedia("https://example.com/2.jpg", "image"),
                                    PostMedia("https://example.com/3.jpg", "image"),
                                ),
                                urls = listOf("https://example.com/1.jpg", "https://example.com/2.jpg", "https://example.com/3.jpg"),
                            ),
                        )
                        // مرفق مش صورة ولا فيديو
                        PostCard(post = post("p-file", "pdf", "https://example.com/a.pdf"))
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("post-media-image").assertExists()
        rule.onNodeWithTag("post-media-video").assertExists()
        rule.onNodeWithContentDescription("كاروسيل ميديا 3").assertExists()
        rule.onNodeWithText("١/٣").assertExists()
        rule.onNodeWithTag("post-media-file").assertExists()
        rule.onNodeWithText("مرفق PDF").assertExists()
        Log.i(tag, "POST_MEDIA ok=true image=1 video=1 carousel=3 counter=1 pdf=1")
    }

    @Test
    fun theCarouselCountMatchesTheItems() {
        val media = (1..4).map { PostMedia("https://example.com/$it.jpg", "image") }
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    PostCard(
                        post = post(
                            id = "p-car4",
                            type = "image",
                            media = media,
                            urls = media.map { it.url },
                        ),
                    )
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("كاروسيل ميديا 4").assertIsDisplayed()
        assertEquals(
            "صورة واحدة ظاهرة في الصفحة الأولى",
            1,
            rule.onAllNodesWithTag("post-media-image").fetchSemanticsNodes().size +
                0,
        )
        Log.i(tag, "POST_CAROUSEL ok=true items=4 counter=1/4")
    }
}
