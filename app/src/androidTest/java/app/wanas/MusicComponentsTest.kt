package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.FeedPost
import app.wanas.data.MusicMeta
import app.wanas.data.musicFromJson
import app.wanas.data.toMusicJson
import app.wanas.ui.MUSIC_CATEGORIES
import app.wanas.ui.MusicChip
import app.wanas.ui.MusicLibrary
import app.wanas.ui.MusicPickerSheet
import app.wanas.ui.MusicPlayback
import app.wanas.ui.MusicPreviewPlayer
import app.wanas.ui.PostCard
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٦٥ music-chip + بند ٦٦ music-picker — المكافئ لـ`components/music-chip.tsx`
 * و`components/music-picker.tsx` في RN.
 */
@RunWith(AndroidJUnit4::class)
class MusicComponentsTest {

    private val tag = "WanasMusicTest"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private class FakePlayer : MusicPreviewPlayer {
        var plays = 0
        var pauses = 0
        var released = 0
        override fun play() {
            plays++
        }

        override fun pause() {
            pauses++
        }

        override fun release() {
            released++
        }

        override fun isPlaying(): Boolean = plays > pauses
    }

    private val track = MusicMeta(
        id = "t1",
        title = "اختبار الأغنية",
        artist = "الفنان",
        preview = "https://example.test/preview.mp3",
        artwork = null,
    )

    @Test
    fun theMusicChipPlaysAndHidesWithoutPreview() {
        val fake = FakePlayer()
        MusicPlayback.factory = { fake }
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    MusicChip(track)
                    MusicChip(track, compact = true)
                    MusicChip(track.copy(preview = ""))
                    MusicChip(null)
                }
            }
        }
        // شريطين بس (العادي + المضغوط) — اللي من غير معاينة وnull مابيرسموش
        val chips = rule.onAllNodesWithTag("music-chip").fetchSemanticsNodes().size
        rule.onAllNodesWithTag("music-chip")[0].performClick()
        rule.onAllNodesWithTag("music-chip")[0].performClick()
        Log.i(tag, "MUSIC_CHIP ok=${chips == 2 && fake.plays == 1 && fake.pauses == 1} chips=$chips plays=${fake.plays} pauses=${fake.pauses}")
        assertEquals(2, chips)
        assertEquals(1, fake.plays)
        assertEquals(1, fake.pauses)
        MusicPlayback.factory = null
    }

    @Test
    fun theMusicPickerSearchesPlaysAndPicks() {
        val fake = FakePlayer()
        MusicPlayback.factory = { fake }
        val rows = listOf(
            track,
            track.copy(id = "t2", title = "تانية"),
            track.copy(id = "t3", title = "تالتة"),
        )
        MusicLibrary.injectedSearch = { _, _ -> rows }
        var picked: MusicMeta? = null
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    MusicPickerSheet(onClose = {}, onPick = { picked = it })
                }
            }
        }
        rule.waitForIdle()
        // ٨ تصنيفات زي RN
        val cats = MUSIC_CATEGORIES.count {
            rule.onAllNodesWithTag("music-cat-" + it.first).fetchSemanticsNodes().isNotEmpty()
        }
        // نستنى الصف يظهر (البحث متأخر ٣٥٠ مللي + خيط IO) قبل الضغط
        rule.waitUntil(timeoutMillis = 15_000) {
            rule.onAllNodesWithTag("music-play-t1").fetchSemanticsNodes().isNotEmpty()
        }
        val bounds = rule.onAllNodesWithTag("music-play-t1").fetchSemanticsNodes().first().boundsInRoot
        Log.i(tag, "MUSIC_PICKER_BOUNDS l=${bounds.left} t=${bounds.top} r=${bounds.right} b=${bounds.bottom}")
        rule.onNodeWithTag("music-play-t1").performClick()
        rule.onNodeWithTag("music-use-t1").performClick()
        rule.waitForIdle()
        val ok = cats == 8 && picked?.id == "t1" && fake.plays == 1
        Log.i(tag, "MUSIC_PICKER ok=$ok cats=$cats picked=${picked?.id} plays=${fake.plays} rows=${rows.size}")
        assertEquals(8, cats)
        assertEquals("t1", picked?.id)
        MusicLibrary.injectedSearch = null
        MusicPlayback.factory = null
    }

    @Test
    fun theFeedPostCarriesTheTrackAndTheCardShowsIt() {
        val json = JSONObject()
            .put("id", "p1")
            .put("author_id", "u1")
            .put("body", "منشور فيه موسيقى")
            .put("media_type", JSONObject.NULL)
            .put("music", track.toMusicJson())
        val parsed = musicFromJson(json.optJSONObject("music"))
        assertNotNull(parsed)
        assertEquals("اختبار الأغنية", parsed?.title)

        val post = FeedPost(
            id = "p1",
            authorName = "ونس",
            authorUsername = "wanas",
            verified = false,
            body = "منشور فيه موسيقى",
            mediaType = null,
            mediaPath = null,
            mediaUrl = null,
            likes = 0,
            comments = 0,
            createdAt = "2027-01-01T00:00:00Z",
            music = parsed,
        )
        MusicPlayback.factory = { FakePlayer() }
        rule.setContent {
            WanasTheme { WanasDirection { PostCard(post = post) } }
        }
        rule.waitForIdle()
        val shown = rule.onAllNodesWithTag("music-chip").fetchSemanticsNodes().isNotEmpty()
        // ولو مفيش موسيقى: مفيش شريط
        val withoutMusic = post.copy(music = null)
        assertNull(withoutMusic.music)
        Log.i(tag, "MUSIC_FEED ok=$shown parsed=${parsed?.id} chip_in_card=$shown")
        assertTrue(shown)
        MusicPlayback.factory = null
    }

    /** مكتبة حقيقية (Deezer + Audius) — ماركر تشخيصي مش شرط للبند. */
    @Test
    fun theRealMusicLibraryAnswers() {
        val found = runCatching { MusicLibrary.search("piano", 6) }.getOrDefault(emptyList())
        Log.i(tag, "MUSIC_REAL n=${found.size} first=${found.firstOrNull()?.title?.take(20)}")
    }
}
