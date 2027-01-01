package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.MusicMeta
import app.wanas.data.SupabaseClient
import app.wanas.data.toMusicJson
import app.wanas.ui.MusicLibrary
import app.wanas.ui.MusicPlayback
import app.wanas.ui.MusicPreviewPlayer
import app.wanas.ui.PostCard
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بوست حقيقي بموسيقى على حساب QA (أمر main ١/١): ينشر، يقرأ من السيرفر،
 * يرسم المنشور الحقيقي ويضغط الشريط، وبعدين **يمسح البوست بالـID** ويتأكد إنه راح.
 */
@RunWith(AndroidJUnit4::class)
class MusicPostE2ETest {

    private val tag = "WanasMusicE2E"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    private class FakePlayer : MusicPreviewPlayer {
        var plays = 0
        override fun play() {
            plays++
        }

        override fun pause() {}

        override fun release() {}

        override fun isPlaying(): Boolean = plays > 0
    }

    private fun client(): SupabaseClient {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            assertTrue("دخول QA", c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        return c
    }

    @Test
    fun theMusicPostIsPublishedReadAndRemoved() {
        val client = client()
        // مقطع حقيقي من المكتبة (ولو الشبكة وقعت، بنكمل بمسار ثابت — الشريط مش بيتأثر)
        val real = runCatching { MusicLibrary.search("piano", 3).firstOrNull() }.getOrNull()
        val track = real ?: MusicMeta(
            id = "qa",
            title = "اختبار الموسيقى",
            artist = "ونس",
            preview = "https://example.test/preview.mp3",
        )
        val body = "بوست موسيقى QA " + System.currentTimeMillis()

        var id: String? = null
        var readBack = false
        var chip = false
        var plays = 0
        var deleted = false
        try {
            id = client.createPostReturningId(body = body, music = track.toMusicJson())
            Log.i(tag, "MUSIC_POST_CREATED id=$id")
            assertNotNull("البوست مااتنشرش", id)

            val mine = client.myPosts(limit = 10)
            val post = mine.firstOrNull { it.id == id }
            readBack = post?.music?.title == track.title
            Log.i(tag, "MUSIC_POST_READ id=$id found=${post != null} music=${post?.music?.title}")

            if (post != null) {
                val fake = FakePlayer()
                MusicPlayback.factory = { fake }
                rule.setContent {
                    WanasTheme { WanasDirection { PostCard(post = post) } }
                }
                rule.waitForIdle()
                chip = rule.onAllNodesWithTag("music-chip").fetchSemanticsNodes().isNotEmpty()
                if (chip) {
                    rule.onAllNodesWithTag("music-chip")[0].performClick()
                    plays = fake.plays
                }
                MusicPlayback.factory = null
            }
        } finally {
            id?.let {
                val ok = client.deletePostRow(it)
                val still = client.myPosts(limit = 10).any { p -> p.id == it }
                deleted = ok && !still
                Log.i(tag, "MUSIC_POST_DELETED id=$it ok=$ok still_there=$still")
            }
        }
        val ok = readBack && chip && plays == 1 && deleted
        Log.i(tag, "MUSIC_E2E ok=$ok read_back=$readBack chip=$chip plays=$plays deleted=$deleted")
        assertTrue("E2E: read=$readBack chip=$chip plays=$plays deleted=$deleted", ok)
    }
}
